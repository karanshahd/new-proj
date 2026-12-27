package com.example.data

import java.util.UUID

enum class GoalRecurrence(val label: String, val shortLabel: String) {
    DAILY("Daily", "Daily"),
    WEEKLY("Weekly (Any Day)", "Weekly"),
    DAYS_OF_WEEK("Specific Days of Week", "Weekdays"),
    MONTHLY("Monthly (Any Day)", "Monthly"),
    DAYS_OF_MONTH("Specific Days of Month", "Month Days"),
    SPECIFIC_MONTHS("Specific Months", "Yearly");

    companion object {
        fun fromRaw(raw: String): GoalRecurrence =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DAILY
    }
}

enum class GoalTrackingType(val label: String) {
    CHECKBOX("Check off"),
    COUNT("Count"),
    DURATION("Minutes");

    companion object {
        fun fromRaw(raw: String): GoalTrackingType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CHECKBOX
    }
}

enum class GoalCategory(val label: String) {
    HEALTH("Health"),
    CAREER("Work"),
    LEARNING("Learning"),
    FINANCE("Finance"),
    MINDFULNESS("Mind"),
    PERSONAL("Personal");

    companion object {
        fun fromRaw(raw: String): GoalCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PERSONAL
    }
}

enum class GoalPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String): GoalPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

/**
 * A customizable recurring goal that integrates into daily check-ins.
 *
 * Recurrence grains:
 * - DAILY: recurs every [intervalDays] days starting from [startDateKey] (1 = every day, 2 = alternate days, etc.)
 * - WEEKLY: flexible weekly goal across Sun..Sat targeting [targetValue] [unit]
 * - DAYS_OF_WEEK: active on chosen [daysOfWeek] (1 = Sun .. 7 = Sat)
 * - MONTHLY: flexible monthly goal across the calendar month targeting [targetValue] [unit]
 * - DAYS_OF_MONTH: active on chosen [daysOfMonth] (1..31) and/or [includeLastDayOfMonth]
 * - SPECIFIC_MONTHS: active during chosen [monthsOfYear] (1 = Jan .. 12 = Dec), optionally restricted to [daysOfMonth]
 */
data class GoalItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val description: String = "",
    val category: String = GoalCategory.PERSONAL.name,
    val priority: String = GoalPriority.MEDIUM.name,
    val recurrence: String = GoalRecurrence.DAILY.name,
    val intervalDays: Int = 1,
    val daysOfWeek: List<Int> = emptyList(),        // 1=Sun .. 7=Sat (Calendar.SUNDAY..SATURDAY)
    val daysOfMonth: List<Int> = emptyList(),       // 1..31
    val includeLastDayOfMonth: Boolean = false,
    val monthsOfYear: List<Int> = emptyList(),      // 1=Jan .. 12=Dec
    val trackingType: String = GoalTrackingType.CHECKBOX.name,
    val targetValue: Double = 1.0,
    val stepValue: Double = 1.0,
    val unit: String = "",
    val startDateKey: String = DateUtils.todayKey(),
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class GoalDayStatus(
    val goal: GoalItem,
    val dateKey: String,
    val todayValue: Double,
    val periodValue: Double,
    val targetValue: Double,
    val periodLabel: String,
    val isCompleted: Boolean
) {
    val progressFraction: Float
        get() = if (targetValue <= 0.0) 0f else (periodValue / targetValue).toFloat().coerceIn(0f, 1f)
}

object GoalScheduleEngine {

    private val dowShortNames = mapOf(
        1 to "Sun", 2 to "Mon", 3 to "Tue", 4 to "Wed",
        5 to "Thu", 6 to "Fri", 7 to "Sat"
    )

    fun isGoalActiveOnDate(goal: GoalItem, dateKey: String): Boolean {
        if (!goal.active) return false
        val start = goal.startDateKey.ifBlank { "1970-01-01" }
        if (dateKey < start) return false

        val recurrence = GoalRecurrence.fromRaw(goal.recurrence)
        val dow = DateUtils.dayOfWeekNumber(dateKey)        // 1..7
        val dom = DateUtils.dayOfMonthNumber(dateKey)       // 1..31
        val isLastDom = DateUtils.isLastDayOfMonth(dateKey)
        val month1Based = DateUtils.yearMonthOf(dateKey).second + 1 // 1..12

        return when (recurrence) {
            GoalRecurrence.DAILY -> {
                val interval = goal.intervalDays.coerceAtLeast(1)
                if (interval == 1) true
                else {
                    val diff = DateUtils.daysBetweenSigned(start, dateKey)
                    diff >= 0 && (diff % interval == 0)
                }
            }

            GoalRecurrence.WEEKLY -> true // Flexible anytime during the week

            GoalRecurrence.DAYS_OF_WEEK -> {
                if (goal.daysOfWeek.isEmpty()) true else dow in goal.daysOfWeek
            }

            GoalRecurrence.MONTHLY -> true // Flexible anytime during the month

            GoalRecurrence.DAYS_OF_MONTH -> {
                (dom in goal.daysOfMonth) ||
                    (goal.includeLastDayOfMonth && isLastDom) ||
                    (goal.daysOfMonth.isEmpty() && !goal.includeLastDayOfMonth)
            }

            GoalRecurrence.SPECIFIC_MONTHS -> {
                val monthMatches = goal.monthsOfYear.isEmpty() || month1Based in goal.monthsOfYear
                if (!monthMatches) return false
                if (goal.daysOfMonth.isEmpty() && !goal.includeLastDayOfMonth) {
                    true
                } else {
                    (dom in goal.daysOfMonth) || (goal.includeLastDayOfMonth && isLastDom)
                }
            }
        }
    }

