package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import com.example.data.AutoVisitStatus
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.FinanceAccount
import com.example.data.GoalDayStatus
import com.example.data.GoalItem
import com.example.data.HabitItem
import com.example.data.JournalTileId
import com.example.data.LifeScoreTemplate
import com.example.data.LocalMemoryPhotoImage
import com.example.data.MedicineItem
import com.example.data.MoodCatalog
import com.example.data.MoodOption
import com.example.data.ParsedBankAlert
import com.example.data.PeriodFlow
import com.example.data.PlaceCategory
import com.example.data.ScoreMetricKey
import com.example.data.SpendingCategory
import com.example.data.UpcomingCelebration
import com.example.data.UserProfile
import com.example.data.VoiceMemoItem
import com.example.data.audio.VoicePlaybackState
import com.example.data.audio.VoiceRecorderState
import com.example.data.calendar.CalendarEventItem
import com.example.data.environment.CitySearchResult
import com.example.data.environment.CycleStatusInfo
import com.example.data.health.HealthConnectStatus
import com.example.data.local.BackupPreferences
import com.example.data.screen.ScreenTimeSummary
import com.example.ui.components.CelebrationBannerCard
import com.example.ui.components.CyclePhaseRingIcon
import com.example.ui.components.DirectFreeDiaryCard
import com.example.ui.components.FillingWaterGlass
import com.example.ui.components.FootstepsBadgeIcon
import com.example.ui.components.GoalEditorDialog
import com.example.ui.components.InkStrokeSerializer
import com.example.ui.components.JournalSheetType
import com.example.ui.components.JournalTileDetailSheet
import com.example.ui.components.LifeScoreTemplatesSheet
import com.example.ui.components.MedicineEditorDialog
import com.example.ui.components.MetricPrioritiesSheet
import com.example.ui.components.MoonSunSleepArc
import com.example.ui.components.OpenBookBadgeIcon
import com.example.ui.components.ScreenTimeGaugeIcon
import com.example.ui.components.WeatherLocationDialog
import com.example.ui.components.activityPaletteFor
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.parseHexColorOrNull
import com.example.ui.components.rememberGentleHaptic
import com.example.ui.components.weatherIconFor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.EnvironmentUiState
import com.example.viewmodel.SaveStatus
import kotlin.math.roundToInt

