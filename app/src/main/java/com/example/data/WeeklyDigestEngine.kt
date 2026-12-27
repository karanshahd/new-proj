package com.example.data

import kotlin.math.abs
import kotlin.math.roundToInt

enum class CorrelationTone {
    POSITIVE,
    CAUTION,
    NEUTRAL
}

data class CorrelationInsight(
    val id: String,
    val badge: String,
    val title: String,
    val detail: String,
    val deltaChip: String,
    val tone: CorrelationTone
)

data class WeeklyDigestSummary(
    val loggedDaysLast7: Int = 0,
    val loggedDaysPrev7: Int = 0,
    val avgMoodLast7: Double = 0.0,
    val moodDelta: Double? = null,
    val avgSleepLast7: Double = 0.0,
    val sleepDelta: Double? = null,
    val avgStepsLast7: Int = 0,
    val stepsDelta: Int? = null,
    val habitRateLast7: Int = 0,
    val habitDelta: Int? = null,
    val totalSpendLast7: Double = 0.0,
    val spendDelta: Double? = null,
    val photoMemoriesLast7: Int = 0,
    val bestDayDateKey: String? = null,
    val bestDaySummary: String = "",
    val correlations: List<CorrelationInsight> = emptyList(),
    val totalLoggedEntries: Int = 0
)

object WeeklyDigestEngine {

    fun compute(
        allEntries: List<DailyEntry>,
        activeHabits: List<HabitItem>,
        profile: UserProfile,
        todayKey: String = DateUtils.todayKey()
    ): WeeklyDigestSummary {
        val byDate = allEntries.associateBy { it.dateKey }
        val activeHabitIds = activeHabits.filter { it.active }.map { it.id }.toSet()

        val last7Keys = DateUtils.lastNDaysKeys(7, todayKey)
        val prev7End = DateUtils.shiftDateKey(todayKey, -7)
        val prev7Keys = DateUtils.lastNDaysKeys(7, prev7End)

        val last7Entries = last7Keys.mapNotNull { byDate[it] }.filter { it.hasAnyContent() }
        val prev7Entries = prev7Keys.mapNotNull { byDate[it] }.filter { it.hasAnyContent() }

        val moodLast7 = last7Entries.filter { it.moodScore > 0L }.map { it.moodScore.toDouble() }.avgOrZero()
        val moodPrev7 = prev7Entries.filter { it.moodScore > 0L }.map { it.moodScore.toDouble() }.avgOrNull()
        val moodDelta = if (moodLast7 > 0.0 && moodPrev7 != null) moodLast7 - moodPrev7 else null

        val sleepLast7 = last7Entries.filter { it.sleepHours > 0.0 }.map { it.sleepHours }.avgOrZero()
        val sleepPrev7 = prev7Entries.filter { it.sleepHours > 0.0 }.map { it.sleepHours }.avgOrNull()
        val sleepDelta = if (sleepLast7 > 0.0 && sleepPrev7 != null) sleepLast7 - sleepPrev7 else null

        val stepsLast7 = last7Entries.filter { it.stepsCount > 0L }.map { it.stepsCount.toDouble() }.avgOrZero().roundToInt()
        val stepsPrev7 = prev7Entries.filter { it.stepsCount > 0L }.map { it.stepsCount.toDouble() }.avgOrNull()?.roundToInt()
        val stepsDelta = if (stepsLast7 > 0 && stepsPrev7 != null) stepsLast7 - stepsPrev7 else null

        val habitLast7 = computeHabitPct(last7Entries, activeHabitIds)
        val habitPrev7 = if (prev7Entries.isNotEmpty() && activeHabitIds.isNotEmpty()) {
            computeHabitPct(prev7Entries, activeHabitIds)
        } else null
        val habitDelta = if (habitPrev7 != null && last7Entries.isNotEmpty()) habitLast7 - habitPrev7 else null

        val spendLast7 = last7Entries.sumOf { it.totalSpending }
        val spendPrev7 = prev7Entries.sumOf { it.totalSpending }
        val spendDelta = if (spendLast7 > 0.0 && spendPrev7 > 0.0) spendLast7 - spendPrev7 else null

        val bestDay = last7Entries
            .filter { it.moodScore > 0L || it.energyScore > 0L }
            .maxByOrNull { it.moodScore * 2 + it.energyScore + it.calmScore }
        val bestDaySummary = if (bestDay != null) {
            val dayLabel = DateUtils.dayOfWeekShort(bestDay.dateKey)
            val moodWord = TrackerCatalog.moodLabels.firstOrNull { it.first == bestDay.moodScore }?.second ?: "Logged"
            "$dayLabel • $moodWord"
        } else ""

        val loggedAll = allEntries.filter { it.hasAnyContent() }
        val correlations = computeCorrelations(loggedAll, profile)

        return WeeklyDigestSummary(
            loggedDaysLast7 = last7Entries.size,
            loggedDaysPrev7 = prev7Entries.size,
            avgMoodLast7 = moodLast7,
            moodDelta = moodDelta,
            avgSleepLast7 = sleepLast7,
            sleepDelta = sleepDelta,
            avgStepsLast7 = stepsLast7,
            stepsDelta = stepsDelta,
            habitRateLast7 = habitLast7,
            habitDelta = habitDelta,
            totalSpendLast7 = spendLast7,
            spendDelta = spendDelta,
            photoMemoriesLast7 = last7Entries.count { it.hasPhoto },
            bestDayDateKey = bestDay?.dateKey,
            bestDaySummary = bestDaySummary,
            correlations = correlations,
            totalLoggedEntries = loggedAll.size
        )
    }

