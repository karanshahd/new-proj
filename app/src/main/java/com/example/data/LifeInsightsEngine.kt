package com.example.data

import com.example.data.environment.AstronomyCalculator
import com.example.data.environment.CycleStatusInfo
import com.example.data.environment.EnvironmentContextService
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TipCategory(val label: String) {
    SLEEP("Sleep & Rest"),
    MOVEMENT("Movement & Vitals"),
    CYCLE("Cycle Care"),
    WEATHER_SKY("Weather & Sky"),
    SPENDING("Spending"),
    GOALS("Goals & Habits"),
    MIND("Mind & Focus")
}

enum class TipTone {
    CELEBRATE,
    DISCOVERY,
    GENTLE_NUDGE,
    ACTION
}

enum class TipActionType {
    OPEN_TODAY_JOURNAL,
    OPEN_GUIDED_CHECKIN,
    SYNC_HEALTH_CONNECT,
    REFRESH_WEATHER,
    ADD_SUGGESTED_GOAL,
    FOCUS_SPENDING_CHART,
    FOCUS_GOALS_CHART
}

data class ActionableTip(
    val id: String,
    val category: TipCategory,
    val tone: TipTone,
    val headline: String,
    val detail: String,
    val actionLabel: String,
    val actionType: TipActionType,
    val suggestedGoal: GoalItem? = null
)

data class PersonalizedPrompt(
    val badge: String,
    val question: String,
    val reason: String
)

object LifeInsightsEngine {

