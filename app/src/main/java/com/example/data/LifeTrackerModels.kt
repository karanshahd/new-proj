package com.example.data

import java.util.UUID

enum class UserGender(val label: String) {
    UNSPECIFIED("Prefer not to say"),
    FEMALE("Female"),
    MALE("Male"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): UserGender =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: UNSPECIFIED
    }
}

data class UserProfile(
    val id: String = "local_profile",
    val displayName: String = "",
    val gender: String = UserGender.UNSPECIFIED.name,
    val sleepGoalHours: Double = 8.0,
    val stepsGoal: Long = 8000L,
    val readingGoalMinutes: Long = 30L,
    val screenTimeLimitMinutes: Long = 180L,
    val waterGoalGlasses: Long = 8L,
    val monthlySpendingBudget: Double = 15000.0,
    val currencySymbol: String = "₹",
    val averageCycleLengthDays: Int = 28,
    val averagePeriodLengthDays: Int = 5,
    val trackCycleEnabled: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val resolvedGender: UserGender
        get() = UserGender.fromRaw(gender)

    val isFemale: Boolean
        get() = resolvedGender == UserGender.FEMALE

    /** Period & cycle tracking is exclusively available for female profiles. */
    val isCycleTrackingActive: Boolean
        get() = isFemale && trackCycleEnabled
}

enum class PeriodFlow(val label: String, val shortLabel: String) {
    NONE("None", "None"),
    SPOTTING("Spotting", "Spot"),
    LIGHT("Light", "Light"),
    MEDIUM("Medium", "Med"),
    HEAVY("Heavy", "Heavy");