    fun evaluateForDate(
        goals: List<GoalItem>,
        dateKey: String,
        draftEntry: DailyEntry,
        allEntries: List<DailyEntry>
    ): List<GoalDayStatus> {
        val entriesByDate = allEntries.associateBy { it.dateKey }.toMutableMap()
        entriesByDate[draftEntry.dateKey] = draftEntry

        val (weekStart, weekEnd) = DateUtils.weekBoundsFor(dateKey)
        val weekKeys = DateUtils.dateKeysInRange(weekStart, weekEnd)
        val (yr, mo) = DateUtils.yearMonthOf(dateKey)
        val monthPrefix = DateUtils.monthPrefix(yr, mo)

        return goals
            .filter { isGoalActiveOnDate(it, dateKey) }
            .sortedWith(
                compareByDescending<GoalItem> { GoalPriority.fromRaw(it.priority).ordinal }
                    .thenBy { GoalRecurrence.fromRaw(it.recurrence).ordinal }
                    .thenBy { it.createdAtMillis }
            )
            .map { goal ->
                val recurrence = GoalRecurrence.fromRaw(goal.recurrence)
                val todayVal = entriesByDate[dateKey]?.goalProgress?.get(goal.id) ?: 0.0
                val target = goal.targetValue.coerceAtLeast(1.0)

                val (periodVal, periodLabel) = when (recurrence) {
                    GoalRecurrence.WEEKLY -> {
                        val sum = weekKeys.sumOf { dk -> entriesByDate[dk]?.goalProgress?.get(goal.id) ?: 0.0 }
                        sum to "this week"
                    }

                    GoalRecurrence.MONTHLY -> {
                        val sum = entriesByDate.values
                            .filter { it.dateKey.startsWith(monthPrefix) }
                            .sumOf { it.goalProgress[goal.id] ?: 0.0 }
                        sum to "this month"
                    }

                    GoalRecurrence.SPECIFIC_MONTHS -> {
                        if (goal.daysOfMonth.isEmpty() && !goal.includeLastDayOfMonth) {
                            val sum = entriesByDate.values
                                .filter { it.dateKey.startsWith(monthPrefix) }
                                .sumOf { it.goalProgress[goal.id] ?: 0.0 }
                            sum to "in ${DateUtils.monthShortName(mo)}"
                        } else {
                            todayVal to "today"
                        }
                    }

                    else -> todayVal to "today"
                }

                GoalDayStatus(
                    goal = goal,
                    dateKey = dateKey,
                    todayValue = todayVal,
                    periodValue = periodVal,
                    targetValue = target,
                    periodLabel = periodLabel,
                    isCompleted = periodVal >= target
                )
            }
    }

    fun formatScheduleSummary(goal: GoalItem): String {
        val recurrence = GoalRecurrence.fromRaw(goal.recurrence)
        val schedulePart = when (recurrence) {
            GoalRecurrence.DAILY -> if (goal.intervalDays <= 1) "Every day" else "Every ${goal.intervalDays} days"
            GoalRecurrence.WEEKLY -> "Weekly (any day)"
            GoalRecurrence.DAYS_OF_WEEK -> {
                if (goal.daysOfWeek.isEmpty()) "Every day"
                else goal.daysOfWeek.sorted().mapNotNull { dowShortNames[it] }.joinToString(", ")
            }
            GoalRecurrence.MONTHLY -> "Monthly (any day)"
            GoalRecurrence.DAYS_OF_MONTH -> {
                val parts = goal.daysOfMonth.sorted().map { ordinal(it) }.toMutableList()
                if (goal.includeLastDayOfMonth) parts.add("Last day")
                if (parts.isEmpty()) "Monthly" else "On ${parts.joinToString(", ")}"
            }
            GoalRecurrence.SPECIFIC_MONTHS -> {
                val months = if (goal.monthsOfYear.isEmpty()) "All months"
                else goal.monthsOfYear.sorted().joinToString(", ") { DateUtils.monthShortName(it - 1) }
                val days = buildList {
                    goal.daysOfMonth.sorted().forEach { add(ordinal(it)) }
                    if (goal.includeLastDayOfMonth) add("Last day")
                }
                if (days.isEmpty()) months else "$months (${days.joinToString(", ")})"
            }
        }

        val trackingPart = formatTargetSummary(goal)
        return "$schedulePart • $trackingPart"
    }