    fun analyze(
        rangeEntries: List<DailyEntry>,
        allEntries: List<DailyEntry>,
        profile: UserProfile,
        activeGoals: List<GoalItem>,
        categorySpends: List<CategorySpendSummary>,
        totalSpending: Double,
        periodBudget: Double,
        goalCompletionRate: Int,
        habitCompletionRate: Int,
        cycleStatus: CycleStatusInfo?,
        todayEntry: DailyEntry?,
        healthConnected: Boolean
    ): Pair<List<ActionableTip>, PersonalizedPrompt> {
        val tips = mutableListOf<ActionableTip>()
        val loggedRange = rangeEntries.filter { it.hasAnyContent() }
        val loggedAll = allEntries.filter { it.hasAnyContent() }
        val currency = profile.currencySymbol.ifBlank { "₹" }

        // 1. Sleep <-> Mood/Energy Correlation or Sleep Goal Check
        val sleepEnergyPairs = loggedAll.filter { it.sleepHours > 0.0 && it.energyScore > 0L }
        if (sleepEnergyPairs.size >= 4) {
            val goodSleep = sleepEnergyPairs.filter { it.sleepHours >= (profile.sleepGoalHours - 0.5).coerceAtLeast(6.5) }
            val shortSleep = sleepEnergyPairs.filter { it.sleepHours < (profile.sleepGoalHours - 0.5).coerceAtLeast(6.5) }
            if (goodSleep.isNotEmpty() && shortSleep.isNotEmpty()) {
                val highEnergy = goodSleep.map { it.energyScore }.average()
                val lowEnergy = shortSleep.map { it.energyScore }.average()
                val diff = highEnergy - lowEnergy
                if (diff >= 0.4) {
                    tips.add(
                        ActionableTip(
                            id = "sleep_energy_corr",
                            category = TipCategory.SLEEP,
                            tone = TipTone.DISCOVERY,
                            headline = "Better sleep lifts your energy by +${"%.1f".format(diff)}",
                            detail = "When you sleep ${"%.1f".format((profile.sleepGoalHours - 0.5).coerceAtLeast(6.5))}h+, your energy averages ${"%.1f".format(highEnergy)}/5 vs ${"%.1f".format(lowEnergy)}/5 on shorter nights.",
                            actionLabel = "Add Wind-Down Goal",
                            actionType = TipActionType.ADD_SUGGESTED_GOAL,
                            suggestedGoal = GoalItem(
                                id = UUID.randomUUID().toString(),
                                title = "Lights out & wind down 30m early",
                                description = "Protect your sleep window for higher next-day energy",
                                category = GoalCategory.HEALTH.name,
                                priority = GoalPriority.HIGH.name,
                                recurrence = GoalRecurrence.DAILY.name,
                                trackingType = GoalTrackingType.CHECKBOX.name,
                                targetValue = 1.0,
                                stepValue = 1.0
                            )
                        )
                    )
                }
            }
        }
        val rangeSleep = loggedRange.filter { it.sleepHours > 0.0 }
        if (tips.none { it.category == TipCategory.SLEEP } && rangeSleep.isNotEmpty()) {
            val avgSleep = rangeSleep.map { it.sleepHours }.average()
            if (avgSleep < profile.sleepGoalHours - 0.7) {
                tips.add(
                    ActionableTip(
                        id = "sleep_below_goal",
                        category = TipCategory.SLEEP,
                        tone = TipTone.GENTLE_NUDGE,
                        headline = "Sleep is averaging ${"%.1f".format(avgSleep)}h (goal ${"%.1f".format(profile.sleepGoalHours)}h)",
                        detail = "Even adding 30 extra minutes tonight can steadily restore focus, mood, and recovery.",
                        actionLabel = "Add Sleep Goal",
                        actionType = TipActionType.ADD_SUGGESTED_GOAL,
                        suggestedGoal = GoalItem(
                            id = UUID.randomUUID().toString(),
                            title = "No screens 30 min before sleep",
                            category = GoalCategory.HEALTH.name,
                            priority = GoalPriority.MEDIUM.name,
                            recurrence = GoalRecurrence.DAILY.name,
                            trackingType = GoalTrackingType.CHECKBOX.name
                        )
                    )
                )
            }
        }

        // 2. Steps / Movement & Fitness Tracker Sync Tip
        val stepMoodPairs = loggedAll.filter { it.stepsCount > 0L && it.moodScore > 0L }
        if (stepMoodPairs.size >= 4) {
            val activeDays = stepMoodPairs.filter { it.stepsCount >= (profile.stepsGoal * 0.75).toLong().coerceAtLeast(5000L) }
            val quietDays = stepMoodPairs.filter { it.stepsCount < (profile.stepsGoal * 0.75).toLong().coerceAtLeast(5000L) }
            if (activeDays.isNotEmpty() && quietDays.isNotEmpty()) {
                val activeMood = activeDays.map { it.moodScore }.average()
                val quietMood = quietDays.map { it.moodScore }.average()
                if (activeMood - quietMood >= 0.35) {
                    tips.add(
                        ActionableTip(
                            id = "steps_mood_boost",
                            category = TipCategory.MOVEMENT,
                            tone = TipTone.CELEBRATE,
                            headline = "Active days lift your mood to ${"%.1f".format(activeMood)}/5",
                            detail = "On days you hit higher steps, your mood averages +${"%.1f".format(activeMood - quietMood)} points higher than low-step days.",
                            actionLabel = "Add 20m Walk Goal",
                            actionType = TipActionType.ADD_SUGGESTED_GOAL,
                            suggestedGoal = GoalItem(
                                id = UUID.randomUUID().toString(),
                                title = "20-minute outdoor walk",
                                category = GoalCategory.HEALTH.name,
                                priority = GoalPriority.MEDIUM.name,
                                recurrence = GoalRecurrence.WEEKLY.name,
                                trackingType = GoalTrackingType.CHECKBOX.name,
                                targetValue = 5.0
                            )
                        )
                    )
                }
            }
        }
        val hrEntries = loggedRange.filter { it.restingHeartRate > 0L }
        if (hrEntries.size >= 3) {
            val latestHr = hrEntries.maxByOrNull { it.dateKey }?.restingHeartRate ?: 0L
            val avgHr = hrEntries.map { it.restingHeartRate }.average()
            if (latestHr >= avgHr + 6.0) {
                tips.add(
                    ActionableTip(
                        id = "elevated_rhr",
                        category = TipCategory.MOVEMENT,
                        tone = TipTone.GENTLE_NUDGE,
                        headline = "Resting heart rate is elevated ($latestHr bpm)",
                        detail = "Your recent resting HR is above your ${avgHr.roundToInt()} bpm average. Prioritize hydration, gentle recovery, and earlier rest today.",
                        actionLabel = "Log Today's Care",
                        actionType = TipActionType.OPEN_TODAY_JOURNAL
                    )
                )
            }
        }
        if (!healthConnected && loggedRange.none { it.stepsCount > 0L }) {
            tips.add(
                ActionableTip(
                    id = "connect_health_tip",
                    category = TipCategory.MOVEMENT,
                    tone = TipTone.ACTION,
                    headline = "Auto-fill steps, sleep, workouts & cycle",
                    detail = "Connect Android Health Connect to pull data from Samsung Health, Fitbit, Strava, or Google Fit in one tap.",
                    actionLabel = "Connect Trackers",
                    actionType = TipActionType.SYNC_HEALTH_CONNECT
                )
            )
        }

        // 3. Cycle Care Tip (female-only, when enabled & cycle status exists)
        if (profile.isCycleTrackingActive && cycleStatus != null) {
            val nextLabel = DateUtils.formatDayMonth(cycleStatus.nextPeriodStartKey)
            val ovulationLabel = DateUtils.formatDayMonth(cycleStatus.ovulationDateKey)
            val (headline, detail) = when (cycleStatus.phase) {
                "Menstrual" -> "Day ${cycleStatus.cycleDay} • Menstrual phase" to
                    "Energy naturally dips during menstruation. Gentle walks, warm hydration, iron-rich meals, and lighter goals support your body best. Next cycle predicted around $nextLabel."
                "Follicular" -> "Day ${cycleStatus.cycleDay} • Follicular phase" to
                    "Rising energy and clarity make this a great window for creative work or new goals. Estimated ovulation around $ovulationLabel."
                "Ovulation", "Fertile / Ovulatory", "Ovulatory" -> "Day ${cycleStatus.cycleDay} • ${cycleStatus.phase}" to
                    "Peak energy and stamina often land in your fertile window (${DateUtils.formatDayMonth(cycleStatus.fertileWindowStartKey)}–${DateUtils.formatDayMonth(cycleStatus.fertileWindowEndKey)}). Great for strength training and focus."
                else -> "Day ${cycleStatus.cycleDay} • Luteal phase" to
                    "Your body works harder in the luteal phase. Protect your sleep and hydration; next period predicted around $nextLabel."
            }
            tips.add(
                ActionableTip(
                    id = "cycle_phase_tip",
                    category = TipCategory.CYCLE,
                    tone = TipTone.DISCOVERY,
                    headline = headline,
                    detail = detail,
                    actionLabel = "Open Cycle Calendar",
                    actionType = TipActionType.OPEN_TODAY_JOURNAL
                )
            )
        }

        // 4. Weather, Daylight & Moon Phase Analysis
        val weatherMoodPairs = loggedAll.filter { it.hasWeather && it.moodScore > 0L }
        val sunnyDays = weatherMoodPairs.filter { EnvironmentContextService.isSunnyOrClear(it.weatherCode, it.weatherCondition) }
        val rainyDays = weatherMoodPairs.filter { EnvironmentContextService.isRainyOrStormy(it.weatherCode, it.weatherCondition) }
        if (sunnyDays.size >= 2 && rainyDays.size >= 2) {
            val sunnyAvg = sunnyDays.map { it.moodScore }.average()
            val rainyAvg = rainyDays.map { it.moodScore }.average()
            if (abs(sunnyAvg - rainyAvg) >= 0.4) {
                val brighter = sunnyAvg > rainyAvg
                tips.add(
                    ActionableTip(
                        id = "weather_mood_pattern",
                        category = TipCategory.WEATHER_SKY,
                        tone = TipTone.DISCOVERY,
                        headline = if (brighter) "Clear skies brighten your mood (+${"%.1f".format(sunnyAvg - rainyAvg)})" else "You thrive on cozy rainy days",
                        detail = if (brighter) {
                            "Your mood averages ${"%.1f".format(sunnyAvg)}/5 on clear days vs ${"%.1f".format(rainyAvg)}/5 on rainy days. Try stepping outside early on overcast mornings."
                        } else {
                            "Your mood averages ${"%.1f".format(rainyAvg)}/5 on rainy days vs ${"%.1f".format(sunnyAvg)}/5 on sunny days—lean into reading or indoor focus when skies darken."
                        },
                        actionLabel = "Open Today's Sky",
                        actionType = TipActionType.OPEN_TODAY_JOURNAL
                    )
                )
            }
        } else if (todayEntry != null && todayEntry.hasWeather) {
            val daylightStr = if (todayEntry.daylightMinutes > 0) {
                "${todayEntry.daylightMinutes / 60}h ${todayEntry.daylightMinutes % 60}m of daylight (sunset ${todayEntry.sunsetTime})"
            } else {
                "sunset around ${todayEntry.sunsetTime.ifBlank { "evening" }}"
            }
            val tipText = when {
                EnvironmentContextService.isRainyOrStormy(todayEntry.weatherCode, todayEntry.weatherCondition) ->
                    "It's ${todayEntry.weatherCondition.lowercase()} (${todayEntry.temperatureC.roundToInt()}°C). Great excuse for an indoor stretch, reading block, or warm drink."
                todayEntry.temperatureC >= 33.0 ->
                    "Warm ${todayEntry.temperatureC.roundToInt()}°C outside—add 2 extra glasses of water and schedule outdoor steps before sunrise/sunset."
                else ->
                    "Today has ${todayEntry.weatherCondition.lowercase()} skies (${todayEntry.temperatureC.roundToInt()}°C) and $daylightStr. Catch 10 minutes of natural light!"
            }
            tips.add(
                ActionableTip(
                    id = "today_weather_rhythm",
                    category = TipCategory.WEATHER_SKY,
                    tone = TipTone.ACTION,
                    headline = "${todayEntry.weatherCondition} • ${todayEntry.moonPhaseName.ifBlank { AstronomyCalculator.moonPhaseForDate(DateUtils.todayKey()).name }}",
                    detail = tipText,
                    actionLabel = "Log Today's Page",
                    actionType = TipActionType.OPEN_TODAY_JOURNAL
                )
            )
        } else {
            val todayMoon = AstronomyCalculator.moonPhaseForDate(DateUtils.todayKey())
            tips.add(
                ActionableTip(
                    id = "enable_weather_context",
                    category = TipCategory.WEATHER_SKY,
                    tone = TipTone.ACTION,
                    headline = "${todayMoon.name} (${todayMoon.illuminationPercent}%) tonight",
                    detail = "Set your city or enable location once to log weather, sunrise, sunset, and daylight automatically alongside your mood.",
                    actionLabel = "Fetch Local Weather",
                    actionType = TipActionType.REFRESH_WEATHER
                )
            )
        }

        // 5. Spending & Budget Tip (₹)
        if (totalSpending > 0.0 && periodBudget > 0.0) {
            val pctUsed = ((totalSpending / periodBudget) * 100.0).roundToInt()
            val topCat = categorySpends.firstOrNull()
            if (pctUsed >= 85) {
                tips.add(
                    ActionableTip(
                        id = "spending_pace_alert",
                        category = TipCategory.SPENDING,
                        tone = TipTone.GENTLE_NUDGE,
                        headline = "Spending is at $pctUsed% of your budget pace",
                        detail = if (topCat != null) {
                            "${topCat.category.label} makes up ${topCat.sharePercent}% ($currency${"%,.0f".format(topCat.totalAmount)}) of this period. Try planning one mindful low-spend day."
                        } else {
                            "You've spent $currency${"%,.0f".format(totalSpending)} vs $currency${"%,.0f".format(periodBudget)} budget. A quick review can keep the week balanced."
                        },
                        actionLabel = "Add Mindful Spend Goal",
                        actionType = TipActionType.ADD_SUGGESTED_GOAL,
                        suggestedGoal = GoalItem(
                            id = UUID.randomUUID().toString(),
                            title = "2 no-spend or home-cooked days",
                            category = GoalCategory.FINANCE.name,
                            priority = GoalPriority.MEDIUM.name,
                            recurrence = GoalRecurrence.WEEKLY.name,
                            trackingType = GoalTrackingType.CHECKBOX.name,
                            targetValue = 2.0
                        )
                    )
                )
            } else if (pctUsed <= 65 && loggedRange.size >= 3) {
                tips.add(
                    ActionableTip(
                        id = "spending_pace_great",
                        category = TipCategory.SPENDING,
                        tone = TipTone.CELEBRATE,
                        headline = "Strong budget discipline ($pctUsed% used)",
                        detail = "You're well below your $currency${"%,.0f".format(periodBudget)} pace. Keep logging quick expenses to stay effortlessly aware.",
                        actionLabel = "Inspect Spending",
                        actionType = TipActionType.FOCUS_SPENDING_CHART
                    )
                )
            }
        }

        // 6. Screen Time & Deep Focus Tip
        val screenEntries = loggedRange.filter { it.screenTimeMinutes > 0L }
        if (screenEntries.isNotEmpty()) {
            val avgScreen = screenEntries.map { it.screenTimeMinutes }.average().roundToInt()
            if (avgScreen > profile.screenTimeLimitMinutes + 20) {
                tips.add(
                    ActionableTip(
                        id = "screen_time_over",
                        category = TipCategory.MIND,
                        tone = TipTone.GENTLE_NUDGE,
                        headline = "Screen time is ${avgScreen - profile.screenTimeLimitMinutes}m over your daily limit",
                        detail = "Swapping 20 minutes of evening scrolling for reading or journaling boosts both sleep quality and calm.",
                        actionLabel = "Add Reading Goal",
                        actionType = TipActionType.ADD_SUGGESTED_GOAL,
                        suggestedGoal = GoalItem(
                            id = UUID.randomUUID().toString(),
                            title = "Read 20 minutes before bed",
                            category = GoalCategory.LEARNING.name,
                            priority = GoalPriority.MEDIUM.name,
                            recurrence = GoalRecurrence.DAILY.name,
                            trackingType = GoalTrackingType.DURATION.name,
                            targetValue = 20.0,
                            stepValue = 10.0,
                            unit = "min"
                        )
                    )
                )
            }
        }

        // 7. Recurring Goals Momentum Tip
        if (activeGoals.isNotEmpty()) {
            if (goalCompletionRate >= 75) {
                tips.add(
                    ActionableTip(
                        id = "goals_momentum",
                        category = TipCategory.GOALS,
                        tone = TipTone.CELEBRATE,
                        headline = "$goalCompletionRate% goal completion in this period",
                        detail = "Your consistency across recurring goals is paying off${if (habitCompletionRate >= 70) " alongside $habitCompletionRate% daily habits" else ""}.",
                        actionLabel = "View Goal Trend",
                        actionType = TipActionType.FOCUS_GOALS_CHART
                    )
                )
            } else if (goalCompletionRate in 1..45) {
                tips.add(
                    ActionableTip(
                        id = "goals_simplify",
                        category = TipCategory.GOALS,
                        tone = TipTone.GENTLE_NUDGE,
                        headline = "Pick just 1 win from your goals today",
                        detail = "Completion is at $goalCompletionRate% right now—focusing on one high-priority goal restarts momentum without overwhelm.",
                        actionLabel = "Check In Now",
                        actionType = TipActionType.OPEN_GUIDED_CHECKIN
                    )
                )
            }
        } else if (tips.size < 3) {
            tips.add(
                ActionableTip(
                    id = "first_goal_prompt",
                    category = TipCategory.GOALS,
                    tone = TipTone.ACTION,
                    headline = "Turn your rhythm into recurring goals",
                    detail = "Add daily, weekly, or specific-day goals that automatically appear inside your daily check-in.",
                    actionLabel = "Start Guided Check-In",
                    actionType = TipActionType.OPEN_GUIDED_CHECKIN
                )
            )
        }

        // Build context-aware Personalized Reflection / Actionable Prompt for right now
        val prompt = buildPersonalizedPrompt(
            todayEntry = todayEntry,
            cycleStatus = cycleStatus,
            loggedRange = loggedRange,
            totalSpending = totalSpending,
            periodBudget = periodBudget
        )

        return tips.take(5) to prompt
    }

