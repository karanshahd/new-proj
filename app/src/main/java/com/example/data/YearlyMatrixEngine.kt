package com.example.data

import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

enum class YearlyMatrixMetric(
    val label: String,
    val paletteKey: String,
    val subtitle: String
) {
    MOOD("Mood", "mood", "Daily emotional weather (1–5)"),
    ENERGY("Energy", "mood", "Daily vitality level (1–5)"),
    SLEEP("Sleep", "sleep", "Hours slept each night"),
    STEPS("Steps", "steps", "Daily footsteps toward goal"),
    WATER("Water", "water", "Glasses of water hydrated"),
    SPENDING("Spending", "spending", "Daily spend vs budget pace"),
    GOALS("Goals", "goals", "Recurring goals completed"),
    HABITS("Habits", "habits", "Daily habits checked off"),
    READING("Reading", "reading", "Minutes spent reading"),
    SCREEN_TIME("Screen", "screen", "Daily screen time vs limit"),
    EXERCISE("Exercise", "exercise", "Active workout minutes"),
    CYCLE("Cycle", "cycle", "Period flow & logged cycle days")
}

data class MatrixLegendItem(
    val level: Int,
    val label: String,
    val colorArgb: Long
)

data class YearlyCell(
    val dayOfMonth: Int,
    val monthIndex: Int, // 0..11
    val dateKey: String?,
    val isValidDate: Boolean,
    val isLogged: Boolean,
    val level: Int,
    val colorArgb: Long,
    val valueSummary: String
)

data class YearlyMatrixData(
    val year: Int,
    val metric: YearlyMatrixMetric,
    val legend: List<MatrixLegendItem>,
    val rows: List<List<YearlyCell>>, // 31 rows (day 1..31), each with 12 month cells
    val loggedDaysInYear: Int,
    val yearHighlightSummary: String
)

object YearlyMatrixEngine {

    val MONTH_INITIALS = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")

