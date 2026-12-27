package com.example.data

import kotlin.math.roundToInt

enum class MetricPriority(val label: String, val shortLabel: String, val weight: Int) {
    OFF("Off", "Off", 0),
    LOW("Low (1×)", "1×", 1),
    MEDIUM("Medium (2×)", "2×", 2),
    HIGH("High (3×)", "3×", 3),
    TOP("Top (4×)", "4×", 4);

    companion object {
        fun fromWeight(weight: Int): MetricPriority = when (weight.coerceIn(0, 4)) {
            0 -> OFF
            1 -> LOW
            2 -> MEDIUM
            3 -> HIGH
            else -> TOP
        }
    }
}

enum class ScoreMetricKey(val label: String, val shortLabel: String, val defaultWeight: Int) {
    MOOD("Mood & Calm", "Mood", 3),
    SLEEP("Sleep Goal", "Sleep", 3),
    MOVEMENT("Steps & Workout", "Move", 3),
    HYDRATION("Hydration", "Water", 2),
    HABITS("Daily Habits", "Habits", 3),
    GOALS("Recurring Goals", "Goals", 2),
    MIND("Reading & Focus", "Mind", 2),
    DISCIPLINE("Screen & Budget", "Balance", 1);

    companion object {
        val defaultWeights: Map<ScoreMetricKey, Int> = entries.associateWith { it.defaultWeight }

        fun parseWeightsCsv(csv: String): Map<ScoreMetricKey, Int> {
            val map = defaultWeights.toMutableMap()
            if (csv.isBlank()) return map
            csv.split(",").forEach { token ->
                val parts = token.split(":")
                if (parts.size == 2) {
                    val key = entries.firstOrNull { it.name.equals(parts[0].trim(), ignoreCase = true) }
                    val weight = parts[1].trim().toIntOrNull()
                    if (key != null && weight != null) {
                        map[key] = weight.coerceIn(0, 4)
                    }
                }
            }
            return map
        }

        fun encodeWeightsCsv(weights: Map<ScoreMetricKey, Int>): String =
            entries.joinToString(",") { key -> "${key.name}:${(weights[key] ?: key.defaultWeight).coerceIn(0, 4)}" }
    }
}