    private fun buildPersonalizedPrompt(
        todayEntry: DailyEntry?,
        cycleStatus: CycleStatusInfo?,
        loggedRange: List<DailyEntry>,
        totalSpending: Double,
        periodBudget: Double
    ): PersonalizedPrompt {
        val todayKey = DateUtils.todayKey()
        val timeOfDay = AstronomyCalculator.timeOfDayLabel()
        val moon = AstronomyCalculator.moonPhaseForDate(todayKey)

        return when {
            moon.phaseIndex == 4 -> PersonalizedPrompt(
                badge = "FULL MOON • $timeOfDay PROMPT",
                question = "Under tonight's Full Moon (${moon.illuminationPercent}%), what habit or stressor are you ready to let go of?",
                reason = "Full moon check-ins are a calming milestone for reflection."
            )
            moon.phaseIndex == 0 -> PersonalizedPrompt(
                badge = "NEW MOON • $timeOfDay PROMPT",
                question = "With the New Moon starting a fresh cycle, what single intention do you want to nurture this month?",
                reason = "New moon reset prompt based on today's lunar phase."
            )
            cycleStatus?.phase == "Menstrual" -> PersonalizedPrompt(
                badge = "CYCLE DAY ${cycleStatus.cycleDay} • CARE PROMPT",
                question = "What is one small boundary or comfort that would make today feel 20% gentler on your body?",
                reason = "Tailored for your menstrual phase."
            )
            todayEntry != null && todayEntry.hasWeather &&
                EnvironmentContextService.isRainyOrStormy(todayEntry.weatherCode, todayEntry.weatherCondition) -> PersonalizedPrompt(
                badge = "${todayEntry.weatherCondition.uppercase()} • $timeOfDay PROMPT",
                question = "How can you turn today's ${todayEntry.weatherCondition.lowercase()} weather into a cozy moment of focus or rest?",
                reason = "Inspired by today's live weather (${todayEntry.temperatureC.roundToInt()}°C)."
            )
            periodBudget > 0.0 && totalSpending > periodBudget -> PersonalizedPrompt(
                badge = "MINDFUL MONEY • $timeOfDay PROMPT",
                question = "Which purchase this week truly added joy—and which one could you happily skip next week?",
                reason = "Prompted by your recent spending pace."
            )
            timeOfDay == "Morning" -> PersonalizedPrompt(
                badge = "MORNING INTENTION • ${moon.name.uppercase()}",
                question = "Before the day speeds up, what one small action would make tonight feel peaceful and complete?",
                reason = "Timed for your morning check-in (${AstronomyCalculator.currentTimeFormatted()})."
            )
            loggedRange.isNotEmpty() && loggedRange.mapNotNull { it.sleepHours.takeIf { s -> s > 0 } }.let { it.isNotEmpty() && it.average() < 6.8 } -> PersonalizedPrompt(
                badge = "ENERGY RECOVERY • $timeOfDay PROMPT",
                question = "What drained your energy most today, and how can you protect an extra 30 minutes of sleep tonight?",
                reason = "Based on your recent sleep average."
            )
            else -> PersonalizedPrompt(
                badge = "$timeOfDay REFLECTION • ${moon.name.uppercase()}",
                question = DateUtils.dailyPromptFor(todayKey),
                reason = "Personalized for ${AstronomyCalculator.currentTimeFormatted()} • ${moon.name} (${moon.illuminationPercent}%)."
            )
        }
    }
}
