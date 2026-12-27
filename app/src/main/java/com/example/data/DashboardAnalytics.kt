package com.example.data

import com.example.data.environment.AstronomyCalculator
import com.example.data.environment.CycleStatusInfo

enum class DashboardPeriod(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year"),
    CUSTOM("Custom")
}

enum class DashboardMetric(val label: String) {
    SPENDING("Spending"),
    GOALS("Goals"),
    MOOD("Mood"),
    ENERGY("Energy"),
    SLEEP("Sleep"),
    STEPS("Steps"),
    READING("Reading"),
    SCREEN("Screen"),
    HABITS("Habits")
}

data class DashboardFilterState(
    val period: DashboardPeriod = DashboardPeriod.WEEK,
    val anchorDateKey: String = DateUtils.todayKey(),
    val selectedYear: Int = DateUtils.yearMonthOf(DateUtils.todayKey()).first,
    val selectedMonthZeroBased: Int = DateUtils.yearMonthOf(DateUtils.todayKey()).second,
    val customStartKey: String = DateUtils.shiftDateKey(DateUtils.todayKey(), -13),
    val customEndKey: String = DateUtils.todayKey(),
    val selectedMetric: DashboardMetric = DashboardMetric.SPENDING
)

data class DashboardBucket(
    val id: String,
    val shortLabel: String,
    val detailLabel: String,
    val value: Double,
    val hasData: Boolean,
    val singleDateKey: String? = null,
    val yearMonth: Pair<Int, Int>? = null
)

data class CategorySpendSummary(
    val category: SpendingCategory,
    val totalAmount: Double,
    val sharePercent: Int,
    val itemCount: Int
)

data class DatedExpense(
    val dateKey: String,
    val expense: ExpenseItem
)

data class DashboardAnalytics(
    val period: DashboardPeriod = DashboardPeriod.WEEK,
    val metric: DashboardMetric = DashboardMetric.SPENDING,
    val periodTitle: String = "",
    val periodSubtitle: String = "",
    val canGoForward: Boolean = false,
    val totalDaysInPeriod: Int = 7,
    val loggedDaysCount: Int = 0,
    val totalAllTimeLoggedDays: Int = 0,
    val currentStreakDays: Int = 0,
    val totalSpending: Double = 0.0,
    val avgDailySpending: Double = 0.0,
    val periodBudget: Double = 0.0,
    val budgetUsedPercent: Int = 0,
    val avgMood: Double = 0.0,
    val avgEnergy: Double = 0.0,
    val avgCalm: Double = 0.0,
    val avgSleep: Double = 0.0,
    val totalSteps: Long = 0L,
    val avgSteps: Int = 0,
    val avgRestingHr: Int = 0,
    val totalExerciseMinutes: Long = 0L,
    val totalReadingMinutes: Long = 0L,
    val avgScreenMinutes: Int = 0,
    val avgPhoneScreenMinutes: Int = 0,
    val avgComputerScreenMinutes: Int = 0,
    val totalFocusMinutes: Long = 0L,
    val avgWaterGlasses: Double = 0.0,
    val habitCompletionRate: Int = 0,
    val medicineAdherenceRate: Int = 0,
    val goalCompletionRate: Int = 0,
    val goalCheckInsCount: Int = 0,
    val activeGoalsCount: Int = 0,
    val currentCycleStatus: CycleStatusInfo? = null,
    val placesAnalytics: PlacesAnalyticsSummary = PlacesAnalyticsSummary(),
    val financeOverview: FinanceOverviewSummary = FinanceOverviewSummary(),
    val buckets: List<DashboardBucket> = emptyList(),
    val categorySpends: List<CategorySpendSummary> = emptyList(),
    val recentExpenses: List<DatedExpense> = emptyList(),
    val focusedDayEntry: DailyEntry? = null,
    val insightCallout: String = "Log your daily mood, sleep, goals, habits, and spending to see patterns here.",
    val actionableTips: List<ActionableTip> = emptyList(),
    val weeklyDigest: WeeklyDigestSummary = WeeklyDigestSummary(),
    val lifeScore: LifeScoreSummary = LifeScoreSummary(),
    val personalizedPrompt: PersonalizedPrompt = PersonalizedPrompt(
        badge = "TODAY'S PROMPT",
        question = DateUtils.dailyPromptFor(DateUtils.todayKey()),
        reason = "Tap to reflect in today's journal."
    )
)

