package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.R
import com.example.data.ActionableTip
import com.example.data.DailyEntry
import com.example.data.DashboardAnalytics
import com.example.data.DashboardCardId
import com.example.data.DashboardFilterState
import com.example.data.DashboardMetric
import com.example.data.DashboardPeriod
import com.example.data.DashboardSubView
import com.example.data.DateUtils
import com.example.data.FinanceAccount
import com.example.data.LifeScoreTemplate
import com.example.data.MoodCatalog
import com.example.data.ParsedBankAlert
import com.example.data.PersonalizedPrompt
import com.example.data.ScoreMetricKey
import com.example.data.TipCategory
import com.example.data.TipTone
import com.example.data.UpcomingCelebration
import com.example.data.UserProfile
import com.example.data.VoiceMemoItem
import com.example.data.YearlyMatrixMetric
import com.example.data.audio.VoicePlaybackState
import com.example.data.environment.AstronomyCalculator
import com.example.data.environment.DayEnvironmentContext
import com.example.data.environment.MoonPhaseInfo
import com.example.data.local.BackupPreferences
import com.example.ui.components.ActivityCardPalette
import com.example.ui.components.CelebrationBannerCard
import com.example.ui.components.CyclePhaseRingIcon
import com.example.ui.components.DashboardCardArrangeSheet
import com.example.ui.components.DashboardDiaryReadOnlyCard
import com.example.ui.components.DashboardFinanceOverviewCard
import com.example.ui.components.DashboardPlacesAnalyticsCard
import com.example.ui.components.FirstUseHintBanner
import com.example.ui.components.FillingWaterGlass
import com.example.ui.components.FinanceAccountsSection
import com.example.ui.components.FootstepsBadgeIcon
import com.example.ui.components.InteractiveMetricChartCard
import com.example.ui.components.LifeScoreDashboardCard
import com.example.ui.components.MoodFaceGlyph
import com.example.ui.components.MoonPhaseGlyph
import com.example.ui.components.MoonSunSleepArc
import com.example.ui.components.OpenBookBadgeIcon
import com.example.ui.components.ScreenTimeGaugeIcon
import com.example.ui.components.SpendingBreakdownCard
import com.example.ui.components.WeeklyDigestCard
import com.example.ui.components.activityPaletteFor
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.moodColorFor
import com.example.ui.components.moodLabelFor
import com.example.ui.components.weatherIconFor
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    filter: DashboardFilterState,
    analytics: DashboardAnalytics,
    profile: UserProfile,
    backupPrefs: BackupPreferences,
    todayEnvironment: DayEnvironmentContext?,
    onSelectPeriod: (DashboardPeriod) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onResetToCurrentPeriod: () -> Unit,
    onSetCustomRange: (String, String) -> Unit,
    onSelectMetric: (DashboardMetric) -> Unit,
    onOpenDateInJournal: (String) -> Unit,
    onInspectMonth: (Int, Int) -> Unit,
    onTipAction: (ActionableTip) -> Unit,
    onAnswerPersonalizedPrompt: (String) -> Unit,
    onRefreshWeather: () -> Unit = {},
    onOpenYearlyMatrix: (YearlyMatrixMetric) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    upcomingCelebrations: List<UpcomingCelebration> = emptyList(),
    onCelebrate: () -> Unit = {},
    onOpenCelebrations: () -> Unit = {},
    onUpdateScoreWeights: (Map<ScoreMetricKey, Int>) -> Unit = {},
    onApplyLifeScoreTemplate: (LifeScoreTemplate) -> Unit = {},
    onSaveCustomTemplate: (LifeScoreTemplate) -> Unit = {},
    onDeleteCustomTemplate: (String) -> Unit = {},
    focusedDiaryEntry: DailyEntry? = null,
    playbackState: VoicePlaybackState = VoicePlaybackState(),
    onTogglePlayVoiceMemo: (VoiceMemoItem) -> Unit = {},
    financeAccounts: List<FinanceAccount> = emptyList(),
    onSaveFinanceAccount: (FinanceAccount) -> Unit = {},
    onDeleteFinanceAccount: (String) -> Unit = {},
    onApplyParsedBankAlert: (ParsedBankAlert, String?) -> Unit = { _, _ -> },
    onMoveDashboardCard: (DashboardCardId, Int) -> Unit = { _, _ -> },
    onToggleDashboardCardPinned: (DashboardCardId) -> Unit = {},
    onSetDashboardCardVisible: (DashboardCardId, Boolean) -> Unit = { _, _ -> },
    onResetDashboardCards: () -> Unit = {},
    seenHints: Set<String> = emptySet(),
    onMarkHintSeen: (String) -> Unit = {}
) {
    val currency = profile.currencySymbol.ifBlank { "₹" }
    var showCustomRangePicker by remember { mutableStateOf(false) }
    var showManageAccountsSheet by remember { mutableStateOf(false) }
    var showArrangeCardsSheet by remember { mutableStateOf(false) }
    var activeSubView by rememberSaveable { mutableStateOf(DashboardSubView.OVERVIEW) }
    val todayMoon = remember { AstronomyCalculator.moonPhaseForDate(DateUtils.todayKey()) }
    val allMoods = remember(backupPrefs.customMoodsJson) { backupPrefs.resolvedAllMoods() }
    val allTemplates = remember(backupPrefs.lifeScoreTemplatesJson) { backupPrefs.resolvedAllTemplates() }

    val orderedCards = remember(backupPrefs.dashboardCardOrderCsv) { backupPrefs.resolvedDashboardCardOrder() }
    val pinnedCards = remember(backupPrefs.dashboardPinnedCardsCsv) { backupPrefs.resolvedPinnedDashboardCards() }
    val hiddenCards = remember(backupPrefs.dashboardHiddenCardsCsv) { backupPrefs.resolvedHiddenDashboardCards() }

    val visibleCardsForView = remember(activeSubView, orderedCards, pinnedCards, hiddenCards) {
        orderedCards.filter { card ->
            if (card in hiddenCards) return@filter false
            when (activeSubView) {
                DashboardSubView.OVERVIEW -> card.subView == DashboardSubView.OVERVIEW || card in pinnedCards
                DashboardSubView.HEALTH -> card.subView == DashboardSubView.HEALTH
                DashboardSubView.MONEY -> card.subView == DashboardSubView.MONEY
                DashboardSubView.TRENDS -> card.subView == DashboardSubView.TRENDS
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Compact Header with Streak + Settings Gear Icon
            item(key = "dash_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LIFE DASHBOARD",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Your Rhythm",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${analytics.currentStreakDays}d",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        IconButton(
                            onClick = { showArrangeCardsSheet = true },
                            modifier = Modifier.testTag("dashboard_arrange_cards_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Arrange Dashboard Cards",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("dashboard_open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Dashboard Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 1a. Calm View Switcher: Overview / Health / Money / Trends
            item(key = "dash_subview_chips") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashboardSubView.entries.forEach { view ->
                        FilterChip(
                            selected = activeSubView == view,
                            onClick = { activeSubView = view },
                            label = { Text(view.label, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_view_${view.name.lowercase()}")
                        )
                    }
                }
            }

            item(key = "dash_arrange_hint") {
                FirstUseHintBanner(
                    hintId = "dashboard_clean_views",
                    seenHints = seenHints,
                    title = "Calm, focused Insights",
                    body = "Overview highlights today's score, core metrics, and one insight. Switch tabs for Health, Money, or Trends—or tap the sliders icon to pin and reorder cards.",
                    onDismiss = onMarkHintSeen
                )
            }

            // 1b. Celebrations & Milestones Banner when birthdays/anniversaries/goals are today or upcoming
            if (upcomingCelebrations.isNotEmpty() && activeSubView == DashboardSubView.OVERVIEW) {
                item(key = "celebration_banner") {
                    CelebrationBannerCard(
                        upcomingCelebrations = upcomingCelebrations,
                        onCelebrateClick = onCelebrate,
                        onOpenCelebrations = onOpenCelebrations
                    )
                }
            }

            // 2. Period Selector + Compact Period Navigator
            item(key = "period_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DashboardPeriod.entries.forEach { period ->
                                val selected = filter.period == period
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onSelectPeriod(period)
                                            if (period == DashboardPeriod.CUSTOM) {
                                                showCustomRangePicker = true
                                            }
                                        }
                                        .testTag("period_tab_${period.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = period.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            if (filter.period == DashboardPeriod.CUSTOM) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = analytics.periodTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "${analytics.loggedDaysCount}/${analytics.totalDaysInPeriod} days logged",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { showCustomRangePicker = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .testTag("pick_custom_dates_button")
                                    ) {
                                        Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Dates")
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    val today = DateUtils.todayKey()
                                    listOf("14d" to 13, "30d" to 29, "90d" to 89).forEach { (label, daysBack) ->
                                        AssistChip(
                                            onClick = {
                                                onSetCustomRange(DateUtils.shiftDateKey(today, -daysBack), today)
                                            },
                                            label = { Text("Last $label") }
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = { onShiftPeriod(-1) },
                                        modifier = Modifier.testTag("dash_prev_period")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Previous ${filter.period.label.lowercase()}"
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = analytics.periodTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "${analytics.periodSubtitle} • ${analytics.loggedDaysCount}/${analytics.totalDaysInPeriod} logged",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    IconButton(
                                        onClick = { onShiftPeriod(1) },
                                        enabled = analytics.canGoForward,
                                        modifier = Modifier.testTag("dash_next_period")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "Next ${filter.period.label.lowercase()}",
                                            tint = if (analytics.canGoForward) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.28f)
                                            }
                                        )
                                    }
                                }
                                if (analytics.canGoForward) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TextButton(onClick = onResetToCurrentPeriod) {
                                            Text("Jump to current ${filter.period.label.lowercase()}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Render user-ordered cards for the active sub-view (Overview / Health / Money / Trends)
            visibleCardsForView.forEach { cardId ->
                when (cardId) {
                    DashboardCardId.TODAY_DIARY -> {
                        if (focusedDiaryEntry != null && focusedDiaryEntry.hasDiaryOrInk) {
                            item(key = "card_today_diary") {
                                DashboardDiaryReadOnlyCard(
                                    entry = focusedDiaryEntry,
                                    isToday = focusedDiaryEntry.dateKey == DateUtils.todayKey(),
                                    playbackState = playbackState,
                                    onTogglePlayVoiceMemo = onTogglePlayVoiceMemo,
                                    onOpenInJournal = onOpenDateInJournal
                                )
                            }
                        }
                    }

                    DashboardCardId.LIFE_SCORE -> {
                        if (backupPrefs.dashboardShowLifeScore) {
                            item(key = "card_life_score") {
                                LifeScoreDashboardCard(
                                    summary = analytics.lifeScore,
                                    onUpdateWeights = onUpdateScoreWeights,
                                    allTemplates = allTemplates,
                                    activeTemplateId = backupPrefs.activeLifeScoreTemplateId,
                                    allMoods = allMoods,
                                    onApplyTemplate = onApplyLifeScoreTemplate,
                                    onSaveCustomTemplate = onSaveCustomTemplate,
                                    onDeleteCustomTemplate = onDeleteCustomTemplate
                                )
                            }
                        }
                    }

                    DashboardCardId.KEY_METRICS -> {
                        item(key = "card_key_metrics") {
                            val moodPalette = activityPaletteFor("mood")
                            val sleepPalette = activityPaletteFor("sleep")
                            val stepsPalette = activityPaletteFor("steps")
                            val waterPalette = activityPaletteFor("water")
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "KEY METRICS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Tap any tile for Yearly Grid",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val dayResolvedMood = if (filter.period == DashboardPeriod.DAY && focusedDiaryEntry != null) {
                                        MoodCatalog.resolveForEntry(focusedDiaryEntry, allMoods)
                                    } else null
                                    val roundedMoodScore = analytics.avgMood.roundToInt().toLong().coerceIn(0L, 5L)
                                    val dashMoodEmoji = dayResolvedMood?.emoji
                                        ?: if (roundedMoodScore > 0L) MoodCatalog.emojiForLegacyScore(roundedMoodScore) else "🙂"
                                    val dashMoodLabel = dayResolvedMood?.label
                                        ?: if (roundedMoodScore > 0L) MoodCatalog.labelForLegacyScore(roundedMoodScore) else "—"
                                    ColourfulMetricCard(
                                        palette = moodPalette,
                                        title = "Mood & Energy",
                                        value = dashMoodLabel,
                                        subtitle = if (analytics.avgEnergy > 0) "Energy ${"%.1f".format(analytics.avgEnergy)}/5" else "Tap to view year",
                                        visual = { Text(text = dashMoodEmoji, fontSize = 32.sp) },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.MOOD) },
                                        modifier = Modifier.weight(1f).testTag("dashboard_card_mood")
                                    )
                                    ColourfulMetricCard(
                                        palette = sleepPalette,
                                        title = "Avg Sleep",
                                        value = if (analytics.avgSleep > 0) "${"%.1f".format(analytics.avgSleep)} hrs" else "—",
                                        subtitle = "Goal ${"%.1f".format(profile.sleepGoalHours)}h",
                                        visual = {
                                            MoonSunSleepArc(
                                                sleepHours = analytics.avgSleep,
                                                goalHours = profile.sleepGoalHours,
                                                modifier = Modifier.size(54.dp, 36.dp)
                                            )
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.SLEEP) },
                                        modifier = Modifier.weight(1f).testTag("dashboard_card_sleep")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ColourfulMetricCard(
                                        palette = stepsPalette,
                                        title = "Steps",
                                        value = if (analytics.avgSteps > 0) "%,d".format(analytics.avgSteps) else "—",
                                        subtitle = "Goal ${"%,d".format(profile.stepsGoal)}/day",
                                        visual = {
                                            FootstepsBadgeIcon(
                                                tint = stepsPalette.accent,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.STEPS) },
                                        modifier = Modifier.weight(1f).testTag("dashboard_card_steps")
                                    )
                                    ColourfulMetricCard(
                                        palette = waterPalette,
                                        title = "Hydration",
                                        value = if (analytics.avgWaterGlasses > 0) "${"%.1f".format(analytics.avgWaterGlasses)} gl" else "—",
                                        subtitle = "Goal ${profile.waterGoalGlasses} glasses",
                                        visual = {
                                            FillingWaterGlass(
                                                glasses = analytics.avgWaterGlasses.roundToInt().toLong(),
                                                goal = profile.waterGoalGlasses,
                                                modifier = Modifier.size(38.dp)
                                            )
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.WATER) },
                                        modifier = Modifier.weight(1f).testTag("dashboard_card_water")
                                    )
                                }
                            }
                        }
                    }

                    DashboardCardId.TOP_INSIGHT -> {
                        item(key = "card_top_insight") {
                            val topTip = analytics.actionableTips.firstOrNull()
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lightbulb,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "TOP INSIGHT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = analytics.insightCallout,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (topTip != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = topTip.headline,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = { onTipAction(topTip) }) {
                                                Text(topTip.actionLabel)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DashboardCardId.WEATHER -> {
                        if (backupPrefs.dashboardShowWeatherCard) {
                            item(key = "card_weather") {
                                DashboardWeatherSkyCard(
                                    todayEnvironment = todayEnvironment,
                                    todayMoon = todayMoon,
                                    savedLocationName = backupPrefs.savedLocationName,
                                    avgRestingHr = analytics.avgRestingHr,
                                    onRefreshWeather = onRefreshWeather
                                )
                            }
                        }
                    }

                    DashboardCardId.HEALTH_METRICS -> {
                        item(key = "card_health_metrics") {
                            val moodPalette = activityPaletteFor("mood")
                            val sleepPalette = activityPaletteFor("sleep")
                            val stepsPalette = activityPaletteFor("steps")
                            val waterPalette = activityPaletteFor("water")
                            val readingPalette = activityPaletteFor("reading")
                            val screenPalette = activityPaletteFor("screen")
                            val habitsPalette = activityPaletteFor("habits")
                            val exercisePalette = activityPaletteFor("exercise")
                            val cyclePalette = activityPaletteFor("cycle")

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "HEALTH & WELLNESS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Tap any tile for Yearly Grid",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ColourfulMetricCard(
                                        palette = sleepPalette,
                                        title = "Avg Sleep",
                                        value = if (analytics.avgSleep > 0) "${"%.1f".format(analytics.avgSleep)} hrs" else "—",
                                        subtitle = "Goal ${"%.1f".format(profile.sleepGoalHours)}h",
                                        visual = {
                                            MoonSunSleepArc(
                                                sleepHours = analytics.avgSleep,
                                                goalHours = profile.sleepGoalHours,
                                                modifier = Modifier.size(54.dp, 36.dp)
                                            )
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.SLEEP) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ColourfulMetricCard(
                                        palette = stepsPalette,
                                        title = "Steps",
                                        value = if (analytics.avgSteps > 0) "%,d".format(analytics.avgSteps) else "—",
                                        subtitle = "Goal ${"%,d".format(profile.stepsGoal)}/day",
                                        visual = {
                                            FootstepsBadgeIcon(
                                                tint = stepsPalette.accent,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.STEPS) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ColourfulMetricCard(
                                        palette = readingPalette,
                                        title = "Reading & Focus",
                                        value = formatDurationMinutes(analytics.totalReadingMinutes),
                                        subtitle = if (analytics.totalFocusMinutes > 0) {
                                            "${formatDurationMinutes(analytics.totalFocusMinutes)} focus"
                                        } else {
                                            "Total reading"
                                        },
                                        visual = {
                                            OpenBookBadgeIcon(
                                                tint = readingPalette.accent,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.READING) },
                                        modifier = Modifier.weight(1f).testTag("dashboard_card_reading")
                                    )
                                    val screenSubtitle = if (analytics.avgComputerScreenMinutes > 0) {
                                        "Phone ${formatDurationMinutes(analytics.avgPhoneScreenMinutes.toLong())} • PC ${formatDurationMinutes(analytics.avgComputerScreenMinutes.toLong())}"
                                    } else {
                                        "Limit ${formatDurationMinutes(profile.screenTimeLimitMinutes)}"
                                    }
                                    ColourfulMetricCard(
                                        palette = screenPalette,
                                        title = "Screen Time",
                                        value = if (analytics.avgScreenMinutes > 0) formatDurationMinutes(analytics.avgScreenMinutes.toLong()) else "—",
                                        subtitle = screenSubtitle,
                                        visual = {
                                            ScreenTimeGaugeIcon(
                                                minutes = analytics.avgPhoneScreenMinutes.toLong(),
                                                limitMinutes = profile.screenTimeLimitMinutes,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.SCREEN_TIME) },
                                        modifier = Modifier.weight(1f).testTag("dashboard_card_screen")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ColourfulMetricCard(
                                        palette = habitsPalette,
                                        title = "Habits & Care",
                                        value = "${analytics.habitCompletionRate}%",
                                        subtitle = "Meds ${analytics.medicineAdherenceRate}% taken",
                                        visual = {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = habitsPalette.iconBadge,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = habitsPalette.accent,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.HABITS) },
                                        modifier = Modifier.weight(1f).testTag("dashboard_card_habits")
                                    )
                                    ColourfulMetricCard(
                                        palette = exercisePalette,
                                        title = "Exercise",
                                        value = if (analytics.totalExerciseMinutes > 0) formatDurationMinutes(analytics.totalExerciseMinutes) else "—",
                                        subtitle = "Active workouts",
                                        visual = {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = exercisePalette.iconBadge,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.FitnessCenter,
                                                        contentDescription = null,
                                                        tint = exercisePalette.accent,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.EXERCISE) },
                                        modifier = Modifier.weight(1f).testTag("dashboard_card_exercise")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ColourfulMetricCard(
                                        palette = waterPalette,
                                        title = "Hydration",
                                        value = if (analytics.avgWaterGlasses > 0) "${"%.1f".format(analytics.avgWaterGlasses)} gl" else "—",
                                        subtitle = "Goal ${profile.waterGoalGlasses} glasses",
                                        visual = {
                                            FillingWaterGlass(
                                                glasses = analytics.avgWaterGlasses.roundToInt().toLong(),
                                                goal = profile.waterGoalGlasses,
                                                modifier = Modifier.size(38.dp)
                                            )
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.WATER) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ColourfulMetricCard(
                                        palette = moodPalette,
                                        title = "Resting HR",
                                        value = if (analytics.avgRestingHr > 0) "${analytics.avgRestingHr} bpm" else "—",
                                        subtitle = "Heart rate average",
                                        visual = {
                                            Icon(
                                                imageVector = Icons.Rounded.MonitorHeart,
                                                contentDescription = null,
                                                tint = moodPalette.accent,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        },
                                        onClick = { onOpenYearlyMatrix(YearlyMatrixMetric.SLEEP) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (profile.isCycleTrackingActive) {
                                    val cycleStatus = analytics.currentCycleStatus
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = cyclePalette.container,
                                        border = BorderStroke(1.2.dp, cyclePalette.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(24.dp))
                                            .clickable { onOpenYearlyMatrix(YearlyMatrixMetric.CYCLE) }
                                            .testTag("dashboard_card_cycle")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            CyclePhaseRingIcon(
                                                phase = cycleStatus?.phase ?: "Cycle",
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (cycleStatus != null) {
                                                        "Cycle Day ${cycleStatus.cycleDay} • ${cycleStatus.phase}"
                                                    } else {
                                                        "Cycle & Period Rhythm"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = if (cycleStatus != null) {
                                                        "Next cycle: ${DateUtils.formatDayMonth(cycleStatus.nextPeriodStartKey)} • Ovulation ${DateUtils.formatDayMonth(cycleStatus.ovulationDateKey)}"
                                                    } else {
                                                        "Log period dates to unlock cycle & ovulation forecasts"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item(key = "health_goals_banner") {
                            val goalsPalette = activityPaletteFor("goals")
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = goalsPalette.container,
                                border = BorderStroke(1.2.dp, goalsPalette.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { onOpenYearlyMatrix(YearlyMatrixMetric.GOALS) }
                                    .testTag("dashboard_goals_summary")
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                imageVector = Icons.Rounded.Flag,
                                                contentDescription = null,
                                                tint = goalsPalette.accent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text("Recurring Goals", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    text = "${analytics.goalCheckInsCount} check-ins • ${analytics.activeGoalsCount} active",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${analytics.goalCompletionRate}%",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = goalsPalette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (analytics.activeGoalsCount > 0) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        LinearProgressIndicator(
                                            progress = { (analytics.goalCompletionRate / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                            color = goalsPalette.accent,
                                            trackColor = goalsPalette.accent.copy(alpha = 0.20f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DashboardCardId.WEEKLY_DIGEST -> {
                        if (backupPrefs.dashboardShowWeeklyDigest) {
                            item(key = "card_weekly_digest") {
                                WeeklyDigestCard(
                                    digest = analytics.weeklyDigest,
                                    onOpenDateInJournal = onOpenDateInJournal
                                )
                            }
                        }
                    }

                    DashboardCardId.ACTIONABLE_TIPS -> {
                        if (backupPrefs.dashboardShowActionableTips && analytics.actionableTips.isNotEmpty()) {
                            item(key = "card_actionable_tips") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lightbulb,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Actionable Tips",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                        Text(
                                            text = "Swipe (${analytics.actionableTips.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(end = 6.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("actionable_tips_row")
                                    ) {
                                        items(analytics.actionableTips, key = { it.id }) { tip ->
                                            ActionableTipCarouselCard(
                                                tip = tip,
                                                onActionClick = { onTipAction(tip) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DashboardCardId.PLACES_ANALYTICS -> {
                        item(key = "card_places_analytics") {
                            DashboardPlacesAnalyticsCard(
                                summary = analytics.placesAnalytics,
                                periodLabel = analytics.periodTitle,
                                onLogPlaceToday = { onOpenDateInJournal(DateUtils.todayKey()) }
                            )
                        }
                    }

                    DashboardCardId.DAILY_PROMPT -> {
                        if (backupPrefs.dashboardShowDailyPrompt) {
                            item(key = "card_daily_prompt") {
                                PersonalizedPromptCard(
                                    prompt = analytics.personalizedPrompt,
                                    onAnswerPrompt = { onAnswerPersonalizedPrompt(analytics.personalizedPrompt.question) }
                                )
                            }
                        }
                    }

                    DashboardCardId.FINANCE_ACCOUNTS -> {
                        if (backupPrefs.dashboardShowSpendingSection) {
                            item(key = "card_finance_accounts") {
                                DashboardFinanceOverviewCard(
                                    overview = analytics.financeOverview,
                                    accounts = financeAccounts,
                                    currencySymbol = currency,
                                    onManageAccounts = { showManageAccountsSheet = true }
                                )
                            }
                        }
                    }

                    DashboardCardId.SPENDING_BREAKDOWN -> {
                        if (backupPrefs.dashboardShowSpendingSection) {
                            item(key = "card_spending_hero") {
                                val overBudget = analytics.periodBudget > 0.0 && analytics.totalSpending > analytics.periodBudget
                                val progress = if (analytics.periodBudget > 0.0) {
                                    (analytics.totalSpending / analytics.periodBudget).toFloat().coerceIn(0f, 1f)
                                } else 0f

                                Surface(
                                    shape = RoundedCornerShape(26.dp),
                                    color = if (overBudget) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(26.dp))
                                        .clickable { onOpenYearlyMatrix(YearlyMatrixMetric.SPENDING) }
                                        .testTag("dashboard_card_spending")
                                ) {
                                    val onBg = if (overBudget) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimary
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CurrencyRupee,
                                                    contentDescription = null,
                                                    tint = onBg,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${filter.period.label.uppercase()} SPENDING",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = onBg.copy(alpha = 0.88f)
                                                )
                                            }
                                            Surface(shape = CircleShape, color = onBg.copy(alpha = 0.16f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.GridView,
                                                        contentDescription = null,
                                                        tint = onBg,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (analytics.periodBudget > 0.0) "${analytics.budgetUsedPercent}% • Year" else "Year Grid",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                        color = onBg
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = formatCurrency(analytics.totalSpending, currency),
                                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = onBg,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (filter.period == DashboardPeriod.DAY) {
                                                "Daily budget pace: ${formatCurrency(analytics.periodBudget, currency)}"
                                            } else {
                                                "Avg ${formatCurrency(analytics.avgDailySpending, currency)}/day • Budget ${formatCurrency(analytics.periodBudget, currency)}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onBg.copy(alpha = 0.88f)
                                        )
                                        if (analytics.periodBudget > 0.0) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            LinearProgressIndicator(
                                                progress = { progress },
                                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                                color = onBg,
                                                trackColor = onBg.copy(alpha = 0.25f)
                                            )
                                        }
                                    }
                                }
                            }
                            item(key = "card_spending_breakdown") {
                                SpendingBreakdownCard(
                                    totalSpending = analytics.totalSpending,
                                    categorySpends = analytics.categorySpends,
                                    recentExpenses = analytics.recentExpenses,
                                    currencySymbol = currency
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Metric Chart lives cleanly in Health and Trends views
            if (activeSubView == DashboardSubView.HEALTH || activeSubView == DashboardSubView.TRENDS) {
                item(key = "interactive_chart") {
                    InteractiveMetricChartCard(
                        buckets = analytics.buckets,
                        selectedMetric = filter.selectedMetric,
                        currencySymbol = currency,
                        onSelectMetric = onSelectMetric,
                        onOpenDate = onOpenDateInJournal,
                        onInspectMonth = onInspectMonth
                    )
                }
            }

            if (filter.period == DashboardPeriod.DAY && activeSubView == DashboardSubView.OVERVIEW) {
                item(key = "day_snapshot") {
                    DaySnapshotDetailCard(
                        dateKey = filter.anchorDateKey,
                        entry = analytics.focusedDayEntry,
                        onOpenDateInJournal = onOpenDateInJournal
                    )
                }
            }

            if (analytics.totalAllTimeLoggedDays == 0) {
                item(key = "first_time_empty") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_reflection_1797934230344),
                                contentDescription = "Open paper journal illustration",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(18.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Start today's page to bring charts to life",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onOpenDateInJournal(DateUtils.todayKey()) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Log Today in Journal")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showCustomRangePicker) {
        val initialStart = remember(filter.customStartKey) { DateUtils.utcMillisFromDateKey(filter.customStartKey) }
        val initialEnd = remember(filter.customEndKey) { DateUtils.utcMillisFromDateKey(filter.customEndKey) }
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = initialStart,
            initialSelectedEndDateMillis = initialEnd
        )

        DatePickerDialog(
            onDismissRequest = { showCustomRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val sMillis = pickerState.selectedStartDateMillis
                        val eMillis = pickerState.selectedEndDateMillis ?: sMillis
                        if (sMillis != null && eMillis != null) {
                            onSetCustomRange(
                                DateUtils.dateKeyFromUtcMillis(sMillis),
                                DateUtils.dateKeyFromUtcMillis(eMillis)
                            )
                        }
                        showCustomRangePicker = false
                    },
                    enabled = pickerState.selectedStartDateMillis != null,
                    modifier = Modifier.testTag("confirm_custom_range_button")
                ) {
                    Text("Apply Range")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRangePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                title = {
                    Text(
                        text = "Select custom date range",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                modifier = Modifier.height(460.dp)
            )
        }
    }

    if (showArrangeCardsSheet) {
        DashboardCardArrangeSheet(
            orderedCards = orderedCards,
            pinnedCards = pinnedCards,
            hiddenCards = hiddenCards,
            onMoveCard = onMoveDashboardCard,
            onTogglePin = onToggleDashboardCardPinned,
            onToggleVisible = onSetDashboardCardVisible,
            onReset = onResetDashboardCards,
            onDismiss = { showArrangeCardsSheet = false }
        )
    }

    if (showManageAccountsSheet) {
        val accountsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showManageAccountsSheet = false },
            sheetState = accountsSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FinanceAccountsSection(
                    accounts = financeAccounts,
                    overview = analytics.financeOverview,
                    currencySymbol = currency,
                    onSaveAccount = onSaveFinanceAccount,
                    onDeleteAccount = onDeleteFinanceAccount,
                    onApplyParsedAlert = onApplyParsedBankAlert
                )
                Button(
                    onClick = { showManageAccountsSheet = false },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dashboard_accounts_done_button")
                ) {
                    Text("Done")
                }
            }
        }
    }
}

/**
 * Redesigned Dashboard Weather & Sky Card:
 * - Smaller, subtle local time badge at the top right
 * - Larger Weather icon + temperature + rain percentage with umbrella/rain icon
 * - Larger Moon phase icon + phase name & illumination
 * - Sunrise & Sunset timings cleanly anchored in the footer
 */
@Composable
private fun DashboardWeatherSkyCard(
    todayEnvironment: DayEnvironmentContext?,
    todayMoon: MoonPhaseInfo,
    savedLocationName: String,
    avgRestingHr: Int,
    onRefreshWeather: () -> Unit
) {
    val hasWeather = todayEnvironment != null &&
        todayEnvironment.weatherCondition.isNotBlank() &&
        todayEnvironment.temperatureC > -100.0
    val locationLabel = todayEnvironment?.locationName?.ifBlank { savedLocationName }
        ?: savedLocationName.ifBlank { "Set Weather City" }
    val localTime = todayEnvironment?.loggedTimeText?.ifBlank { AstronomyCalculator.currentTimeFormatted() }
        ?: AstronomyCalculator.currentTimeFormatted()
    val rainChance = todayEnvironment?.precipitationChancePercent ?: -1

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_weather_sky_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: Location + Smaller Local Time pill + Refresh icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = locationLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Smaller local time pill
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Local time",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = localTime,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefreshWeather,
                        modifier = Modifier.testTag("dashboard_refresh_weather_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh weather",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Center Hero: Larger Weather Icon + Rain % on Left, Larger Moon Icon on Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Weather Block (Left)
                Row(
                    modifier = Modifier.weight(1.15f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hasWeather) {
                                weatherIconFor(todayEnvironment!!.weatherCode, todayEnvironment.weatherCondition)
                            } else {
                                Icons.Rounded.WbSunny
                            },
                            contentDescription = todayEnvironment?.weatherCondition ?: "Weather",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (hasWeather) "${todayEnvironment!!.temperatureC.roundToInt()}°C" else "Tap ↻",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (hasWeather) todayEnvironment!!.weatherCondition else "Weather",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Rain Percentage Row with Umbrella Icon
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Umbrella,
                                contentDescription = "Rain probability",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (rainChance >= 0) "$rainChance% rain" else "—% rain",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Subtle vertical divider
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(54.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )

                // Moon Phase Block (Right — Larger Moon Icon!)
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MoonPhaseGlyph(
                        phaseIndex = todayMoon.phaseIndex,
                        litColor = MaterialTheme.colorScheme.tertiary,
                        darkColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.size(46.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = todayMoon.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${todayMoon.illuminationPercent}% lit",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (avgRestingHr > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MonitorHeart,
                                    contentDescription = "Resting heart rate",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "$avgRestingHr bpm",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // Footer: Sunrise & Sunset Timings
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbTwilight,
                        contentDescription = "Sunrise",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Rise ${todayEnvironment?.sunriseTime?.ifBlank { "—" } ?: "—"}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val daylight = todayEnvironment?.daylightMinutes ?: 0
                if (daylight > 0) {
                    Text(
                        text = "${daylight / 60}h ${daylight % 60}m day",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = "Sunset",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Set ${todayEnvironment?.sunsetTime?.ifBlank { "—" } ?: "—"}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionableTipCarouselCard(
    tip: ActionableTip,
    onActionClick: () -> Unit
) {
    val containerColor = when (tip.tone) {
        TipTone.CELEBRATE -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        TipTone.DISCOVERY -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
        TipTone.GENTLE_NUDGE -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
        TipTone.ACTION -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val accentColor = when (tip.tone) {
        TipTone.CELEBRATE -> MaterialTheme.colorScheme.primary
        TipTone.DISCOVERY -> MaterialTheme.colorScheme.tertiary
        TipTone.GENTLE_NUDGE -> MaterialTheme.colorScheme.error
        TipTone.ACTION -> MaterialTheme.colorScheme.secondary
    }
    val categoryIcon = when (tip.category) {
        TipCategory.SLEEP -> Icons.Rounded.Bedtime
        TipCategory.MOVEMENT -> Icons.Rounded.DirectionsWalk
        TipCategory.CYCLE -> Icons.Rounded.WaterDrop
        TipCategory.WEATHER_SKY -> Icons.Rounded.WbSunny
        TipCategory.SPENDING -> Icons.Rounded.CurrencyRupee
        TipCategory.GOALS -> Icons.Rounded.Flag
        TipCategory.MIND -> Icons.Rounded.AutoStories
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(284.dp)
            .height(194.dp)
            .testTag("dashboard_tip_${tip.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = categoryIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tip.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = tip.headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tip.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = onActionClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("tip_action_${tip.id}")
            ) {
                Text(tip.actionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DaySnapshotDetailCard(
    dateKey: String,
    entry: DailyEntry?,
    onOpenDateInJournal: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DAY SNAPSHOT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (entry != null && entry.hasAnyContent()) {
                            "${entry.loggedPromptCount()} of ${DailyEntry.TOTAL_PROMPT_PILLARS} pillars logged"
                        } else {
                            "Nothing logged yet"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                FilledTonalButton(
                    onClick = { onOpenDateInJournal(dateKey) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (entry != null && entry.hasAnyContent()) "Edit" else "Log")
                }
            }

            if (entry != null && entry.hasAnyContent()) {
                if (entry.moodScore > 0L || entry.moodTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (entry.moodScore > 0L) {
                            Surface(
                                shape = CircleShape,
                                color = moodColorFor(entry.moodScore).copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "Mood: ${moodLabelFor(entry.moodScore)} (${entry.moodScore}/5)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = moodColorFor(entry.moodScore),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        entry.moodTags.forEach { tag ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                val note = entry.highlightText.ifBlank { entry.journalText.ifBlank { entry.gratitudeText } }
                if (note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "“$note”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonalizedPromptCard(
    prompt: PersonalizedPrompt,
    onAnswerPrompt: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_personalized_prompt")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = prompt.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Text(
                text = "“${prompt.question}”",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            Text(
                text = prompt.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
            )

            FilledTonalButton(
                onClick = onAnswerPrompt,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("answer_personalized_prompt_button")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reflect in Today's Journal")
            }
        }
    }
}

@Composable
private fun ColourfulMetricCard(
    palette: ActivityCardPalette,
    title: String,
    value: String,
    subtitle: String,
    visual: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.container,
        border = BorderStroke(1.2.dp, palette.border),
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                visual()
                Surface(
                    shape = CircleShape,
                    color = palette.iconBadge
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = "Open yearly grid for $title",
                            tint = palette.accent,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Year",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = palette.accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