    companion object {
        fun fromRaw(raw: String): PeriodFlow =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class SpendingCategory(val label: String, val shortLabel: String) {
    FOOD("Food & Dining", "Food"),
    GROCERIES("Groceries", "Groceries"),
    TRANSPORT("Transport", "Transport"),
    BILLS("Bills & Utilities", "Bills"),
    SHOPPING("Shopping", "Shopping"),
    HEALTH("Health & Care", "Health"),
    FUN("Fun & Social", "Fun"),
    OTHER("Other", "Other");

    companion object {
        fun fromRaw(raw: String): SpendingCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

data class ExpenseItem(
    val id: String = UUID.randomUUID().toString(),
    val amount: Double = 0.0,
    val category: String = SpendingCategory.FOOD.name,
    val note: String = "",
    val accountId: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class VoiceMemoItem(
    val id: String = UUID.randomUUID().toString(),
    val filePath: String = "",
    val durationSeconds: Int = 0,
    val title: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class DailyEntry(
    val id: String = "",
    val dateKey: String = "",
    val moodScore: Long = 0L,
    val moodEmoji: String = "",
    val moodLabel: String = "",
    val energyScore: Long = 0L,
    val calmScore: Long = 0L,
    val moodTags: List<String> = emptyList(),
    val sleepHours: Double = 0.0,
    val sleepQuality: Long = 0L,
    val exerciseMinutes: Long = 0L,
    val exerciseType: String = "",
    val stepsCount: Long = 0L,
    val restingHeartRate: Long = 0L,
    val periodFlow: String = PeriodFlow.NONE.name,
    val cycleDay: Int = 0,
    val cyclePhase: String = "",
    val cycleSymptoms: List<String> = emptyList(),
    val healthSyncSources: List<String> = emptyList(),
    val waterGlasses: Long = 0L,
    val readingMinutes: Long = 0L,
    val bookTitle: String = "",
    val screenTimeMinutes: Long = 0L,
    val computerScreenTimeMinutes: Long = 0L,
    val computerScreenCategory: String = "",
    val focusMinutes: Long = 0L,
    val spendingAmount: Double = 0.0,
    val spendingNote: String = "",
    val expenses: List<ExpenseItem> = emptyList(),
    val visitedPlaces: List<VisitedPlaceItem> = emptyList(),
    val completedHabitIds: List<String> = emptyList(),
    val takenMedicineIds: List<String> = emptyList(),
    val goalProgress: Map<String, Double> = emptyMap(),
    val loggedTimeText: String = "",
    val locationName: String = "",
    val weatherCondition: String = "",
    val weatherCode: Int = -1,
    val temperatureC: Double = NO_TEMPERATURE,
    val humidityPercent: Int = -1,
    val precipitationChancePercent: Int = -1,
    val sunriseTime: String = "",
    val sunsetTime: String = "",
    val daylightMinutes: Int = 0,
    val moonPhaseName: String = "",
    val moonIlluminationPercent: Int = -1,
    val promptQuestion: String = "",
    val journalText: String = "",
    val gratitudeText: String = "",
    val highlightText: String = "",
    val diaryTitle: String = "",
    val diaryText: String = "",
    val diaryBgColorHex: String = "",
    val diaryTextColorHex: String = "",
    val inkStrokesJson: String = "",
    val photoPath: String = "",
    val photoCaption: String = "",
    val dailyTodos: List<DailyTodoItem> = emptyList(),
    val voiceMemos: List<VoiceMemoItem> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val totalSpending: Double
        get() = if (expenses.isNotEmpty()) expenses.sumOf { it.amount } else spendingAmount

    val totalScreenTimeMinutes: Long
        get() = screenTimeMinutes + computerScreenTimeMinutes

    val hasWeather: Boolean
        get() = weatherCondition.isNotBlank() && temperatureC > -100.0

    val hasPeriodLogged: Boolean
        get() = PeriodFlow.fromRaw(periodFlow) != PeriodFlow.NONE || cycleSymptoms.isNotEmpty()

    val hasVoiceMemos: Boolean
        get() = voiceMemos.isNotEmpty()

    val hasDiaryOrInk: Boolean
        get() = diaryTitle.isNotBlank() || diaryText.isNotBlank() ||
            (inkStrokesJson.isNotBlank() && inkStrokesJson != "[]") ||
            voiceMemos.isNotEmpty()

    val hasPhoto: Boolean
        get() = photoPath.isNotBlank()

    fun loggedPromptCount(): Int {
        var count = 0
        if (moodScore > 0 || moodEmoji.isNotBlank()) count++
        if (energyScore > 0 || calmScore > 0) count++
        if (sleepHours > 0.0) count++
        if (exerciseMinutes > 0 || stepsCount > 0 || restingHeartRate > 0) count++
        if (waterGlasses > 0) count++
        if (readingMinutes > 0 || bookTitle.isNotBlank()) count++
        if (screenTimeMinutes > 0 || computerScreenTimeMinutes > 0 || focusMinutes > 0) count++
        if (completedHabitIds.isNotEmpty()) count++
        if (takenMedicineIds.isNotEmpty() || hasPeriodLogged) count++
        if (goalProgress.values.any { it > 0.0 } || dailyTodos.isNotEmpty()) count++
        if (totalSpending > 0.0 || spendingNote.isNotBlank()) count++
        if (journalText.isNotBlank() || gratitudeText.isNotBlank() || highlightText.isNotBlank() || hasDiaryOrInk || hasPhoto || visitedPlaces.isNotEmpty()) count++
        return count
    }

    fun hasAnyContent(): Boolean = loggedPromptCount() > 0

    companion object {
        const val TOTAL_PROMPT_PILLARS = 12
        const val NO_TEMPERATURE = -999.0

        fun blankFor(dateKey: String): DailyEntry = DailyEntry(
            id = dateKey,
            dateKey = dateKey,
            promptQuestion = DateUtils.dailyPromptFor(dateKey)
        )
    }
}

enum class HabitCategory(val label: String) {
    BODY("Body"),
    MIND("Mind"),
    HOME("Home"),
    SOCIAL("Social"),
    FINANCE("Finance");

    companion object {
        fun fromRaw(raw: String): HabitCategory =
            entries.firstOrNull { it.name == raw } ?: BODY
    }
}

data class HabitItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val category: String = HabitCategory.BODY.name,
    val cue: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

enum class MedicineTimeOfDay(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    BEDTIME("Bedtime");

    companion object {
        fun fromRaw(raw: String): MedicineTimeOfDay =
            entries.firstOrNull { it.name == raw } ?: MORNING
    }
}

enum class MedicineFrequency(val label: String, val shortLabel: String) {
    DAILY("Every day", "Daily"),
    TWICE_DAILY("Twice a day", "2× daily"),
    ALTERNATE_DAYS("Every 2 days", "Alt days"),
    EVERY_N_DAYS("Every N days", "Custom interval"),
    SPECIFIC_DAYS("Specific weekdays", "Weekdays"),
    WEEKLY("Once a week", "Weekly"),
    MONTHLY("Monthly", "Monthly"),
    AS_NEEDED("As needed", "As needed");

    companion object {
        fun fromRaw(raw: String): MedicineFrequency =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DAILY
    }
}

data class MedicineItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val dosage: String = "",
    val timeOfDay: String = MedicineTimeOfDay.MORNING.name,
    val frequency: String = MedicineFrequency.DAILY.name,
    val intervalDays: Int = 2,
    val daysOfWeek: List<Int> = emptyList(),
    val dayOfMonth: Int = 1,
    val startDateKey: String = "",
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

object MedicineScheduleHelper {
    private val weekdayShorts = mapOf(
        1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun"
    )

    fun isDueOnDate(med: MedicineItem, dateKey: String): Boolean {
        if (!med.active) return false
        val freq = MedicineFrequency.fromRaw(med.frequency)
        val anchorKey = med.startDateKey.ifBlank { dateKey }
        return when (freq) {
            MedicineFrequency.DAILY,
            MedicineFrequency.TWICE_DAILY,
            MedicineFrequency.AS_NEEDED -> true

            MedicineFrequency.ALTERNATE_DAYS -> {
                val diff = kotlin.math.abs(DateUtils.daysBetweenSigned(anchorKey, dateKey))
                diff % 2 == 0
            }

            MedicineFrequency.EVERY_N_DAYS -> {
                val step = med.intervalDays.coerceIn(1, 90)
                val diff = kotlin.math.abs(DateUtils.daysBetweenSigned(anchorKey, dateKey))
                diff % step == 0
            }

            MedicineFrequency.SPECIFIC_DAYS -> {
                val targetDays = med.daysOfWeek.ifEmpty { listOf(DateUtils.dayOfWeekMon1Sun7(anchorKey)) }
                DateUtils.dayOfWeekMon1Sun7(dateKey) in targetDays
            }

            MedicineFrequency.WEEKLY -> {
                val targetDay = med.daysOfWeek.firstOrNull() ?: DateUtils.dayOfWeekMon1Sun7(anchorKey)
                DateUtils.dayOfWeekMon1Sun7(dateKey) == targetDay
            }

            MedicineFrequency.MONTHLY -> {
                val day = DateUtils.dayOfMonthNumber(dateKey)
                val lastDay = DateUtils.lastDayOfMonth(dateKey)
                val target = med.dayOfMonth.coerceIn(1, 31)
                day == minOf(target, lastDay)
            }
        }
    }

    fun formatFrequencySummary(med: MedicineItem): String {
        val freq = MedicineFrequency.fromRaw(med.frequency)
        return when (freq) {
            MedicineFrequency.DAILY -> "Daily"
            MedicineFrequency.TWICE_DAILY -> "Twice daily"
            MedicineFrequency.ALTERNATE_DAYS -> "Every 2 days"
            MedicineFrequency.EVERY_N_DAYS -> "Every ${med.intervalDays.coerceIn(1, 90)} days"
            MedicineFrequency.SPECIFIC_DAYS -> {
                val labels = med.daysOfWeek.sorted().mapNotNull { weekdayShorts[it] }
                if (labels.isEmpty()) "Specific days" else labels.joinToString(", ")
            }
            MedicineFrequency.WEEKLY -> {
                val day = med.daysOfWeek.firstOrNull()?.let { weekdayShorts[it] }
                if (day != null) "Weekly ($day)" else "Weekly"
            }
            MedicineFrequency.MONTHLY -> "Monthly (Day ${med.dayOfMonth.coerceIn(1, 31)})"
            MedicineFrequency.AS_NEEDED -> "As needed"
        }
    }
}

enum class JournalTileId(val label: String, val subtitle: String) {
    WATER("Water", "Hydration bottle & goal"),
    MOOD("Mood & Energy", "Mood, energy, calm & tags"),
    SLEEP("Sleep", "Hours & rest quality"),
    MOVEMENT("Movement", "Steps, workout & heart rate"),
    AGENDA("Calendar & To-Do", "Meetings, reminders & daily tasks"),
    GOALS("Goals", "Scheduled recurring targets"),
    HABITS("Habits", "Daily checklist"),
    MEDICINE("Medicines", "Scheduled doses & log"),
    SPENDING("Spending & Banks", "Expenses, bank & card balances"),
    MIND("Mind & Reading", "Reading minutes & book"),
    SCREEN("Screen & Focus", "Phone + PC screen & focus"),
    PLACES("Places Visited", "Daily check-ins & spots"),
    PHOTO("Photo Memory", "Photo of the day & caption"),
    DIARY("Diary & Ink", "Freeform diary & S-Pen sketch"),
    REFLECTION("Reflection", "Daily prompt, gratitude & win"),
    CYCLE("Cycle", "Period flow & symptoms");

    companion object {
        val defaultOrder: List<JournalTileId> = listOf(
            WATER, MOOD,
            SLEEP, MOVEMENT,
            AGENDA, GOALS,
            HABITS, MEDICINE,
            SPENDING, PLACES,
            MIND, SCREEN,
            PHOTO, REFLECTION,
            CYCLE
        )

        fun fromRaw(raw: String): JournalTileId? =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }
}

data class DayleafSnapshot(
    val schemaVersion: Int = 13,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val profile: UserProfile = UserProfile(),
    val entries: List<DailyEntry> = emptyList(),
    val habits: List<HabitItem> = emptyList(),
    val medicines: List<MedicineItem> = emptyList(),
    val goals: List<GoalItem> = emptyList(),
    val lifeListItems: List<LifeListItem> = emptyList(),
    val celebrations: List<CelebrationMilestone> = emptyList(),
    val financeAccounts: List<FinanceAccount> = emptyList(),
    val lifeExtensions: LifeExtensionsBundle = LifeExtensionsBundle()
)

object TrackerCatalog {
    val moodLabels = listOf(
        1L to "Rough",
        2L to "Low",
        3L to "Steady",
        4L to "Good",
        5L to "Radiant"
    )

    val moodTags = listOf(
        "Calm", "Grateful", "Focused", "Inspired",
        "Restless", "Tired", "Social", "Overwhelmed",
        "Outdoors", "Creative", "Grounded", "Cozy"
    )

    val cycleSymptoms = listOf(
        "Cramps", "Fatigue", "Bloating", "Headache",
        "Backache", "Cravings", "Tender", "High Energy"
    )

    val exerciseTypes = listOf(
        "Walk", "Run", "Strength", "Yoga", "Cycling", "Swim", "Stretch", "HIIT", "Rest"
    )

    val sleepQuickPresets = listOf(5.5, 6.5, 7.0, 7.5, 8.0, 9.0)
    val exerciseQuickMinutes = listOf(15L, 30L, 45L, 60L)
    val stepsQuickPresets = listOf(3000L, 5000L, 8000L, 10000L, 12000L)
    val readingQuickMinutes = listOf(10L, 20L, 30L, 45L, 60L)
    val screenQuickMinutes = listOf(60L, 120L, 180L, 240L, 300L)
    val focusQuickMinutes = listOf(30L, 60L, 120L, 180L)
    val quickSpendAmounts = listOf(50.0, 100.0, 200.0, 500.0, 1000.0)

    val starterHabits = listOf(
        Triple("Morning sunlight (10 min)", HabitCategory.BODY, "Right after waking up"),
        Triple("No phone first 30 min", HabitCategory.MIND, "Keep phone outside bedroom"),
        Triple("10 min stretch or mobility", HabitCategory.BODY, "Mid-afternoon break"),
        Triple("Tidy desk before bed", HabitCategory.HOME, "After closing laptop"),
        Triple("Message a friend or family", HabitCategory.SOCIAL, "During lunch"),
        Triple("Review daily spending", HabitCategory.FINANCE, "Log expenses before sleep")
    )

    val starterMedicines = listOf(
        Triple("Vitamin D3", "2000 IU", MedicineTimeOfDay.MORNING),
        Triple("Omega-3", "1 capsule", MedicineTimeOfDay.MORNING),
        Triple("Magnesium Glycinate", "200 mg", MedicineTimeOfDay.BEDTIME)
    )
}