object DashboardAnalyticsEngine {

    fun compute(
        filter: DashboardFilterState,
        entries: List<DailyEntry>,
        activeHabits: List<HabitItem>,
        activeMedicines: List<MedicineItem>,
        activeGoals: List<GoalItem>,
        profile: UserProfile,
        healthConnected: Boolean = false,
        lifeListItems: List<LifeListItem> = emptyList(),
        celebrations: List<CelebrationMilestone> = emptyList(),
        lifeScoreWeights: Map<ScoreMetricKey, Int> = ScoreMetricKey.defaultWeights,
        financeAccounts: List<FinanceAccount> = emptyList()
    ): DashboardAnalytics {
        val today = DateUtils.todayKey()
        val (todayYear, todayMonth) = DateUtils.yearMonthOf(today)
        val byDate = entries.associateBy { it.dateKey }
        val activeHabitIds = activeHabits.map { it.id }.toSet()
        val activeMedIds = activeMedicines.map { it.id }.toSet()

        // Streak calculation (all-time)
        var streak = 0
        var cursor = if (byDate[today]?.hasAnyContent() == true) today else DateUtils.shiftDateKey(today, -1)
        while (byDate[cursor]?.hasAnyContent() == true) {
            streak++
            cursor = DateUtils.shiftDateKey(cursor, -1)
        }

        val periodTitle: String
        val periodSubtitle: String
        val canGoForward: Boolean
        val rangeDateKeys: List<String>
        val buckets: List<DashboardBucket>

        when (filter.period) {
            DashboardPeriod.DAY -> {
                val dayKey = filter.anchorDateKey
                periodTitle = DateUtils.formatFullDate(dayKey)
                periodSubtitle = if (dayKey == today) "Today" else DateUtils.formatDayMonthYear(dayKey)
                canGoForward = !DateUtils.isFutureDate(DateUtils.shiftDateKey(dayKey, 1))
                rangeDateKeys = listOf(dayKey)
                val contextKeys = DateUtils.lastNDaysKeys(7, dayKey)
                buckets = contextKeys.map { dk ->
                    val entry = byDate[dk]
                    DashboardBucket(
                        id = dk,
                        shortLabel = DateUtils.dayOfWeekShort(dk).take(2),
                        detailLabel = DateUtils.formatShortDate(dk),
                        value = metricValueForDay(dk, entry, filter.selectedMetric, activeHabitIds, activeGoals),
                        hasData = hasMetricData(entry, filter.selectedMetric, activeHabitIds, activeGoals),
                        singleDateKey = dk
                    )
                }
            }

            DashboardPeriod.WEEK -> {
                val endKey = filter.anchorDateKey
                val startKey = DateUtils.shiftDateKey(endKey, -6)
                rangeDateKeys = DateUtils.dateKeysInRange(startKey, endKey)
                periodTitle = DateUtils.formatRangeLabel(startKey, endKey)
                periodSubtitle = "7-day view"
                canGoForward = endKey < today
                buckets = rangeDateKeys.map { dk ->
                    val entry = byDate[dk]
                    DashboardBucket(
                        id = dk,
                        shortLabel = DateUtils.dayOfWeekShort(dk).take(3),
                        detailLabel = DateUtils.formatShortDate(dk),
                        value = metricValueForDay(dk, entry, filter.selectedMetric, activeHabitIds, activeGoals),
                        hasData = hasMetricData(entry, filter.selectedMetric, activeHabitIds, activeGoals),
                        singleDateKey = dk
                    )
                }
            }

            DashboardPeriod.MONTH -> {
                val monthKeys = DateUtils.monthDateKeys(filter.selectedYear, filter.selectedMonthZeroBased)
                rangeDateKeys = monthKeys
                periodTitle = DateUtils.formatMonthYear(filter.selectedYear, filter.selectedMonthZeroBased)
                periodSubtitle = "${monthKeys.size} days in month"
                canGoForward = (filter.selectedYear < todayYear) ||
                    (filter.selectedYear == todayYear && filter.selectedMonthZeroBased < todayMonth)
                buckets = monthKeys.map { dk ->
                    val entry = byDate[dk]
                    val dayNum = DateUtils.dayNumberOf(dk)
                    DashboardBucket(
                        id = dk,
                        shortLabel = dayNum,
                        detailLabel = DateUtils.formatShortDate(dk),
                        value = metricValueForDay(dk, entry, filter.selectedMetric, activeHabitIds, activeGoals),
                        hasData = hasMetricData(entry, filter.selectedMetric, activeHabitIds, activeGoals),
                        singleDateKey = dk
                    )
                }
            }

            DashboardPeriod.YEAR -> {
                val year = filter.selectedYear
                val startKey = "%04d-01-01".format(year)
                val endKey = "%04d-12-31".format(year)
                rangeDateKeys = DateUtils.dateKeysInRange(startKey, endKey)
                periodTitle = "$year Overview"
                periodSubtitle = "12-month breakdown"
                canGoForward = year < todayYear
                buckets = (0..11).map { monthIdx ->
                    val prefix = DateUtils.monthPrefix(year, monthIdx)
                    val monthEntries = entries.filter { it.dateKey.startsWith(prefix) && it.hasAnyContent() }
                    val aggValue = aggregateMetricForEntries(monthEntries, filter.selectedMetric, activeHabitIds, activeGoals)
                    DashboardBucket(
                        id = prefix,
                        shortLabel = DateUtils.monthShortName(monthIdx).take(1),
                        detailLabel = DateUtils.formatMonthYear(year, monthIdx),
                        value = aggValue,
                        hasData = monthEntries.any { hasMetricData(it, filter.selectedMetric, activeHabitIds, activeGoals) },
                        yearMonth = year to monthIdx
                    )
                }
            }

            DashboardPeriod.CUSTOM -> {
                val (sKey, eKey) = if (filter.customStartKey <= filter.customEndKey) {
                    filter.customStartKey to filter.customEndKey
                } else {
                    filter.customEndKey to filter.customStartKey
                }
                rangeDateKeys = DateUtils.dateKeysInRange(sKey, eKey)
                val dayCount = rangeDateKeys.size
                periodTitle = DateUtils.formatRangeLabel(sKey, eKey)
                periodSubtitle = "$dayCount-day custom range"
                canGoForward = false
                buckets = if (dayCount <= 35) {
                    rangeDateKeys.map { dk ->
                        val entry = byDate[dk]
                        DashboardBucket(
                            id = dk,
                            shortLabel = DateUtils.dayNumberOf(dk),
                            detailLabel = DateUtils.formatShortDate(dk),
                            value = metricValueForDay(dk, entry, filter.selectedMetric, activeHabitIds, activeGoals),
                            hasData = hasMetricData(entry, filter.selectedMetric, activeHabitIds, activeGoals),
                            singleDateKey = dk
                        )
                    }
                } else {
                    val chunkSize = ((dayCount + 11) / 12).coerceAtLeast(7)
                    rangeDateKeys.chunked(chunkSize).map { chunk ->
                        val chunkEntries = chunk.mapNotNull { byDate[it] }.filter { it.hasAnyContent() }
                        val first = chunk.first()
                        val last = chunk.last()
                        DashboardBucket(
                            id = "${first}_$last",
                            shortLabel = DateUtils.formatDayMonth(first).take(6),
                            detailLabel = DateUtils.formatRangeLabel(first, last),
                            value = aggregateMetricForEntries(chunkEntries, filter.selectedMetric, activeHabitIds, activeGoals),
                            hasData = chunkEntries.any { hasMetricData(it, filter.selectedMetric, activeHabitIds, activeGoals) },
                            singleDateKey = if (chunk.size == 1) first else null
                        )
                    }
                }
            }
        }

        val rangeEntries = rangeDateKeys.mapNotNull { byDate[it] }
        val loggedRangeEntries = rangeEntries.filter { it.hasAnyContent() }

        // Spending & Budget
        val totalSpending = rangeEntries.sumOf { it.totalSpending }
        val spendDaysDenominator = when (filter.period) {
            DashboardPeriod.DAY -> 1
            else -> rangeDateKeys.count { it <= today }.coerceAtLeast(1)
        }
        val avgDailySpending = totalSpending / spendDaysDenominator.toDouble()
        val periodBudget = when (filter.period) {
            DashboardPeriod.DAY -> profile.monthlySpendingBudget / 30.0
            DashboardPeriod.WEEK -> profile.monthlySpendingBudget * (7.0 / 30.0)
            DashboardPeriod.MONTH -> profile.monthlySpendingBudget
            DashboardPeriod.YEAR -> profile.monthlySpendingBudget * 12.0
            DashboardPeriod.CUSTOM -> profile.monthlySpendingBudget * (rangeDateKeys.size.toDouble() / 30.0)
        }
        val budgetUsedPercent = if (periodBudget > 0.0) {
            ((totalSpending / periodBudget) * 100.0).toInt().coerceAtLeast(0)
        } else 0

        // Category breakdown & dated expense list
        val allDatedExpenses = mutableListOf<DatedExpense>()
        val categoryTotals = mutableMapOf<SpendingCategory, Double>()
        val categoryCounts = mutableMapOf<SpendingCategory, Int>()

        rangeEntries.sortedByDescending { it.dateKey }.forEach { entry ->
            if (entry.expenses.isNotEmpty()) {
                entry.expenses.forEach { exp ->
                    val cat = SpendingCategory.fromRaw(exp.category)
                    categoryTotals[cat] = (categoryTotals[cat] ?: 0.0) + exp.amount
                    categoryCounts[cat] = (categoryCounts[cat] ?: 0) + 1
                    allDatedExpenses.add(DatedExpense(entry.dateKey, exp))
                }
            } else if (entry.spendingAmount > 0.0) {
                val cat = SpendingCategory.OTHER
                categoryTotals[cat] = (categoryTotals[cat] ?: 0.0) + entry.spendingAmount
                categoryCounts[cat] = (categoryCounts[cat] ?: 0) + 1
                allDatedExpenses.add(
                    DatedExpense(
                        dateKey = entry.dateKey,
                        expense = ExpenseItem(
                            id = "legacy_${entry.dateKey}",
                            amount = entry.spendingAmount,
                            category = cat.name,
                            note = entry.spendingNote.ifBlank { "Daily spending" },
                            createdAtMillis = entry.updatedAtMillis
                        )
                    )
                )
            }
        }

        val categorySpends = categoryTotals.entries
            .sortedByDescending { it.value }
            .map { (cat, sum) ->
                val share = if (totalSpending > 0.0) ((sum / totalSpending) * 100.0).toInt().coerceIn(0, 100) else 0
                CategorySpendSummary(
                    category = cat,
                    totalAmount = sum,
                    sharePercent = share,
                    itemCount = categoryCounts[cat] ?: 0
                )
            }

        // Life metrics
        val moodEntries = loggedRangeEntries.filter { it.moodScore > 0L }
        val energyEntries = loggedRangeEntries.filter { it.energyScore > 0L }
        val calmEntries = loggedRangeEntries.filter { it.calmScore > 0L }
        val sleepEntries = loggedRangeEntries.filter { it.sleepHours > 0.0 }
        val stepEntries = loggedRangeEntries.filter { it.stepsCount > 0L }
        val hrEntries = loggedRangeEntries.filter { it.restingHeartRate > 0L }
        val totalScreenEntries = loggedRangeEntries.filter { it.totalScreenTimeMinutes > 0L }
        val phoneScreenEntries = loggedRangeEntries.filter { it.screenTimeMinutes > 0L }
        val pcScreenEntries = loggedRangeEntries.filter { it.computerScreenTimeMinutes > 0L }
        val waterEntries = loggedRangeEntries.filter { it.waterGlasses > 0L }

        val habitRate = if (activeHabitIds.isEmpty() || loggedRangeEntries.isEmpty()) 0 else {
            val done = loggedRangeEntries.sumOf { e -> e.completedHabitIds.count { it in activeHabitIds } }
            val possible = loggedRangeEntries.size * activeHabitIds.size
            ((done.toDouble() / possible) * 100.0).toInt().coerceIn(0, 100)
        }
        val medRate = if (activeMedIds.isEmpty() || loggedRangeEntries.isEmpty()) 0 else {
            val taken = loggedRangeEntries.sumOf { e -> e.takenMedicineIds.count { it in activeMedIds } }
            val possible = loggedRangeEntries.size * activeMedIds.size
            ((taken.toDouble() / possible) * 100.0).toInt().coerceIn(0, 100)
        }

        // Goal progress & completion across logged days in range
        val (goalRate, goalCheckIns) = computeGoalRangeStats(loggedRangeEntries, activeGoals)

        val cycleStatus = if (profile.isCycleTrackingActive) {
            AstronomyCalculator.estimateCycleStatus(
                dateKey = today,
                allEntries = entries,
                averageCycleLength = profile.averageCycleLengthDays,
                averagePeriodLength = profile.averagePeriodLengthDays
            )
        } else null

        val insight = buildInsightCallout(
            loggedRangeEntries = loggedRangeEntries,
            categorySpends = categorySpends,
            totalSpending = totalSpending,
            periodBudget = periodBudget,
            goalCompletionRate = goalRate,
            activeGoalsCount = activeGoals.size,
            currencySymbol = profile.currencySymbol
        )

        val (tips, dailyPrompt) = LifeInsightsEngine.analyze(
            rangeEntries = rangeEntries,
            allEntries = entries,
            profile = profile,
            activeGoals = activeGoals,
            categorySpends = categorySpends,
            totalSpending = totalSpending,
            periodBudget = periodBudget,
            goalCompletionRate = goalRate,
            habitCompletionRate = habitRate,
            cycleStatus = cycleStatus,
            todayEntry = byDate[today],
            healthConnected = healthConnected
        )

        val weeklyDigest = WeeklyDigestEngine.compute(
            allEntries = entries,
            activeHabits = activeHabits,
            profile = profile,
            todayKey = today
        )

        val lifeScore = LifeScoreEngine.compute(
            allEntries = entries,
            activeHabits = activeHabits,
            activeGoals = activeGoals,
            lifeListItems = lifeListItems,
            celebrations = celebrations,
            profile = profile,
            weights = lifeScoreWeights,
            currentStreakDays = streak,
            todayKey = today
        )

        val placesAnalytics = PlacesAnalyticsEngine.compute(rangeEntries)
        val financeOverview = FinanceAnalyticsEngine.compute(financeAccounts)

        return DashboardAnalytics(
            period = filter.period,
            metric = filter.selectedMetric,
            periodTitle = periodTitle,
            periodSubtitle = periodSubtitle,
            canGoForward = canGoForward,
            totalDaysInPeriod = rangeDateKeys.size,
            loggedDaysCount = loggedRangeEntries.size,
            totalAllTimeLoggedDays = entries.count { it.hasAnyContent() },
            currentStreakDays = streak,
            totalSpending = totalSpending,
            avgDailySpending = avgDailySpending,
            periodBudget = periodBudget,
            budgetUsedPercent = budgetUsedPercent,
            avgMood = if (moodEntries.isEmpty()) 0.0 else moodEntries.map { it.moodScore }.average(),
            avgEnergy = if (energyEntries.isEmpty()) 0.0 else energyEntries.map { it.energyScore }.average(),
            avgCalm = if (calmEntries.isEmpty()) 0.0 else calmEntries.map { it.calmScore }.average(),
            avgSleep = if (sleepEntries.isEmpty()) 0.0 else sleepEntries.map { it.sleepHours }.average(),
            totalSteps = rangeEntries.sumOf { it.stepsCount },
            avgSteps = if (stepEntries.isEmpty()) 0 else stepEntries.map { it.stepsCount }.average().toInt(),
            avgRestingHr = if (hrEntries.isEmpty()) 0 else hrEntries.map { it.restingHeartRate }.average().toInt(),
            totalExerciseMinutes = rangeEntries.sumOf { it.exerciseMinutes },
            totalReadingMinutes = rangeEntries.sumOf { it.readingMinutes },
            avgScreenMinutes = if (totalScreenEntries.isEmpty()) 0 else totalScreenEntries.map { it.totalScreenTimeMinutes }.average().toInt(),
            avgPhoneScreenMinutes = if (phoneScreenEntries.isEmpty()) 0 else phoneScreenEntries.map { it.screenTimeMinutes }.average().toInt(),
            avgComputerScreenMinutes = if (pcScreenEntries.isEmpty()) 0 else pcScreenEntries.map { it.computerScreenTimeMinutes }.average().toInt(),
            totalFocusMinutes = rangeEntries.sumOf { it.focusMinutes },
            avgWaterGlasses = if (waterEntries.isEmpty()) 0.0 else waterEntries.map { it.waterGlasses }.average(),
            habitCompletionRate = habitRate,
            medicineAdherenceRate = medRate,
            goalCompletionRate = goalRate,
            goalCheckInsCount = goalCheckIns,
            activeGoalsCount = activeGoals.size,
            currentCycleStatus = cycleStatus,
            placesAnalytics = placesAnalytics,
            financeOverview = financeOverview,
            buckets = buckets,
            categorySpends = categorySpends,
            recentExpenses = allDatedExpenses,
            focusedDayEntry = if (filter.period == DashboardPeriod.DAY) byDate[filter.anchorDateKey] else null,
            insightCallout = insight,
            actionableTips = tips,
            weeklyDigest = weeklyDigest,
            lifeScore = lifeScore,
            personalizedPrompt = dailyPrompt
        )
    }