    private fun computeCorrelations(
        entries: List<DailyEntry>,
        profile: UserProfile
    ): List<CorrelationInsight> {
        val insights = mutableListOf<Pair<Double, CorrelationInsight>>()

        // 1. Sleep duration -> Mood
        val sleepThreshold = (profile.sleepGoalHours - 0.5).coerceIn(6.5, 8.0)
        val sleepMoodPairs = entries.filter { it.sleepHours > 0.0 && it.moodScore > 0L }
        val wellRested = sleepMoodPairs.filter { it.sleepHours >= sleepThreshold }
        val shortSleep = sleepMoodPairs.filter { it.sleepHours < sleepThreshold }
        if (wellRested.size >= 2 && shortSleep.size >= 2) {
            val highAvg = wellRested.map { it.moodScore.toDouble() }.average()
            val lowAvg = shortSleep.map { it.moodScore.toDouble() }.average()
            val diff = highAvg - lowAvg
            if (abs(diff) >= 0.25) {
                insights += abs(diff) to CorrelationInsight(
                    id = "corr_sleep_mood",
                    badge = "SLEEP × MOOD",
                    title = if (diff > 0) "Longer sleep lifts your mood" else "Mood stayed steady on shorter sleep",
                    detail = "Nights with ${"%.1f".format(sleepThreshold)}h+ sleep average ${"%.1f".format(highAvg)}/5 mood vs ${"%.1f".format(lowAvg)}/5 on shorter nights.",
                    deltaChip = "${if (diff > 0) "+" else ""}${"%.1f".format(diff)} mood",
                    tone = if (diff > 0) CorrelationTone.POSITIVE else CorrelationTone.NEUTRAL
                )
            }
        }

        // 2. Movement (Steps or Exercise) -> Mood / Energy
        val stepCutoff = (profile.stepsGoal * 0.7).toLong().coerceAtLeast(4500L)
        val moveMoodPairs = entries.filter { (it.stepsCount > 0L || it.exerciseMinutes > 0L) && (it.moodScore > 0L || it.energyScore > 0L) }
        val activeDays = moveMoodPairs.filter { it.stepsCount >= stepCutoff || it.exerciseMinutes >= 20L }
        val quietDays = moveMoodPairs.filter { it.stepsCount < stepCutoff && it.exerciseMinutes < 20L }
        if (activeDays.size >= 2 && quietDays.size >= 2) {
            val activeScore = activeDays.map { (if (it.energyScore > 0L) it.energyScore else it.moodScore).toDouble() }.average()
            val quietScore = quietDays.map { (if (it.energyScore > 0L) it.energyScore else it.moodScore).toDouble() }.average()
            val diff = activeScore - quietScore
            if (abs(diff) >= 0.25) {
                insights += (abs(diff) + 0.1) to CorrelationInsight(
                    id = "corr_movement_energy",
                    badge = "MOVEMENT × ENERGY",
                    title = if (diff > 0) "Active days boost your energy" else "Rest days kept your energy steady",
                    detail = "Days with ${"%,d".format(stepCutoff)}+ steps or 20m+ workout average ${"%.1f".format(activeScore)}/5 vs ${"%.1f".format(quietScore)}/5 on lighter days.",
                    deltaChip = "${if (diff > 0) "+" else ""}${"%.1f".format(diff)} energy",
                    tone = if (diff > 0) CorrelationTone.POSITIVE else CorrelationTone.NEUTRAL
                )
            }
        }

        // 3. Screen Time -> Sleep
        val screenSleepPairs = entries.filter { it.screenTimeMinutes > 0L && it.sleepHours > 0.0 }
        val lowScreen = screenSleepPairs.filter { it.screenTimeMinutes <= profile.screenTimeLimitMinutes }
        val highScreen = screenSleepPairs.filter { it.screenTimeMinutes > profile.screenTimeLimitMinutes }
        if (lowScreen.size >= 2 && highScreen.size >= 2) {
            val lowAvgSleep = lowScreen.map { it.sleepHours }.average()
            val highAvgSleep = highScreen.map { it.sleepHours }.average()
            val diffHours = lowAvgSleep - highAvgSleep
            if (abs(diffHours) >= 0.35) {
                val mins = (abs(diffHours) * 60.0).roundToInt()
                insights += abs(diffHours) to CorrelationInsight(
                    id = "corr_screen_sleep",
                    badge = "SCREEN × SLEEP",
                    title = if (diffHours > 0) "Lighter screen days bring deeper rest" else "Sleep stayed consistent across screen days",
                    detail = "Under-limit screen days average ${"%.1f".format(lowAvgSleep)}h sleep vs ${"%.1f".format(highAvgSleep)}h when over limit.",
                    deltaChip = if (diffHours > 0) "+${mins}m sleep" else "-${mins}m sleep",
                    tone = if (diffHours > 0) CorrelationTone.POSITIVE else CorrelationTone.CAUTION
                )
            }
        }

        // 4. Weather / Rain -> Steps or Mood
        val weatherDays = entries.filter { it.hasWeather && (it.stepsCount > 0L || it.moodScore > 0L) }
        val rainyDays = weatherDays.filter {
            it.precipitationChancePercent >= 50 ||
                it.weatherCondition.contains("rain", ignoreCase = true) ||
                it.weatherCondition.contains("drizzle", ignoreCase = true) ||
                it.weatherCondition.contains("storm", ignoreCase = true)
        }
        val clearDays = weatherDays.filterNot { it in rainyDays }
        if (rainyDays.size >= 2 && clearDays.size >= 2) {
            val rainyMood = rainyDays.filter { it.moodScore > 0L }.map { it.moodScore.toDouble() }.avgOrNull()
            val clearMood = clearDays.filter { it.moodScore > 0L }.map { it.moodScore.toDouble() }.avgOrNull()
            if (rainyMood != null && clearMood != null && abs(clearMood - rainyMood) >= 0.25) {
                val diff = clearMood - rainyMood
                insights += abs(diff) to CorrelationInsight(
                    id = "corr_weather_mood",
                    badge = "WEATHER × MOOD",
                    title = if (diff > 0) "Clear skies brighten your mood" else "Rainy days feel cozy for you",
                    detail = "Clear days average ${"%.1f".format(clearMood)}/5 mood vs ${"%.1f".format(rainyMood)}/5 on rainy days.",
                    deltaChip = "${if (diff > 0) "+" else ""}${"%.1f".format(abs(diff))} gap",
                    tone = CorrelationTone.NEUTRAL
                )
            }
        }

        // 5. Calm -> Spending
        val calmSpendPairs = entries.filter { it.calmScore > 0L && it.totalSpending > 0.0 }
        val stressedDays = calmSpendPairs.filter { it.calmScore <= 2L }
        val calmDays = calmSpendPairs.filter { it.calmScore >= 4L }
        if (stressedDays.size >= 2 && calmDays.size >= 2) {
            val stressedAvg = stressedDays.map { it.totalSpending }.average()
            val calmAvg = calmDays.map { it.totalSpending }.average()
            val pctDiff = if (calmAvg > 0.0) ((stressedAvg - calmAvg) / calmAvg * 100.0).roundToInt() else 0
            if (abs(pctDiff) >= 20) {
                val sym = profile.currencySymbol.ifBlank { "₹" }
                insights += (abs(pctDiff) / 100.0) to CorrelationInsight(
                    id = "corr_calm_spend",
                    badge = "CALM × SPENDING",
                    title = if (pctDiff > 0) "Higher spend on tense days" else "More spending on relaxed days",
                    detail = "Low-calm days average $sym${"%,.0f".format(stressedAvg)} vs $sym${"%,.0f".format(calmAvg)} on calm days.",
                    deltaChip = "${if (pctDiff > 0) "+" else ""}$pctDiff%",
                    tone = if (pctDiff > 0) CorrelationTone.CAUTION else CorrelationTone.NEUTRAL
                )
            }
        }

        return insights
            .sortedByDescending { it.first }
            .map { it.second }
            .take(3)
    }

    private fun computeHabitPct(entries: List<DailyEntry>, activeHabitIds: Set<String>): Int {
        if (entries.isEmpty() || activeHabitIds.isEmpty()) return 0
        val done = entries.sumOf { e -> e.completedHabitIds.count { it in activeHabitIds } }
        val possible = entries.size * activeHabitIds.size
        return ((done.toDouble() / possible) * 100.0).roundToInt().coerceIn(0, 100)
    }

    private fun List<Double>.avgOrZero(): Double = if (isEmpty()) 0.0 else average()
    private fun List<Double>.avgOrNull(): Double? = if (isEmpty()) null else average()
}
