package com.example.data

import java.util.Calendar
import java.util.UUID

enum class LifeListCategory(
    val label: String,
    val shortLabel: String,
    val subtitleHint: String,
    val actionVerb: String
) {
    BOOKS("Books to Read", "Books", "Author or genre", "Read"),
    COURSES("Courses to Complete", "Courses", "Platform or instructor", "Complete"),
    SKILLS("Skills to Learn", "Skills", "Area or milestone", "Master"),
    LANGUAGES("Languages to Learn", "Languages", "Target level (e.g. A2, Conversational)", "Practice"),
    PODCASTS("Podcasts to Listen", "Podcasts", "Host or episode", "Listen"),
    PLACES("Places to Visit", "Places", "Country or region", "Visit"),
    RESTAURANTS("Restaurants to Visit", "Restaurants", "Cuisine or neighborhood", "Dine");

    companion object {
        fun fromRaw(raw: String): LifeListCategory =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: BOOKS
    }
}

enum class LifeListStatus(val label: String) {
    WISHLIST("To Do"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Done");

    companion object {
        fun fromRaw(raw: String): LifeListStatus =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: WISHLIST
    }
}

data class LifeListItem(
    val id: String = UUID.randomUUID().toString(),
    val category: String = LifeListCategory.BOOKS.name,
    val title: String = "",
    val subtitle: String = "",
    val status: String = LifeListStatus.WISHLIST.name,
    val progressPercent: Int = 0,
    val rating: Int = 0,
    val note: String = "",
    val targetDateKey: String = "",
    val completedDateKey: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

enum class CelebrationType(val label: String, val shortLabel: String, val defaultRepeatsYearly: Boolean) {
    BIRTHDAY("Birthday", "Birthday", true),
    ANNIVERSARY("Anniversary", "Anniversary", true),
    LIFE_GOAL("Life Goal", "Life Goal", false),
    ACHIEVEMENT("Achievement", "Achievement", false),
    SPECIAL_DAY("Special Occasion", "Special", true);

    companion object {
        fun fromRaw(raw: String): CelebrationType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: SPECIAL_DAY
    }
}

data class CelebrationMilestone(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val type: String = CelebrationType.LIFE_GOAL.name,
    val dateKey: String = DateUtils.todayKey(),
    val repeatsYearly: Boolean = false,
    val isAchieved: Boolean = false,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class UpcomingCelebration(
    val milestone: CelebrationMilestone,
    val daysUntil: Int,
    val isToday: Boolean
)

data class DailyTodoItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val timeLabel: String = "",
    val completed: Boolean = false,
    val sourceCalendarEventId: String = ""
)

object CelebrationCalendarHelper {
    /**
     * Computes days until the next occurrence (0 = today, 1..365 = upcoming) for recurring
     * annual celebrations (birthdays/anniversaries) or one-time milestones/goals.
     */
    fun daysUntilOccurrence(milestone: CelebrationMilestone, todayKey: String = DateUtils.todayKey()): Int {
        val cleanDate = milestone.dateKey.trim()
        if (!Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(cleanDate)) return 999

        if (!milestone.repeatsYearly) {
            return DateUtils.daysBetweenSigned(todayKey, cleanDate)
        }

        val (todayYear, todayMonthZero) = DateUtils.yearMonthOf(todayKey)
        val todayDay = DateUtils.dayNumberOf(todayKey).toIntOrNull() ?: 1
        val parts = cleanDate.split("-")
        val targetMonth = (parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12)
        val targetDay = (parts.getOrNull(2)?.toIntOrNull() ?: 1).coerceIn(1, 31)

        val todayCal = Calendar.getInstance().apply {
            set(todayYear, todayMonthZero, todayDay, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val thisYearCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, todayYear)
            set(Calendar.MONTH, targetMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, minOf(targetDay, maxDay))
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (thisYearCal.timeInMillis < todayCal.timeInMillis) {
            thisYearCal.add(Calendar.YEAR, 1)
            val maxDay = thisYearCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            thisYearCal.set(Calendar.DAY_OF_MONTH, minOf(targetDay, maxDay))
        }
        val diffMillis = thisYearCal.timeInMillis - todayCal.timeInMillis
        return (diffMillis / (24L * 60L * 60L * 1000L)).toInt().coerceAtLeast(0)
    }

    fun upcomingWithin(
        milestones: List<CelebrationMilestone>,
        withinDays: Int = 14,
        todayKey: String = DateUtils.todayKey()
    ): List<UpcomingCelebration> {
        return milestones.mapNotNull { m ->
            val days = daysUntilOccurrence(m, todayKey)
            if (days in 0..withinDays) {
                UpcomingCelebration(milestone = m, daysUntil = days, isToday = days == 0)
            } else {
                null
            }
        }.sortedWith(compareBy<UpcomingCelebration> { it.daysUntil }.thenBy { it.milestone.title })
    }

    val starterLifeListItems: List<LifeListItem> = listOf(
        LifeListItem(category = LifeListCategory.BOOKS.name, title = "Atomic Habits", subtitle = "James Clear", status = LifeListStatus.IN_PROGRESS.name, progressPercent = 35),
        LifeListItem(category = LifeListCategory.COURSES.name, title = "Learning How to Learn", subtitle = "Coursera", status = LifeListStatus.WISHLIST.name),
        LifeListItem(category = LifeListCategory.SKILLS.name, title = "Public Speaking & Storytelling", subtitle = "Weekly practice", status = LifeListStatus.IN_PROGRESS.name, progressPercent = 20),
        LifeListItem(category = LifeListCategory.LANGUAGES.name, title = "Spanish", subtitle = "Target: A2 Conversational", status = LifeListStatus.WISHLIST.name),
        LifeListItem(category = LifeListCategory.PODCASTS.name, title = "Huberman Lab", subtitle = "Health & Science", status = LifeListStatus.IN_PROGRESS.name, progressPercent = 50),
        LifeListItem(category = LifeListCategory.PLACES.name, title = "Kyoto, Japan", subtitle = "Autumn foliage trip", status = LifeListStatus.WISHLIST.name),
        LifeListItem(category = LifeListCategory.RESTAURANTS.name, title = "Neighborhood Artisan Bakery", subtitle = "Weekend brunch", status = LifeListStatus.WISHLIST.name)
    )
}