    fun formatTargetSummary(goal: GoalItem): String {
        val type = GoalTrackingType.fromRaw(goal.trackingType)
        val targetStr = formatCleanNumber(goal.targetValue)
        return when (type) {
            GoalTrackingType.CHECKBOX -> {
                val rec = GoalRecurrence.fromRaw(goal.recurrence)
                if ((rec == GoalRecurrence.WEEKLY || rec == GoalRecurrence.MONTHLY || rec == GoalRecurrence.SPECIFIC_MONTHS) && goal.targetValue > 1.0) {
                    "${targetStr}× target"
                } else {
                    "Check off"
                }
            }
            GoalTrackingType.DURATION -> "$targetStr min"
            GoalTrackingType.COUNT -> {
                val u = goal.unit.trim().ifEmpty { "times" }
                "$targetStr $u"
            }
        }
    }

    fun formatProgressValue(value: Double, goal: GoalItem): String {
        val clean = formatCleanNumber(value)
        return when (GoalTrackingType.fromRaw(goal.trackingType)) {
            GoalTrackingType.DURATION -> "${clean}m"
            GoalTrackingType.COUNT -> {
                val u = goal.unit.trim()
                if (u.isEmpty()) clean else "$clean $u"
            }
            GoalTrackingType.CHECKBOX -> clean
        }
    }

    fun formatCleanNumber(v: Double): String {
        return if (v % 1.0 == 0.0) v.toLong().toString() else "%.1f".format(v)
    }

    private fun ordinal(day: Int): String {
        val suffix = when {
            day in 11..13 -> "th"
            day % 10 == 1 -> "st"
            day % 10 == 2 -> "nd"
            day % 10 == 3 -> "rd"
            else -> "th"
        }
        return "$day$suffix"
    }

    val starterGoals: List<GoalItem>
        get() = listOf(
            GoalItem(
                title = "Read 20 pages",
                description = "Build a calm evening reading habit",
                category = GoalCategory.LEARNING.name,
                priority = GoalPriority.MEDIUM.name,
                recurrence = GoalRecurrence.DAILY.name,
                intervalDays = 1,
                trackingType = GoalTrackingType.COUNT.name,
                targetValue = 20.0,
                stepValue = 5.0,
                unit = "pages"
            ),
            GoalItem(
                title = "Strength or cardio workout",
                description = "Stay consistent three days a week",
                category = GoalCategory.HEALTH.name,
                priority = GoalPriority.HIGH.name,
                recurrence = GoalRecurrence.DAYS_OF_WEEK.name,
                daysOfWeek = listOf(2, 4, 6), // Mon, Wed, Fri
                trackingType = GoalTrackingType.DURATION.name,
                targetValue = 45.0,
                stepValue = 15.0,
                unit = "min"
            ),
            GoalItem(
                title = "Cook healthy meals at home",
                description = "Flexible 4 times anytime during the week",
                category = GoalCategory.HEALTH.name,
                priority = GoalPriority.MEDIUM.name,
                recurrence = GoalRecurrence.WEEKLY.name,
                trackingType = GoalTrackingType.COUNT.name,
                targetValue = 4.0,
                stepValue = 1.0,
                unit = "meals"
            ),
            GoalItem(
                title = "Review monthly budget & bills",
                description = "Check ₹ spending and pay recurring bills",
                category = GoalCategory.FINANCE.name,
                priority = GoalPriority.HIGH.name,
                recurrence = GoalRecurrence.DAYS_OF_MONTH.name,
                daysOfMonth = listOf(1, 15),
                trackingType = GoalTrackingType.CHECKBOX.name,
                targetValue = 1.0,
                stepValue = 1.0
            ),
            GoalItem(
                title = "Quarterly life & goal reset",
                description = "Reflect on progress every quarter",
                category = GoalCategory.MINDFULNESS.name,
                priority = GoalPriority.MEDIUM.name,
                recurrence = GoalRecurrence.SPECIFIC_MONTHS.name,
                monthsOfYear = listOf(3, 6, 9, 12),
                daysOfMonth = listOf(1),
                trackingType = GoalTrackingType.CHECKBOX.name,
                targetValue = 1.0,
                stepValue = 1.0
            )
        )
}
