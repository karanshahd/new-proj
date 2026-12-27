package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.HabitItem
import com.example.data.MedicineItem
import com.example.data.UserProfile
import com.example.data.calendar.CalendarEventItem
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import com.example.data.challenges.PersonalChallengesState
import com.example.data.comparison.MonthlyComparisonEngine
import com.example.data.finance.SafeToSpendCalculator
import com.example.data.finance.SubscriptionsState
import com.example.data.languages.DailyLanguagesState
import com.example.data.local.BackupPreferences
import com.example.data.nutrition.NutritionJournalState
import com.example.data.scrapbook.ScrapbookWorkspaceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import kotlin.math.roundToInt

enum class HomeSectionId(val label: String) {
    DAY_OVERVIEW("Day Overview"),
    QUICK_ACTIONS("Quick Actions"),
    DAILY_AGENDA("Daily Agenda"),
    DAILY_INSIGHTS("Daily Insights"),
    ACTIVE_CHALLENGES("Active Challenges"),
    MEMORY_OF_THE_DAY("Memory of the Day"),
    MONTHLY_PREVIEW("Monthly Progress Preview");

    companion object {
        fun fromRaw(raw: String): HomeSectionId? =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class HomeQuickActionId(val label: String, val icon: ImageVector) {
    WRITE_JOURNAL("Journal", Icons.Default.EditNote),
    SCRAPBOOK("Scrapbook", Icons.Default.Brush),
    LOG_MOOD("Mood", Icons.Default.EmojiEmotions),
    ADD_EXPENSE("Expense", Icons.Default.Payments),
    LOG_MEAL("Meal", Icons.Default.LocalDining),
    ADD_WATER("+250 ml", Icons.Default.WaterDrop),
    COMPLETE_HABIT("Habits", Icons.Default.CheckCircle),
    LANGUAGE_LESSON("Languages", Icons.Default.Translate),
    CHALLENGES("Challenges", Icons.Default.EmojiEvents),
    SCAN_RECEIPT("Receipts", Icons.Default.ReceiptLong),
    FRIENDS("Friends", Icons.Default.Group);

    companion object {
        val defaults = listOf(
            WRITE_JOURNAL, SCRAPBOOK, LOG_MOOD, LOG_MEAL, ADD_WATER, SCAN_RECEIPT, FRIENDS, LANGUAGE_LESSON, CHALLENGES
        )
        fun fromRaw(raw: String): HomeQuickActionId? =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    todayKey: String,
    profile: UserProfile,
    todayEntry: DailyEntry,
    entries: List<DailyEntry>,
    habits: List<HabitItem>,
    dueMedicines: List<MedicineItem>,
    calendarEvents: List<CalendarEventItem>,
    backupPrefs: BackupPreferences,
    scrapbook: ScrapbookWorkspaceState,
    nutrition: NutritionJournalState,
    challenges: PersonalChallengesState,
    languages: DailyLanguagesState,
    subscriptions: SubscriptionsState = SubscriptionsState(),
    onOpenSearch: () -> Unit,
    onSaveHomeLayout: (orderCsv: String, hiddenCsv: String, compactCsv: String, quickActionsCsv: String) -> Unit,
    onTriggerQuickAction: (HomeQuickActionId) -> Unit,
    onToggleHabit: (String) -> Unit,
    onToggleChallengeToday: (String) -> Unit,
    onOpenDateJournal: (String) -> Unit,
    onOpenMonthlyComparison: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenSubscriptions: () -> Unit = {}
) {
    var showCustomizeSheet by remember { mutableStateOf(false) }

    val sectionOrder = remember(backupPrefs.homeSectionOrderCsv) {
        val parsed = backupPrefs.homeSectionOrderCsv.split(",").mapNotNull { HomeSectionId.fromRaw(it) }.distinct()
        parsed + HomeSectionId.entries.filterNot { it in parsed }
    }
    val hiddenSections = remember(backupPrefs.homeHiddenSectionsCsv) {
        backupPrefs.homeHiddenSectionsCsv.split(",").mapNotNull { HomeSectionId.fromRaw(it) }.toSet()
    }
    val compactSections = remember(backupPrefs.homeCompactSectionsCsv) {
        backupPrefs.homeCompactSectionsCsv.split(",").mapNotNull { HomeSectionId.fromRaw(it) }.toSet()
    }
    val quickActions = remember(backupPrefs.homeQuickActionsCsv) {
        val parsed = backupPrefs.homeQuickActionsCsv.split(",").mapNotNull { HomeQuickActionId.fromRaw(it) }.distinct()
        if (parsed.isEmpty()) HomeQuickActionId.defaults else parsed
    }

    val activeHabits = remember(habits) { habits.filter { it.active } }
    val completedHabitsCount = remember(activeHabits, todayEntry.completedHabitIds) {
        activeHabits.count { it.id in todayEntry.completedHabitIds }
    }
    val nutritionToday = remember(nutrition.logs, todayKey) { nutrition.summaryForDate(todayKey) }
    val dailyProgress = remember(todayEntry, activeHabits, completedHabitsCount, nutritionToday, profile) {
        computeOverallDayProgress(todayEntry, activeHabits.size, completedHabitsCount, nutritionToday.mealCount, profile)
    }

    val memoryOfDay = remember(entries, scrapbook.pages, todayKey) {
        pickRealMemoryOfTheDay(entries, scrapbook, todayKey)
    }
    val dailyInsights = remember(entries, todayEntry, activeHabits, nutritionToday, challenges, languages) {
        computeGroundedDailyInsights(entries, todayEntry, activeHabits.size, completedHabitsCount, nutritionToday.mealCount, challenges, languages)
    }
    val monthlyPreview = remember(entries, nutrition, challenges, languages, profile.currencySymbol) {
        MonthlyComparisonEngine.buildReport(
            primaryMonth = YearMonth.now(),
            secondaryMonth = YearMonth.now().minusMonths(1),
            entries = entries,
            nutritionState = nutrition,
            challengesState = challenges,
            languagesState = languages,
            currencySymbol = profile.currencySymbol
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Editorial Hero Header
        item {
            EditorialHeroCard(
                todayKey = todayKey,
                displayName = profile.displayName,
                todayEntry = todayEntry,
                dailyProgress = dailyProgress,
                onOpenSearch = onOpenSearch,
                onCustomize = { showCustomizeSheet = true }
            )
        }

        // Daily Safe-to-Spend Budget Pill
        item {
            val monthPrefix = remember(todayKey) { todayKey.take(7) }
            val monthSpent = remember(entries, monthPrefix) {
                entries.filter { it.dateKey.startsWith(monthPrefix) }.sumOf { it.totalSpending }
            }
            val safeSnapshot = remember(todayKey, profile.monthlySpendingBudget, monthSpent, subscriptions) {
                SafeToSpendCalculator.calculate(
                    todayKey = todayKey,
                    profileMonthlyBudget = profile.monthlySpendingBudget,
                    monthToDateSpent = monthSpent,
                    subscriptionsState = subscriptions
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (safeSnapshot.isOverBudget) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                onClick = onOpenSubscriptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_safe_to_spend_strip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Savings,
                            contentDescription = null,
                            tint = if (safeSnapshot.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                "Daily Safe-to-Spend",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (safeSnapshot.hasBudgetConfigured) {
                                    "${safeSnapshot.daysRemainingInMonth}d left • ${safeSnapshot.upcomingBillsCount} upcoming bills"
                                } else {
                                    "Tap to scan receipts, track bills & set budget"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = if (safeSnapshot.hasBudgetConfigured) {
                            if (safeSnapshot.isOverBudget) {
                                "Over"
                            } else {
                                "${profile.currencySymbol}${String.format(java.util.Locale.US, "%.0f", safeSnapshot.dailySafeToSpend.coerceAtLeast(0.0))}/d"
                            }
                        } else {
                            "Set →"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (safeSnapshot.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        sectionOrder.filterNot { it in hiddenSections }.forEach { sectionId ->
            val isCompact = sectionId in compactSections
            when (sectionId) {
                HomeSectionId.DAY_OVERVIEW -> item(key = "sec_overview") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        DayOverviewSection(
                            profile = profile,
                            todayEntry = todayEntry,
                            activeHabitsCount = activeHabits.size,
                            completedHabitsCount = completedHabitsCount,
                            mealsLogged = nutritionToday.mealCount,
                            caloriesToday = nutritionToday.caloriesKcal,
                            showCalories = nutrition.targets.showCaloriesOnDashboard || nutrition.targets.objective.emphasizeCalories,
                            overallProgress = dailyProgress,
                            compact = isCompact,
                            onOpenJournal = { onOpenDateJournal(todayKey) }
                        )
                    }
                }

                HomeSectionId.QUICK_ACTIONS -> item(key = "sec_quick") {
                    QuickActionsSection(
                        actions = quickActions,
                        compact = isCompact,
                        onTrigger = onTriggerQuickAction
                    )
                }

                HomeSectionId.DAILY_AGENDA -> item(key = "sec_agenda") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        DailyAgendaSection(
                            todayEntry = todayEntry,
                            activeHabits = activeHabits,
                            dueMedicines = dueMedicines,
                            calendarEvents = calendarEvents,
                            compact = isCompact,
                            onToggleHabit = onToggleHabit,
                            onOpenJournal = { onOpenDateJournal(todayKey) }
                        )
                    }
                }

                HomeSectionId.DAILY_INSIGHTS -> item(key = "sec_insights") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        GroundedInsightsCard(
                            insights = dailyInsights,
                            compact = isCompact
                        )
                    }
                }

                HomeSectionId.ACTIVE_CHALLENGES -> item(key = "sec_challenges") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        ActiveChallengesHomeCard(
                            todayKey = todayKey,
                            challengesState = challenges,
                            compact = isCompact,
                            onToggleToday = onToggleChallengeToday,
                            onOpenAll = onOpenChallenges
                        )
                    }
                }

                HomeSectionId.MEMORY_OF_THE_DAY -> item(key = "sec_memory") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        MemoryOfTheDayCard(
                            memory = memoryOfDay,
                            compact = isCompact,
                            onOpenDate = onOpenDateJournal
                        )
                    }
                }

                HomeSectionId.MONTHLY_PREVIEW -> item(key = "sec_monthly") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        MonthlyProgressPreviewCard(
                            primaryLabel = monthlyPreview.primaryLabel,
                            secondaryLabel = monthlyPreview.secondaryLabel,
                            highlightRows = monthlyPreview.metrics.filter {
                                it.id in setOf("sleep_avg", "mood_avg", "habits_total", "steps_avg")
                            },
                            compact = isCompact,
                            onOpenFullComparison = onOpenMonthlyComparison
                        )
                    }
                }
            }
        }
    }

    if (showCustomizeSheet) {
        CustomizeHomeLayoutSheet(
            currentOrder = sectionOrder,
            currentHidden = hiddenSections,
            currentCompact = compactSections,
            currentQuickActions = quickActions,
            onDismiss = { showCustomizeSheet = false },
            onSave = { order, hidden, compact, actions ->
                onSaveHomeLayout(
                    order.joinToString(",") { it.name },
                    hidden.joinToString(",") { it.name },
                    compact.joinToString(",") { it.name },
                    actions.joinToString(",") { it.name }
                )
                showCustomizeSheet = false
            }
        )
    }
}