@Composable
fun TodayJournalScreen(
    selectedDateKey: String,
    draft: DailyEntry,
    profile: UserProfile,
    backupPrefs: BackupPreferences,
    activeGoals: List<GoalDayStatus>,
    habits: List<HabitItem>,
    dueMedicines: List<MedicineItem>,
    allMedicines: List<MedicineItem>,
    saveStatus: SaveStatus,
    environmentUiState: EnvironmentUiState,
    healthStatus: HealthConnectStatus,
    cycleStatus: CycleStatusInfo?,
    onShiftDate: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onUpdateDraft: ((DailyEntry) -> DailyEntry) -> Unit,
    onToggleGoal: (GoalItem) -> Unit,
    onAdjustGoal: (GoalItem, Double) -> Unit,
    onSaveGoal: (GoalItem) -> Unit,
    onToggleHabit: (String) -> Unit,
    onMarkAllHabits: () -> Unit,
    onToggleMedicine: (String) -> Unit,
    onMarkAllMedicines: () -> Unit,
    onSaveMedicine: (MedicineItem) -> Unit,
    onToggleMoodTag: (String) -> Unit,
    onAddExpense: (Double, SpendingCategory, String) -> Unit,
    onRemoveExpense: (String) -> Unit,
    onRefreshWeather: () -> Unit,
    onSearchCity: (String) -> Unit,
    onClearCitySearch: () -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onUseDeviceLocation: () -> Unit,
    onSyncHealthToday: () -> Unit,
    onSetPeriodFlow: (PeriodFlow) -> Unit,
    onToggleCycleSymptom: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSaveNow: () -> Unit,
    onOpenGuidedCheckIn: () -> Unit,
    onOpenSetupTab: () -> Unit,
    onOpenDiaryStudio: (DiaryStudioMode) -> Unit,
    onOpenSettings: () -> Unit,
    calendarEvents: List<CalendarEventItem> = emptyList(),
    hasCalendarPermission: Boolean = false,
    onConnectCalendar: () -> Unit = {},
    onRefreshCalendar: () -> Unit = {},
    onAddTodo: (String, String) -> Unit = { _, _ -> },
    onToggleTodo: (String) -> Unit = {},
    onRemoveTodo: (String) -> Unit = {},
    onImportCalendarEventAsTodo: (CalendarEventItem) -> Unit = {},
    onImportAllCalendarEvents: () -> Unit = {},
    onImportEventAsCelebration: (CalendarEventItem) -> Unit = {},
    upcomingCelebrations: List<UpcomingCelebration> = emptyList(),
    onCelebrate: () -> Unit = {},
    onOpenCelebrations: () -> Unit = {},
    allEntries: List<DailyEntry> = emptyList(),
    onSelectDate: (String) -> Unit = {},
    recorderState: VoiceRecorderState = VoiceRecorderState(),
    playbackState: VoicePlaybackState = VoicePlaybackState(),
    screenTimeSummary: ScreenTimeSummary = ScreenTimeSummary(),
    onDictateToDiary: () -> Unit = {},
    onDictateToReflection: () -> Unit = {},
    onStartVoiceMemo: () -> Unit = {},
    onStopSaveVoiceMemo: () -> Unit = {},
    onCancelVoiceMemo: () -> Unit = {},
    onTogglePlayVoiceMemo: (VoiceMemoItem) -> Unit = {},
    onDeleteVoiceMemo: (VoiceMemoItem) -> Unit = {},
    onRequestScreenTimeAccess: () -> Unit = {},
    onSyncScreenTimeFromPhone: () -> Unit = {},
    onSelectMoodOption: (MoodOption) -> Unit = {},
    onAddCustomMood: (MoodOption) -> Unit = {},
    onDeleteCustomMood: (String) -> Unit = {},
    onApplyLifeScoreTemplate: (LifeScoreTemplate) -> Unit = {},
    onSaveCustomTemplate: (LifeScoreTemplate) -> Unit = {},
    onDeleteCustomTemplate: (String) -> Unit = {},
    onUpdateScoreWeights: (Map<ScoreMetricKey, Int>) -> Unit = {},
    financeAccounts: List<FinanceAccount> = emptyList(),
    onSaveFinanceAccount: (FinanceAccount) -> Unit = {},
    onDeleteFinanceAccount: (String) -> Unit = {},
    onApplyParsedBankAlert: (ParsedBankAlert, String?) -> Unit = { _, _ -> },
    onAddExpenseWithAccount: ((Double, SpendingCategory, String, String?) -> Unit)? = null,
    onCheckInCurrentLocationPlace: (PlaceCategory, String, Int) -> Unit = { _, _, _ -> },
    onAddManualPlace: (String, PlaceCategory, String, Int, String) -> Unit = { _, _, _, _, _ -> },
    onRemoveVisitedPlace: (String) -> Unit = {},
    autoVisitStatus: AutoVisitStatus = AutoVisitStatus(),
    onToggleAutoDetectPlaces: (Boolean) -> Unit = {},
    onSetAutoDetectMinDwell: (Int) -> Unit = {},
    onScanAutoVisitNow: () -> Unit = {}
) {
    val isToday = selectedDateKey == DateUtils.todayKey()
    val currency = profile.currencySymbol.ifBlank { "₹" }
    val activeHabits = remember(habits) { habits.filter { it.active } }
    val allActiveMedicines = remember(allMedicines) { allMedicines.filter { it.active } }
    val allMoods = remember(backupPrefs.customMoodsJson) { backupPrefs.resolvedAllMoods() }
    val allTemplates = remember(backupPrefs.lifeScoreTemplatesJson) { backupPrefs.resolvedAllTemplates() }
    val activeTemplate = remember(backupPrefs.lifeScoreTemplatesJson, backupPrefs.activeLifeScoreTemplateId) {
        backupPrefs.resolvedActiveTemplate()
    }

    var activeSheet by remember { mutableStateOf<JournalSheetType?>(null) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showNewGoalDialog by remember { mutableStateOf(false) }
    var showNewMedicineDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showPrioritiesSheet by remember { mutableStateOf(false) }

    val doneGoalsCount = activeGoals.count { it.isCompleted }
    val doneHabitsCount = activeHabits.count { it.id in draft.completedHabitIds }
    val takenMedsCount = dueMedicines.count { it.id in draft.takenMedicineIds }
    val diaryWords = remember(draft.diaryText) {
        draft.diaryText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val inkStrokeCount = remember(draft.inkStrokesJson) {
        InkStrokeSerializer.decode(draft.inkStrokesJson).size
    }

    var collapseCompletedTiles by rememberSaveable { mutableStateOf(false) }
    val haptic = rememberGentleHaptic(backupPrefs.gentleFeedbackEnabled)

    val allVisibleTiles = remember(
        backupPrefs.journalTileOrderCsv,
        backupPrefs.journalHiddenTilesCsv,
        backupPrefs.journalShowReflectionTile,
        profile.isCycleTrackingActive
    ) {
        backupPrefs.visibleOrderedTiles(profile.isCycleTrackingActive)
    }

    val completedTiles = remember(
        allVisibleTiles,
        draft,
        activeGoals,
        activeHabits,
        dueMedicines,
        profile.waterGoalGlasses,
        profile.sleepGoalHours,
        profile.stepsGoal
    ) {
        allVisibleTiles.filter { tile ->
            when (tile) {
                JournalTileId.WATER -> draft.waterGlasses >= profile.waterGoalGlasses
                JournalTileId.MOOD -> draft.moodScore > 0L || draft.moodEmoji.isNotBlank()
                JournalTileId.SLEEP -> draft.sleepHours > 0.0
                JournalTileId.MOVEMENT -> draft.stepsCount >= profile.stepsGoal || draft.exerciseMinutes > 0L
                JournalTileId.AGENDA -> draft.dailyTodos.isNotEmpty() && draft.dailyTodos.all { it.completed }
                JournalTileId.GOALS -> activeGoals.isNotEmpty() && activeGoals.all { it.isCompleted }
                JournalTileId.HABITS -> activeHabits.isNotEmpty() && activeHabits.all { it.id in draft.completedHabitIds }
                JournalTileId.MEDICINE -> dueMedicines.isNotEmpty() && dueMedicines.all { it.id in draft.takenMedicineIds }
                JournalTileId.SPENDING -> draft.expenses.isNotEmpty() || draft.spendingAmount > 0.0
                JournalTileId.MIND -> draft.readingMinutes > 0L
                JournalTileId.SCREEN -> draft.screenTimeMinutes > 0L || draft.computerScreenTimeMinutes > 0L || draft.focusMinutes > 0L
                JournalTileId.PLACES -> draft.visitedPlaces.isNotEmpty()
                JournalTileId.PHOTO -> draft.photoPath.isNotBlank()
                JournalTileId.DIARY -> draft.hasDiaryOrInk
                JournalTileId.REFLECTION -> draft.journalText.isNotBlank() || draft.gratitudeText.isNotBlank() || draft.highlightText.isNotBlank()
                JournalTileId.CYCLE -> draft.periodFlow != PeriodFlow.NONE.name
            }
        }
    }

    val remainingTiles = remember(allVisibleTiles, completedTiles) {
        allVisibleTiles.filterNot { it in completedTiles }
    }

    val visibleTileRows = remember(allVisibleTiles, remainingTiles, collapseCompletedTiles) {
        val listToShow = if (collapseCompletedTiles) remainingTiles else allVisibleTiles
        listToShow.chunked(2)
    }

    val currentHour = remember(selectedDateKey) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Masthead with Date Navigation & Settings Gear
            item(key = "journal_masthead") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onShiftDate(-1) },
                                modifier = Modifier.testTag("journal_prev_day")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Previous day"
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isToday) "TODAY'S JOURNAL" else DateUtils.dayOfWeekShort(selectedDateKey).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = DateUtils.formatFullDate(selectedDateKey),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onShiftDate(1) },
                                    enabled = !isToday,
                                    modifier = Modifier.testTag("journal_next_day")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Next day",
                                        tint = if (!isToday) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier.testTag("journal_open_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Journal Settings",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Compact status & optional Guided Check-In row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${draft.loggedPromptCount()}/${DailyEntry.TOTAL_PROMPT_PILLARS} logged",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                val (saveLabel, saveBg, saveFg) = when (saveStatus) {
                                    SaveStatus.SAVING -> Triple(
                                        "Saving…",
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    SaveStatus.SAVED -> Triple(
                                        "Saved ✓",
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        MaterialTheme.colorScheme.primary
                                    )
                                    SaveStatus.DIRTY -> Triple(
                                        "Editing…",
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    SaveStatus.ERROR -> Triple(
                                        "Retry save",
                                        MaterialTheme.colorScheme.errorContainer,
                                        MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    SaveStatus.IDLE -> Triple(
                                        if (draft.hasAnyContent()) "Saved ✓" else "Ready",
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = saveBg,
                                    modifier = Modifier.testTag("journal_autosave_pill")
                                ) {
                                    Text(
                                        text = saveLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = saveFg,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!isToday) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable(onClick = onJumpToToday)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = "Today",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { showTemplatesSheet = true }
                                        .testTag("journal_template_pill")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "${activeTemplate?.emoji ?: "🎛️"} ${activeTemplate?.name ?: "Templates"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (backupPrefs.journalShowGuidedCheckIn) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable(onClick = onOpenGuidedCheckIn)
                                            .testTag("open_guided_checkin_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Guided",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Optional Compact Weather & Health Sync Strip
            if (backupPrefs.journalShowWeatherStrip) {
                item(key = "journal_weather_strip") {
                    CompactJournalContextStrip(
                        entry = draft,
                        savedLocationName = backupPrefs.savedLocationName,
                        isLoadingWeather = environmentUiState.isLoading,
                        healthStatus = healthStatus,
                        onOpenLocationPicker = { showLocationDialog = true },
                        onRefreshWeather = onRefreshWeather,
                        onSyncHealthToday = onSyncHealthToday
                    )
                }
            }

            // Today's Celebration Banner if a birthday/anniversary/milestone is today
            val todayCelebrations = upcomingCelebrations.filter { it.isToday }
            if (isToday && todayCelebrations.isNotEmpty()) {
                item(key = "journal_celebration_banner") {
                    CelebrationBannerCard(
                        upcomingCelebrations = todayCelebrations,
                        onCelebrateClick = onCelebrate,
                        onOpenCelebrations = onOpenCelebrations
                    )
                }
            }

            // Time-Aware Today Prompt Banner (Morning: Sleep, Midday: Hydration/Focus, Evening: Reflection)
            if (isToday) {
                item(key = "time_aware_today_banner") {
                    val isMorning = currentHour < 12
                    val isEvening = currentHour >= 18
                    val (icon, eyebrow, promptText, ctaLabel, targetSheet) = when {
                        isMorning && draft.sleepHours <= 0.0 -> Tuple5(
                            Icons.Rounded.Bedtime,
                            "MORNING CHECK-IN",
                            "How did you sleep last night? Log hours and start your day mindfully.",
                            "Log Sleep",
                            JournalSheetType.SLEEP
                        )
                        isMorning -> Tuple5(
                            Icons.Rounded.WbSunny,
                            "GOOD MORNING",
                            "Set your mood and energy tone for the morning.",
                            "Check Mood",
                            JournalSheetType.MOOD
                        )
                        isEvening && draft.journalText.isBlank() && draft.gratitudeText.isBlank() -> Tuple5(
                            Icons.Rounded.NightsStay,
                            "EVENING REFLECTION",
                            "Wind down with one highlight or gratitude note before bed.",
                            "Reflect",
                            JournalSheetType.REFLECTION
                        )
                        isEvening -> Tuple5(
                            Icons.Rounded.NightsStay,
                            "EVENING WIND-DOWN",
                            "Evening logged—review your day or finish any open habits.",
                            "Habits",
                            JournalSheetType.HABITS
                        )
                        else -> Tuple5(
                            Icons.Rounded.WaterDrop,
                            "MIDDAY PULSE",
                            if (draft.waterGlasses < profile.waterGoalGlasses) {
                                "Hydration check: ${draft.waterGlasses}/${profile.waterGoalGlasses} glasses so far today."
                            } else {
                                "Hydration goal reached! Keep your afternoon momentum steady."
                            },
                            "+1 Glass",
                            null as JournalSheetType?
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("time_aware_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = eyebrow,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = promptText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    haptic()
                                    if (targetSheet != null) {
                                        activeSheet = targetSheet
                                    } else {
                                        onUpdateDraft {
                                            it.copy(waterGlasses = (it.waterGlasses + 1L).coerceAtMost(24L))
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("time_aware_banner_cta")
                            ) {
                                Text(ctaLabel, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Direct Inline Free Diary, Color Picker, Speech-to-Text & Voice Memos
            item(key = "direct_free_diary_section") {
                DirectFreeDiaryCard(
                    dateKey = selectedDateKey,
                    diaryTitle = draft.diaryTitle,
                    diaryText = draft.diaryText,
                    diaryBgColorHex = draft.diaryBgColorHex,
                    diaryTextColorHex = draft.diaryTextColorHex,
                    inkStrokeCount = inkStrokeCount,
                    voiceMemos = draft.voiceMemos,
                    recorderState = recorderState,
                    playbackState = playbackState,
                    onTitleChange = { title -> onUpdateDraft { it.copy(diaryTitle = title.take(120)) } },
                    onTextChange = { txt -> onUpdateDraft { it.copy(diaryText = txt.take(20_000)) } },
                    onUpdateDiaryColors = { bgHex, textHex ->
                        onUpdateDraft {
                            it.copy(diaryBgColorHex = bgHex, diaryTextColorHex = textHex)
                        }
                    },
                    onDictateToDiary = onDictateToDiary,
                    onStartVoiceMemo = onStartVoiceMemo,
                    onStopSaveVoiceMemo = onStopSaveVoiceMemo,
                    onCancelVoiceMemo = onCancelVoiceMemo,
                    onTogglePlayVoiceMemo = onTogglePlayVoiceMemo,
                    onDeleteVoiceMemo = onDeleteVoiceMemo,
                    onOpenDiaryStudio = onOpenDiaryStudio
                )
            }

            // Progressive Collapsible Summary Strip for Completed Items
            if (completedTiles.isNotEmpty() && allVisibleTiles.isNotEmpty()) {
                item(key = "progressive_completed_summary") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic()
                                collapseCompletedTiles = !collapseCompletedTiles
                            }
                            .testTag("toggle_collapse_completed_tiles")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (collapseCompletedTiles) {
                                            "Completed (${completedTiles.size}) • Showing ${remainingTiles.size} left"
                                        } else {
                                            "${completedTiles.size} of ${allVisibleTiles.size} trackers logged • Tap to focus"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = if (collapseCompletedTiles) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                    contentDescription = if (collapseCompletedTiles) "Expand completed trackers" else "Collapse completed trackers",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AnimatedVisibility(visible = collapseCompletedTiles) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    completedTiles.forEach { tile ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    when (tile) {
                                                        JournalTileId.DIARY -> onOpenDiaryStudio(DiaryStudioMode.WRITE)
                                                        JournalTileId.WATER -> {
                                                            haptic()
                                                            onUpdateDraft {
                                                                it.copy(waterGlasses = (it.waterGlasses + 1L).coerceAtMost(24L))
                                                            }
                                                        }
                                                        else -> activeSheet = tileToSheetType(tile)
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = tile.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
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

            // Dynamic 2×2 Customizable Journal Tile Grid
            if (visibleTileRows.isEmpty()) {
                item(key = "empty_tiles_notice") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (collapseCompletedTiles && allVisibleTiles.isNotEmpty()) {
                                    "All daily trackers complete!"
                                } else {
                                    "All journal tiles are hidden"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (collapseCompletedTiles && allVisibleTiles.isNotEmpty()) {
                                    "You've checked off every visible tracker for this page. Tap below to view all cards again."
                                } else {
                                    "Open Journal Settings to show and reorder your favourite daily tiles."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilledTonalButton(
                                onClick = {
                                    if (collapseCompletedTiles && allVisibleTiles.isNotEmpty()) {
                                        collapseCompletedTiles = false
                                    } else {
                                        onOpenSettings()
                                    }
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(if (collapseCompletedTiles && allVisibleTiles.isNotEmpty()) "Show All Cards" else "Customize Tiles")
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = visibleTileRows,
                    key = { _, row -> row.joinToString("_") { it.name } }
                ) { _, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { tileId ->
                            RenderJournalTile(
                                tileId = tileId,
                                draft = draft,
                                profile = profile,
                                currency = currency,
                                allMoods = allMoods,
                                activeGoalsCount = activeGoals.size,
                                doneGoalsCount = doneGoalsCount,
                                activeHabitsCount = activeHabits.size,
                                doneHabitsCount = doneHabitsCount,
                                dueMedicinesCount = dueMedicines.size,
                                allActiveMedicinesCount = allActiveMedicines.size,
                                takenMedsCount = takenMedsCount,
                                diaryWords = diaryWords,
                                inkStrokeCount = inkStrokeCount,
                                calendarEventsCount = calendarEvents.size,
                                hasCalendarPermission = hasCalendarPermission,
                                cycleStatus = cycleStatus,
                                onUpdateDraft = { transform ->
                                    haptic()
                                    onUpdateDraft(transform)
                                },
                                onSelectMoodOption = { mood ->
                                    haptic()
                                    onSelectMoodOption(mood)
                                },
                                onOpenSheet = { activeSheet = it },
                                onOpenDiaryStudio = onOpenDiaryStudio,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Save Button
            item(key = "save_journal_footer") {
                Button(
                    onClick = onSaveNow,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_journal_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Journal Page")
                }
            }

            item(key = "journal_bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Active Tile Detail Sheet
    val currentSheet = activeSheet
    if (currentSheet != null) {
        JournalTileDetailSheet(
            sheetType = currentSheet,
            dateKey = selectedDateKey,
            draft = draft,
            profile = profile,
            activeGoals = activeGoals,
            habits = habits,
            dueMedicines = dueMedicines,
            allActiveMedicines = allActiveMedicines,
            healthStatus = healthStatus,
            cycleStatus = cycleStatus,
            onUpdateDraft = onUpdateDraft,
            onToggleMoodTag = onToggleMoodTag,
            onToggleGoal = onToggleGoal,
            onAdjustGoal = onAdjustGoal,
            onOpenNewGoalDialog = { showNewGoalDialog = true },
            onToggleHabit = onToggleHabit,
            onMarkAllHabits = onMarkAllHabits,
            onToggleMedicine = onToggleMedicine,
            onMarkAllMedicines = onMarkAllMedicines,
            onOpenNewMedicineDialog = { showNewMedicineDialog = true },
            onAddExpense = onAddExpense,
            onRemoveExpense = onRemoveExpense,
            onSyncHealthToday = onSyncHealthToday,
            onSetPeriodFlow = onSetPeriodFlow,
            onToggleCycleSymptom = onToggleCycleSymptom,
            onPickPhoto = onPickPhoto,
            onRemovePhoto = onRemovePhoto,
            allEntries = allEntries,
            onJumpToDate = onSelectDate,
            calendarEvents = calendarEvents,
            hasCalendarPermission = hasCalendarPermission,
            onConnectCalendar = onConnectCalendar,
            onRefreshCalendar = onRefreshCalendar,
            onAddTodo = onAddTodo,
            onToggleTodo = onToggleTodo,
            onRemoveTodo = onRemoveTodo,
            onImportCalendarEventAsTodo = onImportCalendarEventAsTodo,
            onImportAllCalendarEvents = onImportAllCalendarEvents,
            onImportEventAsCelebration = onImportEventAsCelebration,
            screenTimeSummary = screenTimeSummary,
            onRequestScreenTimeAccess = onRequestScreenTimeAccess,
            onSyncScreenTimeFromPhone = onSyncScreenTimeFromPhone,
            onDictateToReflection = onDictateToReflection,
            allMoods = allMoods,
            onSelectMoodOption = onSelectMoodOption,
            onAddCustomMood = onAddCustomMood,
            onDeleteCustomMood = onDeleteCustomMood,
            financeAccounts = financeAccounts,
            onSaveFinanceAccount = onSaveFinanceAccount,
            onDeleteFinanceAccount = onDeleteFinanceAccount,
            onApplyParsedBankAlert = onApplyParsedBankAlert,
            onAddExpenseWithAccount = onAddExpenseWithAccount,
            isDetectingLocation = environmentUiState.isLoading,
            autoDetectPlacesEnabled = backupPrefs.autoDetectPlacesEnabled,
            autoDetectMinDwellMinutes = backupPrefs.autoDetectMinDwellMinutes,
            autoVisitStatus = autoVisitStatus,
            onToggleAutoDetectPlaces = onToggleAutoDetectPlaces,
            onSetAutoDetectMinDwell = onSetAutoDetectMinDwell,
            onScanAutoVisitNow = onScanAutoVisitNow,
            onCheckInCurrentLocationPlace = onCheckInCurrentLocationPlace,
            onAddManualPlace = onAddManualPlace,
            onRemoveVisitedPlace = onRemoveVisitedPlace,
            onOpenSetupTab = onOpenSetupTab,
            onDismiss = { activeSheet = null }
        )
    }

    if (showTemplatesSheet) {
        LifeScoreTemplatesSheet(
            allTemplates = allTemplates,
            activeTemplateId = backupPrefs.activeLifeScoreTemplateId,
            allMoods = allMoods,
            onApplyTemplate = onApplyLifeScoreTemplate,
            onSaveCustomTemplate = onSaveCustomTemplate,
            onDeleteCustomTemplate = onDeleteCustomTemplate,
            onOpenManualWeights = { showPrioritiesSheet = true },
            onDismiss = { showTemplatesSheet = false }
        )
    }

    if (showPrioritiesSheet) {
        MetricPrioritiesSheet(
            currentWeights = backupPrefs.resolvedLifeScoreWeights(),
            onDismiss = { showPrioritiesSheet = false },
            onSave = { updated ->
                onUpdateScoreWeights(updated)
                showPrioritiesSheet = false
            }
        )
    }

    if (showLocationDialog) {
        WeatherLocationDialog(
            currentLocationName = backupPrefs.savedLocationName,
            isSearching = environmentUiState.isSearchingCities,
            cityResults = environmentUiState.cityResults,
            onSearchQuery = onSearchCity,
            onSelectCity = onSelectCity,
            onUseDeviceLocation = onUseDeviceLocation,
            onDismiss = {
                onClearCitySearch()
                showLocationDialog = false
            }
        )
    }

    if (showNewGoalDialog) {
        GoalEditorDialog(
            initialGoal = null,
            onDismiss = { showNewGoalDialog = false },
            onSave = { goal ->
                onSaveGoal(goal)
                showNewGoalDialog = false
            }
        )
    }

    if (showNewMedicineDialog) {
        MedicineEditorDialog(
            initialMedicine = null,
            onDismiss = { showNewMedicineDialog = false },
            onSave = { med ->
                onSaveMedicine(med)
                showNewMedicineDialog = false
            }
        )
    }
}

@Composable
private fun RenderJournalTile(
    tileId: JournalTileId,
    draft: DailyEntry,
    profile: UserProfile,
    currency: String,
    allMoods: List<MoodOption>,
    activeGoalsCount: Int,
    doneGoalsCount: Int,
    activeHabitsCount: Int,
    doneHabitsCount: Int,
    dueMedicinesCount: Int,
    allActiveMedicinesCount: Int,
    takenMedsCount: Int,
    diaryWords: Int,
    inkStrokeCount: Int,
    calendarEventsCount: Int,
    hasCalendarPermission: Boolean,
    cycleStatus: CycleStatusInfo?,
    onUpdateDraft: ((DailyEntry) -> DailyEntry) -> Unit,
    onSelectMoodOption: (MoodOption) -> Unit,
    onOpenSheet: (JournalSheetType) -> Unit,
    onOpenDiaryStudio: (DiaryStudioMode) -> Unit,
    modifier: Modifier = Modifier
) {
    when (tileId) {
        JournalTileId.WATER -> {
            val waterPalette = activityPaletteFor("water")
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = waterPalette.container,
                border = BorderStroke(1.dp, waterPalette.border),
                modifier = modifier
                    .height(166.dp)
                    .testTag("tile_water")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hydration",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${draft.waterGlasses}/${profile.waterGoalGlasses}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = waterPalette.accent
                        )
                    }

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        FillingWaterGlass(
                            glasses = draft.waterGlasses,
                            goal = profile.waterGoalGlasses,
                            modifier = Modifier.size(52.dp),
                            onTapAddGlass = {
                                onUpdateDraft {
                                    it.copy(waterGlasses = (it.waterGlasses + 1L).coerceAtMost(24L))
                                }
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                onUpdateDraft {
                                    it.copy(waterGlasses = (it.waterGlasses - 1L).coerceAtLeast(0L))
                                }
                            },
                            enabled = draft.waterGlasses > 0L,
                            modifier = Modifier.testTag("tile_water_minus")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Remove 1 glass of water",
                                    tint = waterPalette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "glasses",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = {
                                onUpdateDraft {
                                    it.copy(waterGlasses = (it.waterGlasses + 1L).coerceAtMost(24L))
                                }
                            },
                            modifier = Modifier.testTag("tile_water_plus")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(waterPalette.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add 1 glass of water",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        JournalTileId.MOOD -> {
            val moodPalette = activityPaletteFor("mood")
            val resolvedMood = MoodCatalog.resolveForEntry(draft, allMoods)
            val resolvedAccent = resolvedMood?.let { parseHexColorOrNull(it.colorHex) } ?: moodPalette.accent
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = moodPalette.container,
                border = BorderStroke(1.dp, moodPalette.border),
                modifier = modifier
                    .height(166.dp)
                    .clickable { onOpenSheet(JournalSheetType.MOOD) }
                    .testTag("tile_mood")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mood",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = resolvedMood?.emoji ?: "🙂",
                            fontSize = 26.sp
                        )
                    }

                    Column {
                        Text(
                            text = resolvedMood?.label ?: "How do you feel?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (resolvedMood != null) resolvedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = buildString {
                            if (draft.moodTags.isNotEmpty()) append(draft.moodTags.first())
                            if (draft.energyScore > 0L) {
                                if (isNotEmpty()) append(" • ")
                                append("Energy logged")
                            }
                            if (isEmpty()) append("Tap for sick, tired & custom")
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MoodCatalog.quickTileMoods.forEach { option ->
                            val selected = resolvedMood != null &&
                                resolvedMood.emoji == option.emoji &&
                                resolvedMood.label.equals(option.label, ignoreCase = true)
                            val accent = parseHexColorOrNull(option.colorHex) ?: moodPalette.accent
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface
                                    )
                                    .clickable { onSelectMoodOption(option) }
                                    .testTag("tile_mood_emoji_${option.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option.emoji,
                                    fontSize = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        JournalTileId.SLEEP -> {
            val sleepPalette = activityPaletteFor("sleep")
            JournalSquareTile(
                title = "Sleep",
                primaryValue = if (draft.sleepHours > 0.0) "${"%.1f".format(draft.sleepHours)} hrs" else "Log sleep",
                subtitle = if (draft.sleepQuality > 0L) {
                    "Quality ${draft.sleepQuality}/5 • Goal ${"%.0f".format(profile.sleepGoalHours)}h"
                } else {
                    "Goal ${"%.1f".format(profile.sleepGoalHours)} hrs"
                },
                containerColor = sleepPalette.container,
                borderColor = sleepPalette.border,
                accentColor = sleepPalette.accent,
                progressFraction = (draft.sleepHours / profile.sleepGoalHours.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f),
                visual = {
                    MoonSunSleepArc(
                        sleepHours = draft.sleepHours,
                        goalHours = profile.sleepGoalHours,
                        modifier = Modifier.size(56.dp, 38.dp)
                    )
                },
                onClick = { onOpenSheet(JournalSheetType.SLEEP) },
                testTag = "tile_sleep",
                modifier = modifier
            )
        }

        JournalTileId.MOVEMENT -> {
            val stepsPalette = activityPaletteFor("steps")
            JournalSquareTile(
                title = "Movement",
                primaryValue = if (draft.stepsCount > 0L) "%,d".format(draft.stepsCount) else "Log steps",
                subtitle = buildString {
                    if (draft.exerciseMinutes > 0L) append("${draft.exerciseMinutes}m ${draft.exerciseType.ifBlank { "workout" }}")
                    else append("Goal %,d steps".format(profile.stepsGoal))
                    if (draft.restingHeartRate > 0L) append(" • ${draft.restingHeartRate} bpm")
                },
                containerColor = stepsPalette.container,
                borderColor = stepsPalette.border,
                accentColor = stepsPalette.accent,
                progressFraction = (draft.stepsCount.toFloat() / profile.stepsGoal.coerceAtLeast(1000L).toFloat()).coerceIn(0f, 1f),
                visual = {
                    FootstepsBadgeIcon(
                        tint = stepsPalette.accent,
                        modifier = Modifier.size(34.dp)
                    )
                },
                onClick = { onOpenSheet(JournalSheetType.MOVEMENT) },
                testTag = "tile_movement",
                modifier = modifier
            )
        }

        JournalTileId.GOALS -> {
            val goalsPalette = activityPaletteFor("goals")
            JournalIconTile(
                title = "Goals",
                primaryValue = if (activeGoalsCount > 0) "$doneGoalsCount / $activeGoalsCount" else "Add goal",
                subtitle = if (activeGoalsCount > 0) {
                    if (doneGoalsCount == activeGoalsCount) "All due goals done" else "Tap to check in"
                } else {
                    "Schedule recurring goals"
                },
                icon = Icons.Rounded.Flag,
                containerColor = goalsPalette.container,
                borderColor = goalsPalette.border,
                accentColor = goalsPalette.accent,
                iconBadgeColor = goalsPalette.iconBadge,
                progressFraction = if (activeGoalsCount > 0) doneGoalsCount.toFloat() / activeGoalsCount else 0f,
                onClick = { onOpenSheet(JournalSheetType.GOALS) },
                testTag = "tile_goals",
                modifier = modifier
            )
        }

        JournalTileId.HABITS -> {
            val habitsPalette = activityPaletteFor("habits")
            JournalIconTile(
                title = "Habits",
                primaryValue = if (activeHabitsCount > 0) "$doneHabitsCount / $activeHabitsCount" else "Setup",
                subtitle = if (activeHabitsCount > 0) {
                    if (doneHabitsCount == activeHabitsCount) "Full routine complete" else "Tap to check off"
                } else {
                    "Add habits in Routines"
                },
                icon = Icons.Rounded.CheckCircle,
                containerColor = habitsPalette.container,
                borderColor = habitsPalette.border,
                accentColor = habitsPalette.accent,
                iconBadgeColor = habitsPalette.iconBadge,
                progressFraction = if (activeHabitsCount > 0) doneHabitsCount.toFloat() / activeHabitsCount else 0f,
                onClick = { onOpenSheet(JournalSheetType.HABITS) },
                testTag = "tile_habits",
                modifier = modifier
            )
        }

        JournalTileId.MEDICINE -> {
            val medPalette = activityPaletteFor("care")
            JournalIconTile(
                title = "Medicine",
                primaryValue = if (dueMedicinesCount > 0) "$takenMedsCount / $dueMedicinesCount" else "Add med",
                subtitle = if (dueMedicinesCount > 0) {
                    "$dueMedicinesCount scheduled today"
                } else if (allActiveMedicinesCount > 0) {
                    "None due today • Tap all"
                } else {
                    "Recurring doses & pills"
                },
                icon = Icons.Rounded.Medication,
                containerColor = medPalette.container,
                borderColor = medPalette.border,
                accentColor = medPalette.accent,
                iconBadgeColor = medPalette.iconBadge,
                progressFraction = if (dueMedicinesCount > 0) takenMedsCount.toFloat() / dueMedicinesCount else 0f,
                onClick = { onOpenSheet(JournalSheetType.MEDICINE) },
                testTag = "tile_medicine",
                modifier = modifier
            )
        }

        JournalTileId.AGENDA -> {
            val doneTodos = draft.dailyTodos.count { it.completed }
            val totalTodos = draft.dailyTodos.size
            val accent = Color(0xFF0284C7)
            JournalIconTile(
                title = "Agenda & To-Do",
                primaryValue = when {
                    totalTodos > 0 -> "$doneTodos / $totalTodos tasks"
                    calendarEventsCount > 0 -> "$calendarEventsCount event${if (calendarEventsCount == 1) "" else "s"}"
                    else -> if (hasCalendarPermission) "Clear day" else "Sync cal"
                },
                subtitle = when {
                    calendarEventsCount > 0 && totalTodos > 0 -> "$calendarEventsCount calendar event${if (calendarEventsCount == 1) "" else "s"}"
                    calendarEventsCount > 0 -> "Tap to import meetings"
                    hasCalendarPermission -> "Tap to add tasks"
                    else -> "Connect Calendar & To-Dos"
                },
                icon = Icons.Rounded.CalendarMonth,
                containerColor = accent.copy(alpha = 0.11f),
                borderColor = accent.copy(alpha = 0.32f),
                accentColor = accent,
                iconBadgeColor = accent.copy(alpha = 0.18f),
                progressFraction = if (totalTodos > 0) doneTodos.toFloat() / totalTodos else 0f,
                onClick = { onOpenSheet(JournalSheetType.AGENDA) },
                testTag = "tile_agenda",
                modifier = modifier
            )
        }

        JournalTileId.SPENDING -> {
            val spendPalette = activityPaletteFor("spending")
            val dailyPace = (profile.monthlySpendingBudget / 30.0).coerceAtLeast(1.0)
            JournalIconTile(
                title = "Spending",
                primaryValue = if (draft.totalSpending > 0.0) formatCurrency(draft.totalSpending, currency) else "${currency}0",
                subtitle = if (draft.expenses.isNotEmpty()) {
                    "${draft.expenses.size} item${if (draft.expenses.size == 1) "" else "s"} logged"
                } else {
                    "Tap to log expenses"
                },
                icon = Icons.Rounded.CurrencyRupee,
                containerColor = spendPalette.container,
                borderColor = spendPalette.border,
                accentColor = spendPalette.accent,
                iconBadgeColor = spendPalette.iconBadge,
                progressFraction = if (profile.monthlySpendingBudget > 0.0) {
                    (draft.totalSpending / dailyPace).toFloat().coerceIn(0f, 1f)
                } else 0f,
                onClick = { onOpenSheet(JournalSheetType.SPENDING) },
                testTag = "tile_spending",
                modifier = modifier
            )
        }

        JournalTileId.MIND -> {
            val mindPalette = activityPaletteFor("reading")
            JournalSquareTile(
                title = "Reading & Focus",
                primaryValue = if (draft.readingMinutes > 0L || draft.focusMinutes > 0L) {
                    "${draft.readingMinutes}m / ${draft.focusMinutes}m"
                } else {
                    "Log mind"
                },
                subtitle = draft.bookTitle.ifBlank { "Read goal ${profile.readingGoalMinutes}m" },
                containerColor = mindPalette.container,
                borderColor = mindPalette.border,
                accentColor = mindPalette.accent,
                progressFraction = (draft.readingMinutes.toFloat() / profile.readingGoalMinutes.coerceAtLeast(10L).toFloat()).coerceIn(0f, 1f),
                visual = {
                    OpenBookBadgeIcon(
                        tint = mindPalette.accent,
                        modifier = Modifier.size(34.dp)
                    )
                },
                onClick = { onOpenSheet(JournalSheetType.MIND) },
                testTag = "tile_mind",
                modifier = modifier
            )
        }

        JournalTileId.SCREEN -> {
            val screenPalette = activityPaletteFor("screen")
            val totalScreen = draft.totalScreenTimeMinutes
            val subtitle = when {
                draft.computerScreenTimeMinutes > 0L ->
                    "Phone ${formatDurationMinutes(draft.screenTimeMinutes)} • PC ${formatDurationMinutes(draft.computerScreenTimeMinutes)}"
                else -> "Phone + PC • Limit ${formatDurationMinutes(profile.screenTimeLimitMinutes)}"
            }
            JournalSquareTile(
                title = "Screen Time",
                primaryValue = if (totalScreen > 0L) formatDurationMinutes(totalScreen) else "Log time",
                subtitle = subtitle,
                containerColor = screenPalette.container,
                borderColor = screenPalette.border,
                accentColor = screenPalette.accent,
                progressFraction = (draft.screenTimeMinutes.toFloat() / profile.screenTimeLimitMinutes.coerceAtLeast(30L).toFloat()).coerceIn(0f, 1f),
                visual = {
                    ScreenTimeGaugeIcon(
                        minutes = draft.screenTimeMinutes,
                        limitMinutes = profile.screenTimeLimitMinutes,
                        modifier = Modifier.size(34.dp)
                    )
                },
                onClick = { onOpenSheet(JournalSheetType.SCREEN) },
                testTag = "tile_screen",
                modifier = modifier
            )
        }

        JournalTileId.PLACES -> {
            val placesCount = draft.visitedPlaces.size
            val latest = draft.visitedPlaces.firstOrNull()
            val accent = Color(0xFF0F766E)
            JournalIconTile(
                title = "Places Visited",
                primaryValue = when {
                    placesCount > 0 -> "$placesCount spot${if (placesCount == 1) "" else "s"}"
                    else -> "Check in"
                },
                subtitle = if (latest != null) {
                    "${latest.resolvedCategory.emoji} ${latest.name}"
                } else {
                    "GPS or manual place log"
                },
                icon = Icons.Rounded.LocationOn,
                containerColor = accent.copy(alpha = 0.11f),
                borderColor = accent.copy(alpha = 0.30f),
                accentColor = accent,
                iconBadgeColor = accent.copy(alpha = 0.18f),
                progressFraction = (placesCount / 4f).coerceIn(0f, 1f),
                onClick = { onOpenSheet(JournalSheetType.PLACES) },
                testTag = "tile_places",
                modifier = modifier
            )
        }

        JournalTileId.PHOTO -> {
            if (draft.hasPhoto) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = modifier
                        .height(166.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onOpenSheet(JournalSheetType.PHOTO) }
                        .testTag("tile_photo")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LocalMemoryPhotoImage(
                            relativePath = draft.photoPath,
                            contentDescription = draft.photoCaption.ifBlank { "Today's photo memory" },
                            thumbnail = true,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                    )
                                )
                        )
                        Text(
                            text = "Photo Memory",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        )
                        Text(
                            text = draft.photoCaption.ifBlank { "Tap to view or caption" },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        )
                    }
                }
            } else {
                JournalIconTile(
                    title = "Photo Memory",
                    primaryValue = "Add photo",
                    subtitle = "Save a photo of the day",
                    icon = Icons.Rounded.PhotoCamera,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    accentColor = MaterialTheme.colorScheme.primary,
                    iconBadgeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    progressFraction = 0f,
                    onClick = { onOpenSheet(JournalSheetType.PHOTO) },
                    testTag = "tile_photo",
                    modifier = modifier
                )
            }
        }

        JournalTileId.DIARY -> {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                modifier = modifier
                    .height(166.dp)
                    .clickable { onOpenDiaryStudio(DiaryStudioMode.WRITE) }
                    .testTag("tile_free_diary")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Free Diary",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Text(
                            text = when {
                                diaryWords > 0 -> "$diaryWords words"
                                inkStrokeCount > 0 -> "$inkStrokeCount ink strokes"
                                else -> "Write freely"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = draft.diaryTitle.ifBlank { "Full-screen diary & ink" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenDiaryStudio(DiaryStudioMode.INK) }
                            .testTag("tile_spen_ink_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Draw,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "S-Pen Ink",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }

        JournalTileId.REFLECTION -> {
            val hasReflection = draft.journalText.isNotBlank() ||
                draft.highlightText.isNotBlank() ||
                draft.gratitudeText.isNotBlank()
            JournalIconTile(
                title = "Reflection",
                primaryValue = if (hasReflection) "Logged" else "Reflect",
                subtitle = draft.highlightText.ifBlank {
                    draft.gratitudeText.ifBlank { "Prompt, highlight & gratitude" }
                },
                icon = Icons.Rounded.EditNote,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                accentColor = MaterialTheme.colorScheme.secondary,
                iconBadgeColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                progressFraction = if (hasReflection) 1f else 0f,
                onClick = { onOpenSheet(JournalSheetType.REFLECTION) },
                testTag = "tile_reflection",
                modifier = modifier
            )
        }

        JournalTileId.CYCLE -> {
            val cyclePalette = activityPaletteFor("cycle")
            val flow = PeriodFlow.fromRaw(draft.periodFlow)
            val cycleSubtitle = when {
                cycleStatus == null -> "Dates, ovulation & cycle"
                cycleStatus.isInFertileWindow -> "Ovulation ${DateUtils.formatDayMonth(cycleStatus.ovulationDateKey)}"
                else -> "Next: ${DateUtils.formatDayMonth(cycleStatus.nextPeriodStartKey)}"
            }
            JournalSquareTile(
                title = "Cycle",
                primaryValue = cycleStatus?.let { "Day ${it.cycleDay}" } ?: flow.shortLabel,
                subtitle = cycleSubtitle,
                containerColor = cyclePalette.container,
                borderColor = cyclePalette.border,
                accentColor = cyclePalette.accent,
                progressFraction = if (flow != PeriodFlow.NONE) 1f else 0.25f,
                visual = {
                    CyclePhaseRingIcon(
                        phase = cycleStatus?.phase ?: "",
                        modifier = Modifier.size(34.dp)
                    )
                },
                onClick = { onOpenSheet(JournalSheetType.CYCLE) },
                testTag = "tile_cycle",
                modifier = modifier
            )
        }
    }
}

@Composable
private fun CompactJournalContextStrip(
    entry: DailyEntry,
    savedLocationName: String,
    isLoadingWeather: Boolean,
    healthStatus: HealthConnectStatus,
    onOpenLocationPicker: () -> Unit,
    onRefreshWeather: () -> Unit,
    onSyncHealthToday: () -> Unit
) {
    val locationLabel = entry.locationName.ifBlank { savedLocationName }.ifBlank { "Set City" }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("journal_context_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (entry.hasWeather) onRefreshWeather() else onOpenLocationPicker()
                    }
                    .padding(horizontal = 4.dp)
            ) {
                if (isLoadingWeather) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = if (entry.hasWeather) {
                            weatherIconFor(entry.weatherCode, entry.weatherCondition)
                        } else {
                            Icons.Rounded.LocationOn
                        },
                        contentDescription = "Weather",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (entry.hasWeather) {
                                "${entry.temperatureC.roundToInt()}°C • ${entry.weatherCondition}"
                            } else {
                                locationLabel
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.precipitationChancePercent >= 0) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = "Rain chance",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${entry.precipitationChancePercent}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = if (entry.hasWeather) locationLabel else "Tap to set weather city",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            FilledTonalButton(
                onClick = onSyncHealthToday,
                enabled = !healthStatus.isSyncing,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("journal_sync_health_button")
            ) {
                if (healthStatus.isSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (healthStatus.hasAnyPermission) "Sync" else "Trackers",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun JournalSquareTile(
    title: String,
    primaryValue: String,
    subtitle: String,
    containerColor: Color,
    borderColor: Color,
    accentColor: Color,
    progressFraction: Float,
    visual: @Composable () -> Unit,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(166.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                visual()
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = primaryValue,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.18f)
            )
        }
    }
}

@Composable
private fun JournalIconTile(
    title: String,
    primaryValue: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    borderColor: Color,
    accentColor: Color,
    iconBadgeColor: Color,
    progressFraction: Float,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    JournalSquareTile(
        title = title,
        primaryValue = primaryValue,
        subtitle = subtitle,
        containerColor = containerColor,
        borderColor = borderColor,
        accentColor = accentColor,
        progressFraction = progressFraction,
        visual = {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconBadgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
        },
        onClick = onClick,
        testTag = testTag,
        modifier = modifier
    )
}

private data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

private fun tileToSheetType(tile: JournalTileId): JournalSheetType? = when (tile) {
    JournalTileId.WATER -> null
    JournalTileId.MOOD -> JournalSheetType.MOOD
    JournalTileId.SLEEP -> JournalSheetType.SLEEP
    JournalTileId.MOVEMENT -> JournalSheetType.MOVEMENT
    JournalTileId.AGENDA -> JournalSheetType.AGENDA
    JournalTileId.GOALS -> JournalSheetType.GOALS
    JournalTileId.HABITS -> JournalSheetType.HABITS
    JournalTileId.MEDICINE -> JournalSheetType.MEDICINE
    JournalTileId.SPENDING -> JournalSheetType.SPENDING
    JournalTileId.MIND -> JournalSheetType.MIND
    JournalTileId.SCREEN -> JournalSheetType.SCREEN
    JournalTileId.PLACES -> JournalSheetType.PLACES
    JournalTileId.PHOTO -> JournalSheetType.PHOTO
    JournalTileId.DIARY -> null
    JournalTileId.REFLECTION -> JournalSheetType.REFLECTION
    JournalTileId.CYCLE -> JournalSheetType.CYCLE
}