    private fun computeGoalRangeStats(
        loggedEntries: List<DailyEntry>,
        activeGoals: List<GoalItem>
    ): Pair<Int, Int> {
        if (activeGoals.isEmpty() || loggedEntries.isEmpty()) return 0 to 0
        var totalCheckIns = 0
        var totalRatios = 0.0
        var totalOpportunities = 0

        loggedEntries.forEach { entry ->
            val dueGoals = activeGoals.filter { GoalScheduleEngine.isGoalActiveOnDate(it, entry.dateKey) }
            dueGoals.forEach { goal ->
                val logged = entry.goalProgress[goal.id] ?: 0.0
                if (logged > 0.0) totalCheckIns++
                val rec = GoalRecurrence.fromRaw(goal.recurrence)
                if (rec == GoalRecurrence.DAILY || rec == GoalRecurrence.DAYS_OF_WEEK || rec == GoalRecurrence.DAYS_OF_MONTH) {
                    val target = goal.targetValue.coerceAtLeast(1.0)
                    totalRatios += (logged / target).coerceIn(0.0, 1.0)
                    totalOpportunities++
                } else if (logged > 0.0) {
                    // Flexible weekly/monthly goals count positively on days logged
                    totalRatios += 1.0
                    totalOpportunities++
                }
            }
        }
        val pct = if (totalOpportunities == 0) {
            if (totalCheckIns > 0) 100 else 0
        } else {
            ((totalRatios / totalOpportunities) * 100.0).toInt().coerceIn(0, 100)
        }
        return pct to totalCheckIns
    }