enum class ScoreTimeframe(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class MetricScoreContribution(
    val key: ScoreMetricKey,
    val scorePercent: Int,
    val weight: Int,
    val hasData: Boolean
)

data class LifeScoreSummary(
    val dailyScore: Int = 0,
    val weeklyScore: Int = 0,
    val monthlyScore: Int = 0,
    val level: Int = 1,
    val rankTitle: String = "Seedling",
    val totalXp: Int = 0,
    val xpIntoLevel: Int = 0,
    val xpForNextLevel: Int = 250,
    val dailyContributions: List<MetricScoreContribution> = emptyList(),
    val weeklyContributions: List<MetricScoreContribution> = emptyList(),
    val monthlyContributions: List<MetricScoreContribution> = emptyList(),
    val activeWeights: Map<ScoreMetricKey, Int> = ScoreMetricKey.defaultWeights
) {
    fun scoreFor(timeframe: ScoreTimeframe): Int = when (timeframe) {
        ScoreTimeframe.DAILY -> dailyScore
        ScoreTimeframe.WEEKLY -> weeklyScore
        ScoreTimeframe.MONTHLY -> monthlyScore
    }

    fun contributionsFor(timeframe: ScoreTimeframe): List<MetricScoreContribution> = when (timeframe) {
        ScoreTimeframe.DAILY -> dailyContributions
        ScoreTimeframe.WEEKLY -> weeklyContributions
        ScoreTimeframe.MONTHLY -> monthlyContributions
    }
}

object LifeScoreEngine {

    fun compute(
        allEntries: List<DailyEntry>,
        activeHabits: List<HabitItem>,
        activeGoals: List<GoalItem>,
        lifeListItems: List<LifeListItem>,
        celebrations: List<CelebrationMilestone>,
        profile: UserProfile,
        weights: Map<ScoreMetricKey, Int>,
        currentStreakDays: Int,
        todayKey: String = DateUtils.todayKey()
    ): LifeScoreSummary {
        val byDate = allEntries.associateBy { it.dateKey }
        val activeHabitIds = activeHabits.filter { it.active }.map { it.id }.toSet()
        val activeGoalList = activeGoals.filter { it.active }

        val todayKeys = listOf(todayKey)
        val weekKeys = DateUtils.lastNDaysKeys(7, todayKey)
        val monthKeys = DateUtils.lastNDaysKeys(30, todayKey)

        val (dailyScore, dailyBreakdown) = computeWindowScore(todayKeys, byDate, activeHabitIds, activeGoalList, profile, weights)
        val (weeklyScore, weeklyBreakdown) = computeWindowScore(weekKeys, byDate, activeHabitIds, activeGoalList, profile, weights)
        val (monthlyScore, monthlyBreakdown) = computeWindowScore(monthKeys, byDate, activeHabitIds, activeGoalList, profile, weights)

        // XP calculation: logged entries + completed bucket list items + achieved milestones + streak bonus
        val loggedDaysCount = allEntries.count { it.hasAnyContent() }
        val completedListItems = lifeListItems.count { LifeListStatus.fromRaw(it.status) == LifeListStatus.COMPLETED }
        val achievedMilestones = celebrations.count { it.isAchieved }
        val totalXp = (loggedDaysCount * 35) +
            (completedListItems * 60) +
            (achievedMilestones * 100) +
            (currentStreakDays * 15) +
            (dailyScore / 2)

        val xpPerLevel = 250
        val level = (totalXp / xpPerLevel) + 1
        val xpIntoLevel = totalXp % xpPerLevel
        val rankTitle = when {
            level >= 15 -> "Radiant Legend"
            level >= 10 -> "Evergreen Sage"
            level >= 7 -> "Sunlit Canopy"
            level >= 4 -> "Thriving Grove"
            level >= 2 -> "Growing Sprout"
            else -> "Dayleaf Seedling"
        }

        return LifeScoreSummary(
            dailyScore = dailyScore,
            weeklyScore = weeklyScore,
            monthlyScore = monthlyScore,
            level = level,
            rankTitle = rankTitle,
            totalXp = totalXp,
            xpIntoLevel = xpIntoLevel,
            xpForNextLevel = xpPerLevel,
            dailyContributions = dailyBreakdown,
            weeklyContributions = weeklyBreakdown,
            monthlyContributions = monthlyBreakdown,
            activeWeights = weights
        )
    }

    private fun computeWindowScore(
        dateKeys: List<String>,
        byDate: Map<String, DailyEntry>,
        activeHabitIds: Set<String>,
        activeGoals: List<GoalItem>,
        profile: UserProfile,
        weights: Map<ScoreMetricKey, Int>
    ): Pair<Int, List<MetricScoreContribution>> {
        val windowEntries = dateKeys.mapNotNull { byDate[it] }.filter { it.hasAnyContent() }
        val dailyBudget = if (profile.monthlySpendingBudget > 0.0) profile.monthlySpendingBudget / 30.0 else 0.0

        val contributions = ScoreMetricKey.entries.map { key ->
            val w = (weights[key] ?: key.defaultWeight).coerceIn(0, 4)
            val scoresForMetric = windowEntries.mapNotNull { entry ->
                dayRatioForMetric(entry, key, activeHabitIds, activeGoals, profile, dailyBudget)
            }
            val avgPct = if (scoresForMetric.isEmpty()) 0 else (scoresForMetric.average() * 100.0).roundToInt().coerceIn(0, 100)
            MetricScoreContribution(
                key = key,
                scorePercent = avgPct,
                weight = w,
                hasData = scoresForMetric.isNotEmpty()
            )
        }

        val activeWeighted = contributions.filter { it.weight > 0 }
        if (activeWeighted.isEmpty() || windowEntries.isEmpty()) {
            return 0 to contributions
        }

        val totalWeight = activeWeighted.sumOf { it.weight }.coerceAtLeast(1)
        val weightedSum = activeWeighted.sumOf { it.scorePercent * it.weight }
        // In multi-day windows, blend consistency lightly so logging 1/30 days doesn't look like 100% monthly score
        val rawScore = weightedSum.toDouble() / totalWeight.toDouble()
        val finalScore = if (dateKeys.size > 1) {
            val consistencyFactor = (windowEntries.size.toDouble() / dateKeys.size.toDouble()).coerceIn(0.35, 1.0)
            val blended = rawScore * (0.72 + 0.28 * consistencyFactor)
            blended.roundToInt().coerceIn(0, 100)
        } else {
            rawScore.roundToInt().coerceIn(0, 100)
        }

        return finalScore to contributions
    }

    private fun dayRatioForMetric(
        entry: DailyEntry,
        key: ScoreMetricKey,
        activeHabitIds: Set<String>,
        activeGoals: List<GoalItem>,
        profile: UserProfile,
        dailyBudget: Double
    ): Double? {
        return when (key) {
            ScoreMetricKey.MOOD -> {
                val vals = listOf(entry.moodScore, entry.energyScore, entry.calmScore).filter { it > 0L }
                if (vals.isEmpty()) null else (vals.average() / 5.0).coerceIn(0.0, 1.0)
            }

            ScoreMetricKey.SLEEP -> {
                if (entry.sleepHours <= 0.0) null
                else (entry.sleepHours / profile.sleepGoalHours.coerceAtLeast(5.0)).coerceIn(0.0, 1.0)
            }

            ScoreMetricKey.MOVEMENT -> {
                if (entry.stepsCount <= 0L && entry.exerciseMinutes <= 0L) null
                else {
                    val stepRatio = (entry.stepsCount.toDouble() / profile.stepsGoal.coerceAtLeast(1000L).toDouble()).coerceIn(0.0, 1.0)
                    val exRatio = (entry.exerciseMinutes.toDouble() / 30.0).coerceIn(0.0, 1.0)
                    maxOf(stepRatio, (stepRatio * 0.65 + exRatio * 0.35).coerceIn(0.0, 1.0))
                }
            }

            ScoreMetricKey.HYDRATION -> {
                if (entry.waterGlasses <= 0L) null
                else (entry.waterGlasses.toDouble() / profile.waterGoalGlasses.coerceAtLeast(1L).toDouble()).coerceIn(0.0, 1.0)
            }

            ScoreMetricKey.HABITS -> {
                if (activeHabitIds.isEmpty()) {
                    if (entry.completedHabitIds.isEmpty()) null else 1.0
                } else {
                    val done = entry.completedHabitIds.count { it in activeHabitIds }
                    (done.toDouble() / activeHabitIds.size.toDouble()).coerceIn(0.0, 1.0)
                }
            }

            ScoreMetricKey.GOALS -> {
                val due = activeGoals.filter { GoalScheduleEngine.isGoalActiveOnDate(it, entry.dateKey) }
                if (due.isEmpty()) null
                else {
                    val sum = due.sumOf { g ->
                        val v = entry.goalProgress[g.id] ?: 0.0
                        (v / g.targetValue.coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
                    }
                    (sum / due.size.toDouble()).coerceIn(0.0, 1.0)
                }
            }

            ScoreMetricKey.MIND -> {
                if (entry.readingMinutes <= 0L && entry.focusMinutes <= 0L) null
                else {
                    val readRatio = (entry.readingMinutes.toDouble() / profile.readingGoalMinutes.coerceAtLeast(10L).toDouble()).coerceIn(0.0, 1.0)
                    val focusRatio = (entry.focusMinutes.toDouble() / 60.0).coerceIn(0.0, 1.0)
                    maxOf(readRatio, focusRatio)
                }
            }

            ScoreMetricKey.DISCIPLINE -> {
                val hasScreen = entry.screenTimeMinutes > 0L
                val hasSpend = entry.totalSpending > 0.0 && dailyBudget > 0.0
                if (!hasScreen && !hasSpend) null
                else {
                    val parts = mutableListOf<Double>()
                    if (hasScreen) {
                        val limit = profile.screenTimeLimitMinutes.coerceAtLeast(30L).toDouble()
                        parts += if (entry.screenTimeMinutes <= limit) 1.0
                        else (1.0 - ((entry.screenTimeMinutes - limit) / limit)).coerceIn(0.2, 1.0)
                    }
                    if (hasSpend) {
                        parts += if (entry.totalSpending <= dailyBudget) 1.0
                        else (dailyBudget / entry.totalSpending).coerceIn(0.2, 1.0)
                    }
                    parts.average()
                }
            }
        }
    }
}