@Composable
private fun EditorialHeroCard(
    todayKey: String,
    displayName: String,
    todayEntry: DailyEntry,
    dailyProgress: Float,
    onOpenSearch: () -> Unit,
    onCustomize: () -> Unit
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Quiet evening"
    }
    val namePart = displayName.trim().takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""
    val quote = remember(todayKey) { dailyThoughtFor(todayKey) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(258.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.img_editorial_home_banner_1798050419566),
            contentDescription = "Dayleaf botanical editorial banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.28f),
                            Color.Black.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        DateUtils.formatFullDate(todayKey).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                    if (todayEntry.hasWeather) {
                        Text(
                            "${todayEntry.temperatureC.roundToInt()}°C • ${todayEntry.weatherCondition}" +
                                if (todayEntry.locationName.isNotBlank()) " • ${todayEntry.locationName}" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Global offline search", tint = Color.White)
                    }
                    IconButton(
                        onClick = onCustomize,
                        modifier = Modifier.testTag("home_customize_button")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "Customize Home dashboard", tint = Color.White)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "$greeting$namePart",
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    "\"$quote\"",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Text(
                            "Day progress ${(dailyProgress * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (todayEntry.moodEmoji.isNotBlank() || todayEntry.moodLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Text(
                                "${todayEntry.moodEmoji} ${todayEntry.moodLabel}".trim(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayOverviewSection(
    profile: UserProfile,
    todayEntry: DailyEntry,
    activeHabitsCount: Int,
    completedHabitsCount: Int,
    mealsLogged: Int,
    caloriesToday: Double?,
    showCalories: Boolean,
    overallProgress: Float,
    compact: Boolean,
    onOpenJournal: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val track = MaterialTheme.colorScheme.surfaceVariant

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        onClick = onOpenJournal,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    if (todayEntry.hasAnyContent() || mealsLogged > 0) "Open Journal →" else "Start Check-In →",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HomeProgressRing(
                    label = "Day",
                    valueText = "${(overallProgress * 100).roundToInt()}%",
                    progress = overallProgress,
                    color = primary,
                    track = track
                )
                HomeProgressRing(
                    label = "Habits",
                    valueText = if (activeHabitsCount > 0) "$completedHabitsCount/$activeHabitsCount" else "—",
                    progress = if (activeHabitsCount > 0) completedHabitsCount.toFloat() / activeHabitsCount else 0f,
                    color = secondary,
                    track = track
                )
                HomeProgressRing(
                    label = "Water",
                    valueText = "${"%.1f".format(todayEntry.waterGlasses * 0.25)}L",
                    progress = (todayEntry.waterGlasses.toFloat() / profile.waterGoalGlasses.coerceAtLeast(1L)).coerceIn(0f, 1f),
                    color = tertiary,
                    track = track
                )
            }

            if (!compact) {
                val stats = listOf(
                    "Mood" to (if (todayEntry.moodLabel.isNotBlank()) "${todayEntry.moodEmoji} ${todayEntry.moodLabel}".trim() else if (todayEntry.moodScore > 0) "${todayEntry.moodScore}/5" else "Not set"),
                    "Sleep" to (if (todayEntry.sleepHours > 0.0) "${"%.1f".format(todayEntry.sleepHours)}h" else "—"),
                    "Energy" to (if (todayEntry.energyScore > 0) "${todayEntry.energyScore}/5" else "—"),
                    "Steps" to (if (todayEntry.stepsCount > 0) todayEntry.stepsCount.toString() else "—"),
                    "Activity" to (if (todayEntry.exerciseMinutes > 0) "${todayEntry.exerciseMinutes}m" else "—"),
                    "Nutrition" to (if (showCalories && caloriesToday != null) "${caloriesToday.roundToInt()} kcal" else if (mealsLogged > 0) "$mealsLogged meals" else "—")
                )
                stats.chunked(3).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { (k, v) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(k, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        v,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeProgressRing(
    label: String,
    valueText: String,
    progress: Float,
    color: Color,
    track: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.5.dp.toPx()
                drawArc(track, -90f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Text(valueText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickActionsSection(
    actions: List<HomeQuickActionId>,
    compact: Boolean,
    onTrigger: (HomeQuickActionId) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Quick Actions",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(actions, key = { it.name }) { action ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = { onTrigger(action) },
                    modifier = Modifier.testTag("home_quick_${action.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(
                            horizontal = if (compact) 12.dp else 14.dp,
                            vertical = if (compact) 10.dp else 12.dp
                        )
                    ) {
                        Icon(
                            action.icon,
                            contentDescription = action.label,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(action.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyAgendaSection(
    todayEntry: DailyEntry,
    activeHabits: List<HabitItem>,
    dueMedicines: List<MedicineItem>,
    calendarEvents: List<CalendarEventItem>,
    compact: Boolean,
    onToggleHabit: (String) -> Unit,
    onOpenJournal: () -> Unit
) {
    val remainingHabits = activeHabits.filterNot { it.id in todayEntry.completedHabitIds }
    val pendingTodos = todayEntry.dailyTodos.filterNot { it.completed }
    val untakenMeds = dueMedicines.filterNot { it.id in todayEntry.takenMedicineIds }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daily Agenda", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onOpenJournal) { Text("Manage") }
            }

            if (calendarEvents.isEmpty() && pendingTodos.isEmpty() && untakenMeds.isEmpty() && remainingHabits.isEmpty()) {
                Text(
                    "Your agenda is clear for now — enjoy the breathing room.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                calendarEvents.take(if (compact) 1 else 3).forEach { ev ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            "${ev.timeLabel} • ${ev.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                pendingTodos.take(if (compact) 2 else 4).forEach { todo ->
                    Text(
                        "• ${todo.title}" + if (todo.timeLabel.isNotBlank()) " (${todo.timeLabel})" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (untakenMeds.isNotEmpty()) {
                    Text(
                        "Due medicines: ${untakenMeds.joinToString(", ") { it.name }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                remainingHabits.take(if (compact) 2 else 4).forEach { habit ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleHabit(habit.id) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = "Complete ${habit.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(habit.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun GroundedInsightsCard(
    insights: List<String>,
    compact: Boolean
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Daily Insights", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            insights.take(if (compact) 1 else 3).forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ActiveChallengesHomeCard(
    todayKey: String,
    challengesState: PersonalChallengesState,
    compact: Boolean,
    onToggleToday: (String) -> Unit,
    onOpenAll: () -> Unit
) {
    val active = challengesState.activeChallenges()
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Active Challenges", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onOpenAll) { Text(if (active.isEmpty()) "Explore" else "See All") }
            }
            if (active.isEmpty()) {
                Text(
                    "Start a 7, 14, or 21-day gentle personal challenge to build momentum.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                active.take(if (compact) 1 else 2).forEach { ch ->
                    val done = todayKey in ch.completedDateKeys
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ch.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${ch.completedDaysCount}/${ch.durationDays} days • ${ch.currentStreak(todayKey)}d streak",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onToggleToday(ch.id) }) {
                                Text(if (done) "Done ✓" else "Check In")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { ch.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

private data class RealMemoryHighlight(
    val dateKey: String,
    val title: String,
    val snippet: String,
    val photoPath: String?
)

@Composable
private fun MemoryOfTheDayCard(
    memory: RealMemoryHighlight?,
    compact: Boolean,
    onOpenDate: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        onClick = { memory?.let { onOpenDate(it.dateKey) } },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Memory of the Day", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (memory == null) {
                Text(
                    "As you journal and add photos or scrapbook pages, meaningful past moments will resurface here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                var bmp by remember(memory.photoPath) { mutableStateOf<ImageBitmap?>(null) }
                LaunchedEffect(memory.photoPath) {
                    val path = memory.photoPath
                    bmp = if (path.isNullOrBlank()) null else withContext(Dispatchers.IO) {
                        runCatching {
                            val file = File(path)
                            if (!file.exists()) return@runCatching null
                            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                        }.getOrNull()
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (bmp != null && !compact) {
                        Image(
                            bitmap = bmp!!,
                            contentDescription = memory.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(memory.dateKey, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(memory.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            memory.snippet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (compact) 1 else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyProgressPreviewCard(
    primaryLabel: String,
    secondaryLabel: String,
    highlightRows: List<com.example.data.comparison.ComparisonMetricRow>,
    compact: Boolean,
    onOpenFullComparison: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        onClick = onOpenFullComparison,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Monthly Progress Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "$primaryLabel vs $secondaryLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open full monthly comparison")
            }

            highlightRows.take(if (compact) 2 else 4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(row.label, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "${row.formatValue(row.primaryValue)} (${row.formatDelta()})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizeHomeLayoutSheet(
    currentOrder: List<HomeSectionId>,
    currentHidden: Set<HomeSectionId>,
    currentCompact: Set<HomeSectionId>,
    currentQuickActions: List<HomeQuickActionId>,
    onDismiss: () -> Unit,
    onSave: (List<HomeSectionId>, Set<HomeSectionId>, Set<HomeSectionId>, List<HomeQuickActionId>) -> Unit
) {
    var order by remember { mutableStateOf(currentOrder) }
    var hidden by remember { mutableStateOf(currentHidden) }
    var compact by remember { mutableStateOf(currentCompact) }
    var quickActions by remember { mutableStateOf(currentQuickActions) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Customize Home Screen", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "Reorder sections, hide what you don't need, and choose compact or expanded cards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(order.size) { idx ->
                val sec = order[idx]
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sec.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                if (sec in compact) "Compact view" else "Expanded view",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable {
                                    compact = if (sec in compact) compact - sec else compact + sec
                                }
                            )
                        }
                        IconButton(
                            enabled = idx > 0,
                            onClick = {
                                val next = order.toMutableList()
                                val item = next.removeAt(idx)
                                next.add(idx - 1, item)
                                order = next
                            }
                        ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move up") }
                        IconButton(
                            enabled = idx < order.lastIndex,
                            onClick = {
                                val next = order.toMutableList()
                                val item = next.removeAt(idx)
                                next.add(idx + 1, item)
                                order = next
                            }
                        ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move down") }
                        Switch(
                            checked = sec !in hidden,
                            onCheckedChange = { visible ->
                                hidden = if (visible) hidden - sec else hidden + sec
                            }
                        )
                    }
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Text("Quick Action Shortcuts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HomeQuickActionId.entries) { qa ->
                        val selected = qa in quickActions
                        FilterChip(
                            selected = selected,
                            onClick = {
                                quickActions = if (selected && quickActions.size > 2) quickActions - qa
                                else if (!selected) quickActions + qa else quickActions
                            },
                            label = { Text(qa.label) }
                        )
                    }
                }
            }
            item {
                Button(
                    onClick = { onSave(order, hidden, compact, quickActions) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 20.dp)
                        .testTag("save_home_layout_button")
                ) {
                    Text("Save Layout")
                }
            }
        }
    }
}

private fun computeOverallDayProgress(
    entry: DailyEntry,
    activeHabitsCount: Int,
    completedHabitsCount: Int,
    mealsLogged: Int,
    profile: UserProfile
): Float {
    var earned = 0f
    val maxPoints = 6f
    if (entry.moodScore > 0L || entry.moodLabel.isNotBlank()) earned += 1f
    if (entry.sleepHours > 0.0) earned += (entry.sleepHours / profile.sleepGoalHours.coerceAtLeast(4.0)).toFloat().coerceIn(0f, 1f)
    if (entry.waterGlasses > 0L) earned += (entry.waterGlasses.toFloat() / profile.waterGoalGlasses.coerceAtLeast(1L)).coerceIn(0f, 1f)
    if (activeHabitsCount > 0) earned += (completedHabitsCount.toFloat() / activeHabitsCount).coerceIn(0f, 1f)
    else if (entry.exerciseMinutes > 0L || entry.stepsCount > 0L) earned += 1f
    if (mealsLogged > 0) earned += (mealsLogged / 3f).coerceIn(0.4f, 1f)
    if (entry.journalText.isNotBlank() || entry.gratitudeText.isNotBlank() || entry.hasDiaryOrInk) earned += 1f
    return (earned / maxPoints).coerceIn(0f, 1f)
}

private fun pickRealMemoryOfTheDay(
    entries: List<DailyEntry>,
    scrapbook: ScrapbookWorkspaceState,
    todayKey: String
): RealMemoryHighlight? {
    val pastEntries = entries.filter { it.dateKey < todayKey }
    val todaySuffix = todayKey.takeLast(5) // MM-dd
    val onThisDay = pastEntries.firstOrNull {
        it.dateKey.endsWith(todaySuffix) && (it.hasPhoto || it.highlightText.isNotBlank() || it.journalText.isNotBlank())
    }
    if (onThisDay != null) {
        return RealMemoryHighlight(
            dateKey = onThisDay.dateKey,
            title = "On This Day • ${onThisDay.dateKey.take(4)}",
            snippet = onThisDay.highlightText.ifBlank { onThisDay.journalText.ifBlank { onThisDay.photoCaption.ifBlank { onThisDay.diaryTitle } } },
            photoPath = onThisDay.photoPath.takeIf { it.isNotBlank() }
        )
    }

    val bestPhotoEntry = pastEntries.firstOrNull { it.hasPhoto }
    if (bestPhotoEntry != null) {
        return RealMemoryHighlight(
            dateKey = bestPhotoEntry.dateKey,
            title = bestPhotoEntry.diaryTitle.ifBlank { "Captured Moment" },
            snippet = bestPhotoEntry.photoCaption.ifBlank { bestPhotoEntry.highlightText.ifBlank { "Revisit your memory from ${bestPhotoEntry.dateKey}." } },
            photoPath = bestPhotoEntry.photoPath
        )
    }

    val pastScrap = scrapbook.pages.firstOrNull { it.dateKey < todayKey }
    if (pastScrap != null) {
        return RealMemoryHighlight(
            dateKey = pastScrap.dateKey,
            title = pastScrap.title.ifBlank { "Scrapbook Page" },
            snippet = pastScrap.searchableText().ifBlank { "Revisit your scrapbook page from ${pastScrap.dateKey}." },
            photoPath = pastScrap.photoPaths().firstOrNull()
        )
    }

    val pastJournal = pastEntries.firstOrNull { it.highlightText.isNotBlank() || it.journalText.isNotBlank() || it.gratitudeText.isNotBlank() }
    return pastJournal?.let {
        RealMemoryHighlight(
            dateKey = it.dateKey,
            title = it.diaryTitle.ifBlank { "Past Reflection" },
            snippet = it.highlightText.ifBlank { it.gratitudeText.ifBlank { it.journalText } },
            photoPath = null
        )
    }
}

private fun computeGroundedDailyInsights(
    entries: List<DailyEntry>,
    todayEntry: DailyEntry,
    activeHabitsCount: Int,
    completedHabitsCount: Int,
    mealsLogged: Int,
    challenges: PersonalChallengesState,
    languages: DailyLanguagesState
): List<String> {
    val lines = mutableListOf<String>()
    val recent7 = entries.sortedByDescending { it.dateKey }.take(7)
    val sleepVals = recent7.map { it.sleepHours }.filter { it > 0.0 }
    if (sleepVals.size >= 3) {
        lines += "Your recent 7-day average sleep is ${"%.1f".format(sleepVals.average())} hours across ${sleepVals.size} recorded nights."
    }
    if (activeHabitsCount > 0) {
        val left = (activeHabitsCount - completedHabitsCount).coerceAtLeast(0)
        lines += if (left == 0) "All $activeHabitsCount active habits are complete today."
        else "$completedHabitsCount of $activeHabitsCount habits completed today ($left remaining)."
    }
    val langStreak = languages.currentStreakDays()
    if (langStreak > 0) {
        lines += "You're on a $langStreak-day Daily Languages practice streak with ${languages.wordsMasteredCount()} mastered words."
    }
    if (mealsLogged > 0) {
        lines += "$mealsLogged meal${if (mealsLogged == 1) "" else "s"} logged in your Nutrition Journal today."
    }
    if (challenges.activeChallenges().isNotEmpty()) {
        lines += "${challenges.activeChallenges().size} personal challenge${if (challenges.activeChallenges().size == 1) "" else "s"} currently active."
    }
    if (lines.isEmpty()) {
        lines += "Log your mood, sleep, water, or a short reflection today to unlock personal observations grounded in your own history."
    }
    return lines
}

private fun dailyThoughtFor(dateKey: String): String {
    val quotes = listOf(
        "Small, unhurried rituals quietly shape the life you remember.",
        "Notice what gave you energy today, not just what demanded it.",
        "Consistency grows gentler when you measure progress in weeks, not hours.",
        "Every ordinary day holds one detail worth keeping.",
        "Rest is part of the work, not a reward after it.",
        "Write for the future version of yourself who will be glad you remembered.",
        "Begin where you are; one thoughtful step changes the tone of the whole day."
    )
    val dayOfYear = runCatching { LocalDate.parse(dateKey).dayOfYear }.getOrDefault(1)
    return quotes[dayOfYear % quotes.size]
}