    fun compute(
        year: Int,
        metric: YearlyMatrixMetric,
        entries: List<DailyEntry>,
        goals: List<GoalItem>,
        habits: List<HabitItem>,
        profile: UserProfile
    ): YearlyMatrixData {
        val currency = profile.currencySymbol.ifBlank { "₹" }
        val entryByDate = entries.associateBy { it.dateKey }
        val activeHabitsCount = habits.count { it.active }
        val activeGoals = goals.filter { it.active }
        val dailyBudget = if (profile.monthlySpendingBudget > 0.0) profile.monthlySpendingBudget / 30.0 else 500.0
        val legend = buildLegend(metric, profile, currency, dailyBudget)

        val cal = Calendar.getInstance()
        val daysInMonth = IntArray(12) { month ->
            cal.clear()
            cal.set(year, month, 1)
            cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

        var loggedDays = 0
        var numericSum = 0.0
        var numericCount = 0

        val rows = (1..31).map { day ->
            (0..11).map { month ->
                val valid = day <= daysInMonth[month]
                if (!valid) {
                    YearlyCell(
                        dayOfMonth = day,
                        monthIndex = month,
                        dateKey = null,
                        isValidDate = false,
                        isLogged = false,
                        level = -1,
                        colorArgb = 0x00000000L,
                        valueSummary = ""
                    )
                } else {
                    val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                    val entry = entryByDate[dateKey]
                    val evaluated = evaluateDay(
                        metric = metric,
                        dateKey = dateKey,
                        entry = entry,
                        activeGoals = activeGoals,
                        activeHabitsCount = activeHabitsCount,
                        profile = profile,
                        currency = currency,
                        dailyBudget = dailyBudget,
                        legend = legend
                    )
                    if (evaluated.isLogged) {
                        loggedDays++
                        if (evaluated.numericValue >= 0.0) {
                            numericSum += evaluated.numericValue
                            numericCount++
                        }
                    }
                    YearlyCell(
                        dayOfMonth = day,
                        monthIndex = month,
                        dateKey = dateKey,
                        isValidDate = true,
                        isLogged = evaluated.isLogged,
                        level = evaluated.level,
                        colorArgb = evaluated.colorArgb,
                        valueSummary = evaluated.summary
                    )
                }
            }
        }

        val highlight = buildHighlightSummary(metric, loggedDays, numericSum, numericCount, currency)
        return YearlyMatrixData(
            year = year,
            metric = metric,
            legend = legend,
            rows = rows,
            loggedDaysInYear = loggedDays,
            yearHighlightSummary = highlight
        )
    }

    private data class DayEval(
        val isLogged: Boolean,
        val level: Int,
        val colorArgb: Long,
        val summary: String,
        val numericValue: Double = -1.0
    )

    private fun evaluateDay(
        metric: YearlyMatrixMetric,
        dateKey: String,
        entry: DailyEntry?,
        activeGoals: List<GoalItem>,
        activeHabitsCount: Int,
        profile: UserProfile,
        currency: String,
        dailyBudget: Double,
        legend: List<MatrixLegendItem>
    ): DayEval {
        if (entry == null) {
            return DayEval(false, 0, 0L, "No entry logged")
        }

        fun colorForLevel(lvl: Int): Long =
            legend.firstOrNull { it.level == lvl }?.colorArgb ?: legend.last().colorArgb

        return when (metric) {
            YearlyMatrixMetric.MOOD -> {
                if (entry.moodScore <= 0L) DayEval(false, 0, 0L, "Mood not logged")
                else {
                    val lvl = entry.moodScore.toInt().coerceIn(1, 5)
                    val lbl = TrackerCatalog.moodLabels.firstOrNull { it.first == entry.moodScore }?.second ?: "$lvl/5"
                    DayEval(true, lvl, colorForLevel(lvl), "$lbl ($lvl/5)", lvl.toDouble())
                }
            }

            YearlyMatrixMetric.ENERGY -> {
                if (entry.energyScore <= 0L) DayEval(false, 0, 0L, "Energy not logged")
                else {
                    val lvl = entry.energyScore.toInt().coerceIn(1, 5)
                    DayEval(true, lvl, colorForLevel(lvl), "Energy $lvl/5", lvl.toDouble())
                }
            }

            YearlyMatrixMetric.SLEEP -> {
                if (entry.sleepHours <= 0.0) DayEval(false, 0, 0L, "Sleep not logged")
                else {
                    val h = entry.sleepHours
                    val lvl = when {
                        h < 5.5 -> 1
                        h < 6.5 -> 2
                        h < 7.5 -> 3
                        h < 8.5 -> 4
                        else -> 5
                    }
                    DayEval(true, lvl, colorForLevel(lvl), "${"%.1f".format(h)} hrs slept", h)
                }
            }

            YearlyMatrixMetric.STEPS -> {
                if (entry.stepsCount <= 0L) DayEval(false, 0, 0L, "Steps not logged")
                else {
                    val goal = profile.stepsGoal.coerceAtLeast(2000L).toDouble()
                    val ratio = entry.stepsCount / goal
                    val lvl = when {
                        ratio < 0.35 -> 1
                        ratio < 0.65 -> 2
                        ratio < 0.90 -> 3
                        ratio < 1.15 -> 4
                        else -> 5
                    }
                    DayEval(true, lvl, colorForLevel(lvl), "${"%,d".format(entry.stepsCount)} steps", entry.stepsCount.toDouble())
                }
            }

            YearlyMatrixMetric.WATER -> {
                if (entry.waterGlasses <= 0L) DayEval(false, 0, 0L, "Water not logged")
                else {
                    val goal = profile.waterGoalGlasses.coerceAtLeast(4L).toDouble()
                    val ratio = entry.waterGlasses / goal
                    val lvl = when {
                        ratio < 0.30 -> 1
                        ratio < 0.60 -> 2
                        ratio < 0.85 -> 3
                        ratio < 1.0 -> 4
                        else -> 5
                    }
                    DayEval(true, lvl, colorForLevel(lvl), "${entry.waterGlasses} glasses", entry.waterGlasses.toDouble())
                }
            }

            YearlyMatrixMetric.SPENDING -> {
                val spent = entry.totalSpending
                if (!entry.hasAnyContent()) DayEval(false, 0, 0L, "No entry logged")
                else if (spent <= 0.0) {
                    DayEval(true, 1, colorForLevel(1), "${currency}0 (No-spend day)", 0.0)
                } else {
                    val ratio = spent / dailyBudget.coerceAtLeast(100.0)
                    val lvl = when {
                        ratio <= 0.50 -> 2
                        ratio <= 1.0 -> 3
                        ratio <= 1.5 -> 4
                        else -> 5
                    }
                    DayEval(true, lvl, colorForLevel(lvl), "$currency${"%,.0f".format(spent)} spent", spent)
                }
            }

            YearlyMatrixMetric.GOALS -> {
                val due = activeGoals.filter { GoalScheduleEngine.isGoalActiveOnDate(it, dateKey) }
                if (due.isEmpty() || !entry.hasAnyContent()) {
                    DayEval(false, 0, 0L, "No goals logged")
                } else {
                    val done = due.count { g ->
                        val v = entry.goalProgress[g.id] ?: 0.0
                        if (GoalTrackingType.fromRaw(g.trackingType) == GoalTrackingType.CHECKBOX) v >= 1.0
                        else v >= g.targetValue.coerceAtLeast(1.0)
                    }
                    val pct = ((done * 100.0) / due.size).roundToInt()
                    val lvl = when {
                        pct == 0 -> 1
                        pct < 50 -> 2
                        pct < 100 -> 3
                        else -> 4
                    }
                    DayEval(true, lvl, colorForLevel(lvl), "$done/${due.size} goals ($pct%)", pct.toDouble())
                }
            }

            YearlyMatrixMetric.HABITS -> {
                if (activeHabitsCount == 0 || !entry.hasAnyContent()) {
                    DayEval(false, 0, 0L, "Habits not logged")
                } else {
                    val done = entry.completedHabitIds.size.coerceAtMost(activeHabitsCount)
                    val pct = ((done * 100.0) / activeHabitsCount).roundToInt()
                    val lvl = when {
                        done == 0 -> 1
                        pct < 50 -> 2
                        pct < 85 -> 3
                        else -> 4
                    }
                    DayEval(true, lvl, colorForLevel(lvl), "$done/$activeHabitsCount habits ($pct%)", pct.toDouble())
                }
            }

            YearlyMatrixMetric.READING -> {
                if (entry.readingMinutes <= 0L) DayEval(false, 0, 0L, "No reading logged")
                else {
                    val m = entry.readingMinutes
                    val lvl = when {
                        m < 15L -> 1
                        m < 30L -> 2
                        m < 45L -> 3
                        else -> 4
                    }
                    DayEval(true, lvl, colorForLevel(lvl), "${m}m reading", m.toDouble())
                }
            }

            YearlyMatrixMetric.SCREEN_TIME -> {
                if (entry.screenTimeMinutes <= 0L) DayEval(false, 0, 0L, "Screen time not logged")
                else {
                    val limit = profile.screenTimeLimitMinutes.coerceAtLeast(60L).toDouble()
                    val ratio = entry.screenTimeMinutes / limit
                    val lvl = when {
                        ratio <= 0.65 -> 1
                        ratio <= 1.0 -> 2
                        ratio <= 1.35 -> 3
                        else -> 4
                    }
                    val h = entry.screenTimeMinutes / 60
                    val rem = entry.screenTimeMinutes % 60
                    val txt = if (h > 0) "${h}h ${rem}m screen" else "${rem}m screen"
                    DayEval(true, lvl, colorForLevel(lvl), txt, entry.screenTimeMinutes.toDouble())
                }
            }

            YearlyMatrixMetric.EXERCISE -> {
                if (entry.exerciseMinutes <= 0L) DayEval(false, 0, 0L, "No exercise logged")
                else {
                    val m = entry.exerciseMinutes
                    val lvl = when {
                        m < 20L -> 1
                        m < 40L -> 2
                        m < 60L -> 3
                        else -> 4
                    }
                    val typeSuffix = if (entry.exerciseType.isNotBlank()) " (${entry.exerciseType})" else ""
                    DayEval(true, lvl, colorForLevel(lvl), "${m}m$typeSuffix", m.toDouble())
                }
            }

            YearlyMatrixMetric.CYCLE -> {
                val flow = PeriodFlow.fromRaw(entry.periodFlow)
                if (flow == PeriodFlow.NONE && entry.cycleSymptoms.isEmpty()) {
                    DayEval(false, 0, 0L, "No cycle flow logged")
                } else {
                    val lvl = when (flow) {
                        PeriodFlow.SPOTTING -> 1
                        PeriodFlow.LIGHT -> 2
                        PeriodFlow.MEDIUM -> 3
                        PeriodFlow.HEAVY -> 4
                        PeriodFlow.NONE -> 1
                    }
                    val symText = if (entry.cycleSymptoms.isNotEmpty()) " • ${entry.cycleSymptoms.take(2).joinToString()}" else ""
                    DayEval(true, lvl, colorForLevel(lvl), "${flow.label} flow$symText", lvl.toDouble())
                }
            }
        }
    }

    private fun buildLegend(
        metric: YearlyMatrixMetric,
        profile: UserProfile,
        currency: String,
        dailyBudget: Double
    ): List<MatrixLegendItem> = when (metric) {
        YearlyMatrixMetric.MOOD -> listOf(
            MatrixLegendItem(1, "Rough", 0xFFD9534FL),
            MatrixLegendItem(2, "Low", 0xFFE68A4FL),
            MatrixLegendItem(3, "Steady", 0xFFE8B944L),
            MatrixLegendItem(4, "Good", 0xFF63A375L),
            MatrixLegendItem(5, "Radiant", 0xFF237A57L)
        )
        YearlyMatrixMetric.ENERGY -> listOf(
            MatrixLegendItem(1, "Drained", 0xFFC75B5BL),
            MatrixLegendItem(2, "Low", 0xFFE39252L),
            MatrixLegendItem(3, "Okay", 0xFFECC14CL),
            MatrixLegendItem(4, "High", 0xFF3E9C82L),
            MatrixLegendItem(5, "Vibrant", 0xFF0E7C7BL)
        )
        YearlyMatrixMetric.SLEEP -> listOf(
            MatrixLegendItem(1, "<5.5h", 0xFFD96B7FL),
            MatrixLegendItem(2, "5.5–6.5h", 0xFFB5A9F0L),
            MatrixLegendItem(3, "6.5–7.5h", 0xFF7B7FE0L),
            MatrixLegendItem(4, "7.5–8.5h", 0xFF4B4FA6L),
            MatrixLegendItem(5, "8.5h+", 0xFF282B75L)
        )
        YearlyMatrixMetric.STEPS -> listOf(
            MatrixLegendItem(1, "<35%", 0xFFB8E6E1L),
            MatrixLegendItem(2, "35–65%", 0xFF7AD2CAL),
            MatrixLegendItem(3, "65–90%", 0xFF38B2ACL),
            MatrixLegendItem(4, "Goal", 0xFF0E7C7BL),
            MatrixLegendItem(5, "115%+", 0xFF085252L)
        )
        YearlyMatrixMetric.WATER -> listOf(
            MatrixLegendItem(1, "Low", 0xFFBAE6FDL),
            MatrixLegendItem(2, "25–60%", 0xFF7DD3FCL),
            MatrixLegendItem(3, "60–85%", 0xFF38BDF8L),
            MatrixLegendItem(4, "Near Goal", 0xFF0284C7L),
            MatrixLegendItem(5, "${profile.waterGoalGlasses}+", 0xFF035388L)
        )
        YearlyMatrixMetric.SPENDING -> listOf(
            MatrixLegendItem(1, "${currency}0", 0xFF4CAF80L),
            MatrixLegendItem(2, "Low", 0xFFF7D08AL),
            MatrixLegendItem(3, "On Pace", 0xFFED9A52L),
            MatrixLegendItem(4, "High", 0xFFD9603BL),
            MatrixLegendItem(5, ">${currency}${(dailyBudget * 1.5).roundToInt()}", 0xFFA82C2CL)
        )
        YearlyMatrixMetric.GOALS -> listOf(
            MatrixLegendItem(1, "0%", 0xFFE5D8C5L),
            MatrixLegendItem(2, "1–49%", 0xFFF7CE76L),
            MatrixLegendItem(3, "50–99%", 0xFFE89E24L),
            MatrixLegendItem(4, "100%", 0xFFB86E00L)
        )
        YearlyMatrixMetric.HABITS -> listOf(
            MatrixLegendItem(1, "0%", 0xFFE2E6E2L),
            MatrixLegendItem(2, "1–49%", 0xFFA3DEC0L),
            MatrixLegendItem(3, "50–84%", 0xFF4EB384L),
            MatrixLegendItem(4, "85%+", 0xFF1E6E4CL)
        )
        YearlyMatrixMetric.READING -> listOf(
            MatrixLegendItem(1, "<15m", 0xFFBFD9FAL),
            MatrixLegendItem(2, "15–29m", 0xFF7EB0F2L),
            MatrixLegendItem(3, "30–44m", 0xFF3B7CD4L),
            MatrixLegendItem(4, "45m+", 0xFF1B4B8AL)
        )
        YearlyMatrixMetric.SCREEN_TIME -> listOf(
            MatrixLegendItem(1, "Light", 0xFF4CAF80L),
            MatrixLegendItem(2, "Under Limit", 0xFFE8B944L),
            MatrixLegendItem(3, "Over", 0xFFE0718CL),
            MatrixLegendItem(4, "Heavy", 0xFFAD284FL)
        )
        YearlyMatrixMetric.EXERCISE -> listOf(
            MatrixLegendItem(1, "<20m", 0xFFAEE5D9L),
            MatrixLegendItem(2, "20–39m", 0xFF59C4B1L),
            MatrixLegendItem(3, "40–59m", 0xFF189684L),
            MatrixLegendItem(4, "60m+", 0xFF0A5C52L)
        )
        YearlyMatrixMetric.CYCLE -> listOf(
            MatrixLegendItem(1, "Spot", 0xFFF5B8D8L),
            MatrixLegendItem(2, "Light", 0xFFE57FB5L),
            MatrixLegendItem(3, "Medium", 0xFFC44586L),
            MatrixLegendItem(4, "Heavy", 0xFF8C1D56L)
        )
    }

    private fun buildHighlightSummary(
        metric: YearlyMatrixMetric,
        loggedDays: Int,
        sum: Double,
        count: Int,
        currency: String
    ): String {
        if (loggedDays == 0 || count == 0) return "No days logged for ${metric.label.lowercase()} yet"
        val avg = sum / count
        return when (metric) {
            YearlyMatrixMetric.MOOD -> "$loggedDays days logged • Avg ${"%.1f".format(avg)}/5"
            YearlyMatrixMetric.ENERGY -> "$loggedDays days logged • Avg ${"%.1f".format(avg)}/5"
            YearlyMatrixMetric.SLEEP -> "$loggedDays nights • Avg ${"%.1f".format(avg)} hrs"
            YearlyMatrixMetric.STEPS -> "$loggedDays days • Avg ${"%,d".format(avg.roundToInt())} steps"
            YearlyMatrixMetric.WATER -> "$loggedDays days • Avg ${"%.1f".format(avg)} glasses"
            YearlyMatrixMetric.SPENDING -> "$loggedDays days • Total $currency${"%,.0f".format(sum)}"
            YearlyMatrixMetric.GOALS -> "$loggedDays days • Avg ${avg.roundToInt()}% completed"
            YearlyMatrixMetric.HABITS -> "$loggedDays days • Avg ${avg.roundToInt()}% checked"
            YearlyMatrixMetric.READING -> "$loggedDays days • Total ${sum.roundToInt()} min read"
            YearlyMatrixMetric.SCREEN_TIME -> "$loggedDays days • Avg ${avg.roundToInt()} min/day"
            YearlyMatrixMetric.EXERCISE -> "$loggedDays active days • Total ${sum.roundToInt()} min"
            YearlyMatrixMetric.CYCLE -> "$loggedDays period/cycle days logged"
        }
    }
}