    private fun metricValueForDay(
        dateKey: String,
        entry: DailyEntry?,
        metric: DashboardMetric,
        activeHabitIds: Set<String>,
        activeGoals: List<GoalItem>
    ): Double {
        if (entry == null) return 0.0
        return when (metric) {
            DashboardMetric.SPENDING -> entry.totalSpending
            DashboardMetric.GOALS -> {
                val due = activeGoals.filter { GoalScheduleEngine.isGoalActiveOnDate(it, dateKey) }
                if (due.isEmpty()) return 0.0
                val ratioSum = due.sumOf { g ->
                    val v = entry.goalProgress[g.id] ?: 0.0
                    val rec = GoalRecurrence.fromRaw(g.recurrence)
                    if (rec == GoalRecurrence.WEEKLY || rec == GoalRecurrence.MONTHLY || rec == GoalRecurrence.SPECIFIC_MONTHS) {
                        if (v > 0.0) 1.0 else 0.0
                    } else {
                        (v / g.targetValue.coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
                    }
                }
                (ratioSum / due.size) * 100.0
            }
            DashboardMetric.MOOD -> entry.moodScore.toDouble()
            DashboardMetric.ENERGY -> entry.energyScore.toDouble()
            DashboardMetric.SLEEP -> entry.sleepHours
            DashboardMetric.STEPS -> entry.stepsCount.toDouble()
            DashboardMetric.READING -> entry.readingMinutes.toDouble()
            DashboardMetric.SCREEN -> entry.totalScreenTimeMinutes.toDouble()
            DashboardMetric.HABITS -> {
                if (activeHabitIds.isEmpty()) entry.completedHabitIds.size.toDouble()
                else (entry.completedHabitIds.count { it in activeHabitIds }.toDouble() / activeHabitIds.size) * 100.0
            }
        }
    }

    private fun hasMetricData(
        entry: DailyEntry?,
        metric: DashboardMetric,
        activeHabitIds: Set<String>,
        activeGoals: List<GoalItem>
    ): Boolean {
        if (entry == null) return false
        return when (metric) {
            DashboardMetric.SPENDING -> entry.totalSpending > 0.0
            DashboardMetric.GOALS -> activeGoals.isNotEmpty() && entry.goalProgress.values.any { it > 0.0 }
            DashboardMetric.MOOD -> entry.moodScore > 0L
            DashboardMetric.ENERGY -> entry.energyScore > 0L
            DashboardMetric.SLEEP -> entry.sleepHours > 0.0
            DashboardMetric.STEPS -> entry.stepsCount > 0L
            DashboardMetric.READING -> entry.readingMinutes > 0L
            DashboardMetric.SCREEN -> entry.totalScreenTimeMinutes > 0L
            DashboardMetric.HABITS -> entry.completedHabitIds.any { activeHabitIds.isEmpty() || it in activeHabitIds }
        }
    }

    private fun aggregateMetricForEntries(
        entries: List<DailyEntry>,
        metric: DashboardMetric,
        activeHabitIds: Set<String>,
        activeGoals: List<GoalItem>
    ): Double {
        if (entries.isEmpty()) return 0.0
        return when (metric) {
            DashboardMetric.SPENDING -> entries.sumOf { it.totalSpending }
            DashboardMetric.GOALS -> computeGoalRangeStats(entries, activeGoals).first.toDouble()
            DashboardMetric.MOOD -> entries.filter { it.moodScore > 0L }.map { it.moodScore }.takeIf { it.isNotEmpty() }?.average() ?: 0.0
            DashboardMetric.ENERGY -> entries.filter { it.energyScore > 0L }.map { it.energyScore }.takeIf { it.isNotEmpty() }?.average() ?: 0.0
            DashboardMetric.SLEEP -> entries.filter { it.sleepHours > 0.0 }.map { it.sleepHours }.takeIf { it.isNotEmpty() }?.average() ?: 0.0
            DashboardMetric.STEPS -> entries.sumOf { it.stepsCount }.toDouble()
            DashboardMetric.READING -> entries.sumOf { it.readingMinutes }.toDouble()
            DashboardMetric.SCREEN -> entries.filter { it.totalScreenTimeMinutes > 0L }.map { it.totalScreenTimeMinutes }.takeIf { it.isNotEmpty() }?.average() ?: 0.0
            DashboardMetric.HABITS -> {
                if (activeHabitIds.isEmpty()) 0.0
                else {
                    val done = entries.sumOf { e -> e.completedHabitIds.count { it in activeHabitIds } }
                    (done.toDouble() / (entries.size * activeHabitIds.size)) * 100.0
                }
            }
        }
    }

    private fun buildInsightCallout(
        loggedRangeEntries: List<DailyEntry>,
        categorySpends: List<CategorySpendSummary>,
        totalSpending: Double,
        periodBudget: Double,
        goalCompletionRate: Int,
        activeGoalsCount: Int,
        currencySymbol: String
    ): String {
        val pairedSleepEnergy = loggedRangeEntries.filter { it.sleepHours > 0.0 && it.energyScore > 0L }
        if (pairedSleepEnergy.size >= 3) {
            val wellRested = pairedSleepEnergy.filter { it.sleepHours >= 7.0 }
            val shortSleep = pairedSleepEnergy.filter { it.sleepHours < 7.0 }
            if (wellRested.isNotEmpty() && shortSleep.isNotEmpty()) {
                val highAvg = wellRested.map { it.energyScore }.average()
                val lowAvg = shortSleep.map { it.energyScore }.average()
                return "On 7h+ sleep days in this view, energy averages ${"%.1f".format(highAvg)}/5 vs ${"%.1f".format(lowAvg)}/5 on shorter nights."
            }
        }
        val topCategory = categorySpends.firstOrNull()
        if (topCategory != null && totalSpending > 0.0) {
            val budgetNote = if (periodBudget > 0.0) {
                val pct = ((totalSpending / periodBudget) * 100).toInt()
                if (pct > 100) "You are at $pct% of your budget pace." else "You are within budget ($pct% used)."
            } else ""
            return "Top spending category: ${topCategory.category.label} (${topCategory.sharePercent}% of $currencySymbol${"%,.0f".format(totalSpending)}). $budgetNote".trim()
        }
        if (activeGoalsCount > 0 && goalCompletionRate > 0) {
            return "You're hitting $goalCompletionRate% of your scheduled goals across this timeframe. Keep the momentum going!"
        }
        if (loggedRangeEntries.isNotEmpty()) {
            return "You've logged ${loggedRangeEntries.size} journal page${if (loggedRangeEntries.size == 1) "" else "s"} in this timeframe. Keep logging to uncover personal patterns."
        }
        return "No entries logged in this timeframe yet. Switch dates or log today's page in Journal."
    }
}
