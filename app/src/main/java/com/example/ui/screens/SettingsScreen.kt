package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppFontStyle
import com.example.data.AppThemeMode
import com.example.data.AppThemePreset
import com.example.data.AppWallpaperPreset
import com.example.data.DashboardPeriod
import com.example.data.DateUtils
import com.example.data.JournalTileId
import com.example.data.LifeScoreTemplate
import com.example.data.MedicineTimeOfDay
import com.example.data.MoodOption
import com.example.data.ScoreMetricKey
import com.example.data.UserGender
import com.example.data.UserProfile
import com.example.data.environment.CitySearchResult
import com.example.data.health.HealthConnectStatus
import com.example.data.local.BackupPreferences
import com.example.data.screen.ScreenTimeSummary
import com.example.ui.components.AppThemePickerCard
import com.example.ui.theme.LocalHasWallpaper
import com.example.ui.components.CustomMoodEditorDialog
import com.example.ui.components.HealthConnectSettingsCard
import com.example.ui.components.JournalTileCustomizationCard
import com.example.ui.components.LifeScoreTemplatesSheet
import com.example.ui.components.LiveAutoSyncSettingsCard
import com.example.ui.components.MetricPrioritiesSheet
import com.example.ui.components.PhoneScreenTimeSyncCard
import com.example.ui.components.PrivacyLockSettingsCard
import com.example.ui.components.SmartRemindersSettingsCard
import com.example.ui.components.WeatherLocationDialog
import com.example.viewmodel.DriveBackupUiState
import com.example.viewmodel.EnvironmentUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SettingsSection(val label: String) {
    ALL("All"),
    JOURNAL("Journal"),
    DASHBOARD("Dashboard"),
    GOALS_HEALTH("Goals & Health"),
    PRIVACY_BACKUP("Privacy & Backup")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    initialSection: SettingsSection = SettingsSection.ALL,
    backupPrefs: BackupPreferences,
    driveUiState: DriveBackupUiState,
    healthStatus: HealthConnectStatus,
    environmentUiState: EnvironmentUiState,
    profile: UserProfile,
    onDismiss: () -> Unit,
    // Journal-specific settings
    onToggleJournalWeatherStrip: (Boolean) -> Unit,
    onToggleJournalGuidedCheckIn: (Boolean) -> Unit,
    onToggleJournalReflectionTile: (Boolean) -> Unit,
    onToggleWelcomeSplash: (Boolean) -> Unit = {},
    onMoveJournalTile: (JournalTileId, Int) -> Unit,
    onToggleJournalTileVisible: (JournalTileId, Boolean) -> Unit,
    onResetJournalTiles: () -> Unit,
    onSearchCity: (String) -> Unit,
    onClearCitySearch: () -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onUseDeviceLocation: () -> Unit,
    // Dashboard-specific settings
    onSetDashboardDefaultPeriod: (DashboardPeriod) -> Unit,
    onToggleDashboardWeatherCard: (Boolean) -> Unit,
    onToggleDashboardLifeScore: (Boolean) -> Unit = {},
    onToggleDashboardWeeklyDigest: (Boolean) -> Unit,
    onToggleDashboardActionableTips: (Boolean) -> Unit,
    onToggleDashboardSpendingSection: (Boolean) -> Unit,
    onToggleDashboardDailyPrompt: (Boolean) -> Unit,
    // Smart Reminders
    onToggleMedicineReminders: (Boolean) -> Unit,
    onToggleHabitReminder: (Boolean) -> Unit,
    onSetMedicineReminderHour: (MedicineTimeOfDay, Int) -> Unit,
    onSetHabitReminderHour: (Int) -> Unit,
    onSendTestReminder: () -> Unit,
    // Personal Daily Goals & Cycle
    onSaveGoals: (UserProfile) -> Unit,
    // Device Calendar Sync
    hasCalendarPermission: Boolean = false,
    onConnectCalendar: () -> Unit = {},
    // Phone Screen Time Sync
    screenTimeSummary: ScreenTimeSummary = ScreenTimeSummary(),
    onRequestScreenTimeAccess: () -> Unit = {},
    onSyncScreenTimeFromPhone: () -> Unit = {},
    // Live & Background Auto-Sync
    isLiveSyncing: Boolean = false,
    onSetAutoSyncIntervalMinutes: (Int) -> Unit = {},
    onToggleAutoSyncCalendarToTodos: (Boolean) -> Unit = {},
    onSyncAllNow: () -> Unit = {},
    onRequestHealthBackgroundAccess: () -> Unit = {},
    // Fitness Trackers & Health Connect
    onConnectHealthConnect: () -> Unit,
    onSyncHealthRecent: () -> Unit,
    onOpenHealthSettings: () -> Unit,
    onInstallHealthConnect: () -> Unit,
    onOpenTrackerApp: (String) -> Unit,
    // Privacy Lock
    onSavePrivacyPin: (String) -> Unit,
    onTogglePrivacyLock: (Boolean) -> Unit,
    onToggleBiometricUnlock: (Boolean) -> Unit,
    onToggleHideInRecents: (Boolean) -> Unit,
    onToggleHideWidgetsWhenLocked: (Boolean) -> Unit = {},
    onSetAutoLockDelay: (Long) -> Unit,
    onRemovePrivacyLock: () -> Unit,
    onToggleGentleFeedback: (Boolean) -> Unit = {},
    // Backup & Export
    onConnectGoogleDrive: () -> Unit,
    onBackupToDriveNow: () -> Unit,
    onRestoreFromDrive: () -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onDisconnectGoogleDrive: () -> Unit,
    onExportLocalFile: () -> Unit,
    onImportLocalFile: () -> Unit,
    // Custom Moods & Life Score Templates
    onAddCustomMood: (MoodOption) -> Unit = {},
    onDeleteCustomMood: (String) -> Unit = {},
    onApplyLifeScoreTemplate: (LifeScoreTemplate) -> Unit = {},
    onSaveCustomTemplate: (LifeScoreTemplate) -> Unit = {},
    onDeleteCustomTemplate: (String) -> Unit = {},
    onUpdateScoreWeights: (Map<ScoreMetricKey, Int>) -> Unit = {},
    onReplayTutorial: () -> Unit = {},
    // App Theme, Font Style & Wallpaper Picker
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSelectThemePreset: (AppThemePreset) -> Unit = {},
    onSelectCustomThemeAccentHex: (String) -> Unit = {},
    onSelectFontStyle: (AppFontStyle) -> Unit = {},
    onSelectWallpaperPreset: (AppWallpaperPreset) -> Unit = {},
    onPickCustomWallpaper: () -> Unit = {},
    onClearCustomWallpaper: () -> Unit = {},
    onChangeWallpaperOpacity: (Float) -> Unit = {}
) {
    BackHandler { onDismiss() }

    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showConfirmRestoreDialog by remember { mutableStateOf(false) }
    var showCustomMoodDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showPrioritiesSheet by remember { mutableStateOf(false) }

    var sleepGoalInput by remember(profile.sleepGoalHours) { mutableStateOf("%.1f".format(profile.sleepGoalHours)) }
    var stepsGoalInput by remember(profile.stepsGoal) { mutableStateOf(profile.stepsGoal.toString()) }
    var readingGoalInput by remember(profile.readingGoalMinutes) { mutableStateOf(profile.readingGoalMinutes.toString()) }
    var screenLimitInput by remember(profile.screenTimeLimitMinutes) { mutableStateOf(profile.screenTimeLimitMinutes.toString()) }
    var waterGoalInput by remember(profile.waterGoalGlasses) { mutableStateOf(profile.waterGoalGlasses.toString()) }
    var budgetGoalInput by remember(profile.monthlySpendingBudget) { mutableStateOf(profile.monthlySpendingBudget.toInt().toString()) }
    var currencyInput by remember(profile.currencySymbol) { mutableStateOf(profile.currencySymbol.ifBlank { "₹" }) }
    var displayNameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var selectedGender by remember(profile.gender) { mutableStateOf(profile.resolvedGender) }
    var trackCycleEnabled by remember(profile.trackCycleEnabled, profile.gender) {
        mutableStateOf(profile.isCycleTrackingActive)
    }
    var cycleLengthInput by remember(profile.averageCycleLengthDays) { mutableStateOf(profile.averageCycleLengthDays.toString()) }
    var periodLengthInput by remember(profile.averagePeriodLengthDays) { mutableStateOf(profile.averagePeriodLengthDays.toString()) }

    val showJournal = activeSection == SettingsSection.ALL || activeSection == SettingsSection.JOURNAL
    val showDashboard = activeSection == SettingsSection.ALL || activeSection == SettingsSection.DASHBOARD
    val showGoalsHealth = activeSection == SettingsSection.ALL || activeSection == SettingsSection.GOALS_HEALTH
    val showPrivacyBackup = activeSection == SettingsSection.ALL || activeSection == SettingsSection.PRIVACY_BACKUP

    val hasWallpaper = LocalHasWallpaper.current
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = if (hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header with Back Arrow
                item(key = "settings_top_bar") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("settings_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SETTINGS & PREFERENCES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Customize Dayleaf",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }

                        // Section Filter Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsSection.entries.forEach { section ->
                                FilterChip(
                                    selected = activeSection == section,
                                    onClick = { activeSection = section },
                                    label = { Text(section.label) },
                                    modifier = Modifier.testTag("settings_tab_${section.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // 0a. Customized App Theme Picker
                if (showJournal || showDashboard) {
                    item(key = "app_theme_picker_card") {
                        AppThemePickerCard(
                            currentMode = AppThemeMode.fromRaw(backupPrefs.appThemeMode),
                            currentPreset = AppThemePreset.fromRaw(backupPrefs.appThemePreset),
                            customAccentHex = backupPrefs.customThemeAccentHex,
                            currentFontStyle = AppFontStyle.fromRaw(backupPrefs.appFontStyle),
                            currentWallpaperPreset = AppWallpaperPreset.fromRaw(backupPrefs.appWallpaperPreset),
                            customWallpaperPath = backupPrefs.customWallpaperPath,
                            wallpaperOpacity = backupPrefs.wallpaperOpacity,
                            onSelectMode = onSelectThemeMode,
                            onSelectPreset = onSelectThemePreset,
                            onSelectCustomAccentHex = onSelectCustomThemeAccentHex,
                            onSelectFontStyle = onSelectFontStyle,
                            onSelectWallpaperPreset = onSelectWallpaperPreset,
                            onPickCustomWallpaper = onPickCustomWallpaper,
                            onClearCustomWallpaper = onClearCustomWallpaper,
                            onChangeWallpaperOpacity = onChangeWallpaperOpacity
                        )
                    }
                }

                // 0. Profile, Gender & Welcome Splash (Female-only Cycle Gate)
                if (showJournal || showGoalsHealth) {
                    item(key = "profile_gender_settings_card") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_gender_settings_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text("Profile & Personalization", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            text = "Greeting name, gender, and launch welcome screen",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = displayNameInput,
                                        onValueChange = { displayNameInput = it.take(50) },
                                        label = { Text("Display name") },
                                        placeholder = { Text("Used in welcome splash") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("setting_display_name_input")
                                    )
                                    FilledTonalButton(
                                        onClick = {
                                            onSaveGoals(
                                                profile.copy(
                                                    displayName = displayNameInput.trim(),
                                                    gender = selectedGender.name,
                                                    trackCycleEnabled = selectedGender == UserGender.FEMALE && trackCycleEnabled
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("setting_save_name_button")
                                    ) {
                                        Text("Save")
                                    }
                                }

                                Text(
                                    text = "Gender",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    UserGender.entries.forEach { g ->
                                        FilterChip(
                                            selected = selectedGender == g,
                                            onClick = {
                                                selectedGender = g
                                                val nextCycle = g == UserGender.FEMALE
                                                trackCycleEnabled = nextCycle
                                                onSaveGoals(
                                                    profile.copy(
                                                        displayName = displayNameInput.trim(),
                                                        gender = g.name,
                                                        trackCycleEnabled = nextCycle,
                                                        averageCycleLengthDays = cycleLengthInput.toIntOrNull()?.coerceIn(21, 45)
                                                            ?: profile.averageCycleLengthDays,
                                                        averagePeriodLengthDays = periodLengthInput.toIntOrNull()?.coerceIn(2, 10)
                                                            ?: profile.averagePeriodLengthDays
                                                    )
                                                )
                                            },
                                            label = { Text(g.label) },
                                            modifier = Modifier.testTag("setting_gender_${g.name.lowercase()}")
                                        )
                                    }
                                }

                                if (selectedGender == UserGender.FEMALE) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    SettingsSwitchRow(
                                        title = "Period, cycle & ovulation tracking",
                                        subtitle = "Track period dates, next predicted cycle, ovulation & fertile window calendar",
                                        checked = trackCycleEnabled,
                                        onCheckedChange = { enabled ->
                                            trackCycleEnabled = enabled
                                            onSaveGoals(
                                                profile.copy(
                                                    gender = UserGender.FEMALE.name,
                                                    trackCycleEnabled = enabled,
                                                    averageCycleLengthDays = cycleLengthInput.toIntOrNull()?.coerceIn(21, 45)
                                                        ?: profile.averageCycleLengthDays,
                                                    averagePeriodLengthDays = periodLengthInput.toIntOrNull()?.coerceIn(2, 10)
                                                        ?: profile.averagePeriodLengthDays
                                                )
                                            )
                                        },
                                        testTag = "setting_track_cycle_switch"
                                    )

                                    if (trackCycleEnabled) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = cycleLengthInput,
                                                onValueChange = { cycleLengthInput = it.filter { c -> c.isDigit() }.take(2) },
                                                label = { Text("Cycle (days)") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("setting_cycle_length_input")
                                            )
                                            OutlinedTextField(
                                                value = periodLengthInput,
                                                onValueChange = { periodLengthInput = it.filter { c -> c.isDigit() }.take(2) },
                                                label = { Text("Period (days)") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("setting_period_length_input")
                                            )
                                            FilledTonalButton(
                                                onClick = {
                                                    onSaveGoals(
                                                        profile.copy(
                                                            gender = UserGender.FEMALE.name,
                                                            trackCycleEnabled = true,
                                                            averageCycleLengthDays = cycleLengthInput.toIntOrNull()?.coerceIn(21, 45) ?: 28,
                                                            averagePeriodLengthDays = periodLengthInput.toIntOrNull()?.coerceIn(2, 10) ?: 5
                                                        )
                                                    )
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("setting_save_cycle_lengths")
                                            ) {
                                                Text("Save")
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Period & ovulation tracking is shown only when Female is selected.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                SettingsSwitchRow(
                                    title = "Welcome splash screen",
                                    subtitle = "Show a brief animated greeting screen whenever Dayleaf launches",
                                    checked = backupPrefs.showWelcomeSplash,
                                    onCheckedChange = onToggleWelcomeSplash,
                                    testTag = "setting_welcome_splash_switch"
                                )

                                SettingsSwitchRow(
                                    title = "Gentle haptic feedback",
                                    subtitle = "Light tactile confirmation when completing habits, water, or quick logs",
                                    checked = backupPrefs.gentleFeedbackEnabled,
                                    onCheckedChange = onToggleGentleFeedback,
                                    testTag = "setting_gentle_feedback_switch"
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable(onClick = onReplayTutorial)
                                        .testTag("settings_replay_tutorial_row")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.HelpOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text("Interactive App Tutorial", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "Replay the 6-step tour of Dayleaf features",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Start",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1. Journal-Specific Settings
                if (showJournal) {
                    item(key = "journal_settings_card") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journal_settings_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text("Journal Settings", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            text = "Control tiles and helpers shown on your daily Journal",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                SettingsSwitchRow(
                                    title = "Weather & sync strip",
                                    subtitle = "Show compact weather, rain %, and tracker sync bar above tiles",
                                    checked = backupPrefs.journalShowWeatherStrip,
                                    onCheckedChange = onToggleJournalWeatherStrip,
                                    testTag = "setting_journal_weather_strip"
                                )

                                SettingsSwitchRow(
                                    title = "Guided check-in button",
                                    subtitle = "Show the step-by-step evening review button in the Journal header",
                                    checked = backupPrefs.journalShowGuidedCheckIn,
                                    onCheckedChange = onToggleJournalGuidedCheckIn,
                                    testTag = "setting_journal_guided_checkin"
                                )

                                SettingsSwitchRow(
                                    title = "Evening reflection tile",
                                    subtitle = "Include the daily prompt, highlight, and gratitude card on the grid",
                                    checked = backupPrefs.journalShowReflectionTile,
                                    onCheckedChange = onToggleJournalReflectionTile,
                                    testTag = "setting_journal_reflection_tile"
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                // Weather city selector row
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { showLocationDialog = true }
                                        .testTag("settings_weather_location_row")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text("Weather & Sky City", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = backupPrefs.savedLocationName.ifBlank { "Tap to set city or use GPS" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Change",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "journal_tile_customization") {
                        JournalTileCustomizationCard(
                            backupPrefs = backupPrefs,
                            includeCycle = profile.isCycleTrackingActive,
                            onMoveTile = onMoveJournalTile,
                            onToggleTileVisible = onToggleJournalTileVisible,
                            onResetDefaults = onResetJournalTiles
                        )
                    }
                }

                // 1b. Custom Moods & Life Score Templates Studio
                if (showJournal || showDashboard) {
                    item(key = "custom_moods_and_templates_card") {
                        val customMoods = remember(backupPrefs.customMoodsJson) { backupPrefs.resolvedCustomMoods() }
                        val activeTemplate = remember(
                            backupPrefs.lifeScoreTemplatesJson,
                            backupPrefs.activeLifeScoreTemplateId
                        ) {
                            backupPrefs.resolvedActiveTemplate()
                        }
                        val customTemplatesCount = remember(backupPrefs.lifeScoreTemplatesJson) {
                            backupPrefs.resolvedCustomTemplates().size
                        }

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_moods_templates_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Custom Moods & Life Score Templates",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Personalize your emoji mood palette and switch or design Life Score scoring templates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { showCustomMoodDialog = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_add_custom_mood_button")
                                    ) {
                                        Text("+ Custom Mood", maxLines = 1)
                                    }
                                    FilledTonalButton(
                                        onClick = { showTemplatesSheet = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_manage_templates_button")
                                    ) {
                                        Text("Score Templates", maxLines = 1)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(text = activeTemplate?.emoji ?: "🎛️", fontSize = 20.sp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Active template: ${activeTemplate?.name ?: "Custom Weights"}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "${customMoods.size} custom moods • $customTemplatesCount custom templates",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (customMoods.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        customMoods.forEach { mood ->
                                            FilterChip(
                                                selected = true,
                                                onClick = { onDeleteCustomMood(mood.id) },
                                                label = { Text("${mood.emoji} ${mood.label} ×") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Dashboard-Specific Settings
                if (showDashboard) {
                    item(key = "dashboard_settings_card") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_settings_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Dashboard,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text("Dashboard Settings", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            text = "Choose default range and visible dashboard sections",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Text(
                                    text = "Default timeframe on open",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        DashboardPeriod.DAY,
                                        DashboardPeriod.WEEK,
                                        DashboardPeriod.MONTH,
                                        DashboardPeriod.YEAR
                                    ).forEach { period ->
                                        FilterChip(
                                            selected = backupPrefs.dashboardDefaultPeriod.equals(period.name, ignoreCase = true),
                                            onClick = { onSetDashboardDefaultPeriod(period) },
                                            label = { Text(period.label) },
                                            modifier = Modifier.testTag("setting_dash_period_${period.name.lowercase()}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                SettingsSwitchRow(
                                    title = "Gamified Life Score card",
                                    subtitle = "Show weighted Daily, Weekly, and Monthly scores with XP level & priorities",
                                    checked = backupPrefs.dashboardShowLifeScore,
                                    onCheckedChange = onToggleDashboardLifeScore,
                                    testTag = "setting_dash_life_score"
                                )

                                SettingsSwitchRow(
                                    title = "Weather & sky card",
                                    subtitle = "Display temperature, rain %, moon phase, and sunrise/sunset footer",
                                    checked = backupPrefs.dashboardShowWeatherCard,
                                    onCheckedChange = onToggleDashboardWeatherCard,
                                    testTag = "setting_dash_weather_card"
                                )

                                SettingsSwitchRow(
                                    title = "Weekly digest & correlations",
                                    subtitle = "Compare 7-day deltas and surface automatic personal correlations",
                                    checked = backupPrefs.dashboardShowWeeklyDigest,
                                    onCheckedChange = onToggleDashboardWeeklyDigest,
                                    testTag = "setting_dash_weekly_digest"
                                )

                                SettingsSwitchRow(
                                    title = "Scrollable actionable tips",
                                    subtitle = "Show horizontal coach cards with quick actions",
                                    checked = backupPrefs.dashboardShowActionableTips,
                                    onCheckedChange = onToggleDashboardActionableTips,
                                    testTag = "setting_dash_actionable_tips"
                                )

                                SettingsSwitchRow(
                                    title = "Spending hero & breakdown",
                                    subtitle = "Show total spend, budget bar, and category bars",
                                    checked = backupPrefs.dashboardShowSpendingSection,
                                    onCheckedChange = onToggleDashboardSpendingSection,
                                    testTag = "setting_dash_spending"
                                )

                                SettingsSwitchRow(
                                    title = "Personalized reflection prompt",
                                    subtitle = "Show a daily journal prompt tailored to your recent patterns",
                                    checked = backupPrefs.dashboardShowDailyPrompt,
                                    onCheckedChange = onToggleDashboardDailyPrompt,
                                    testTag = "setting_dash_daily_prompt"
                                )
                            }
                        }
                    }
                }

                // 3. Personal Daily Goals & Budget + Health Connect
                if (showGoalsHealth) {
                    item(key = "daily_goals_settings_card") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Personal Daily Goals & Budget", style = MaterialTheme.typography.titleLarge)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = sleepGoalInput,
                                        onValueChange = { sleepGoalInput = it.filter { c -> c.isDigit() || c == '.' }.take(4) },
                                        label = { Text("Sleep (hrs)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = stepsGoalInput,
                                        onValueChange = { stepsGoalInput = it.filter { c -> c.isDigit() }.take(6) },
                                        label = { Text("Daily Steps") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = readingGoalInput,
                                        onValueChange = { readingGoalInput = it.filter { c -> c.isDigit() }.take(3) },
                                        label = { Text("Reading (min)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = screenLimitInput,
                                        onValueChange = { screenLimitInput = it.filter { c -> c.isDigit() }.take(3) },
                                        label = { Text("Screen limit (min)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = waterGoalInput,
                                        onValueChange = { waterGoalInput = it.filter { c -> c.isDigit() }.take(2) },
                                        label = { Text("Water (glasses)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = currencyInput,
                                        onValueChange = { currencyInput = it.take(5) },
                                        label = { Text("Currency") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OutlinedTextField(
                                    value = budgetGoalInput,
                                    onValueChange = { budgetGoalInput = it.filter { c -> c.isDigit() }.take(8) },
                                    label = { Text("Monthly spending budget (${currencyInput.ifBlank { "₹" }})") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = {
                                        onSaveGoals(
                                            profile.copy(
                                                sleepGoalHours = sleepGoalInput.toDoubleOrNull()?.coerceIn(4.0, 14.0)
                                                    ?: profile.sleepGoalHours,
                                                stepsGoal = stepsGoalInput.toLongOrNull()?.coerceIn(1000L, 50000L)
                                                    ?: profile.stepsGoal,
                                                readingGoalMinutes = readingGoalInput.toLongOrNull()?.coerceIn(5L, 300L)
                                                    ?: profile.readingGoalMinutes,
                                                screenTimeLimitMinutes = screenLimitInput.toLongOrNull()?.coerceIn(30L, 720L)
                                                    ?: profile.screenTimeLimitMinutes,
                                                waterGoalGlasses = waterGoalInput.toLongOrNull()?.coerceIn(2L, 20L)
                                                    ?: profile.waterGoalGlasses,
                                                monthlySpendingBudget = budgetGoalInput.toDoubleOrNull()?.coerceIn(0.0, 10_000_000.0)
                                                    ?: profile.monthlySpendingBudget,
                                                currencySymbol = currencyInput.trim().ifBlank { "₹" },
                                                displayName = displayNameInput.trim(),
                                                gender = selectedGender.name,
                                                trackCycleEnabled = selectedGender == UserGender.FEMALE && trackCycleEnabled,
                                                averageCycleLengthDays = cycleLengthInput.toIntOrNull()?.coerceIn(21, 45)
                                                    ?: profile.averageCycleLengthDays,
                                                averagePeriodLengthDays = periodLengthInput.toIntOrNull()?.coerceIn(2, 10)
                                                    ?: profile.averagePeriodLengthDays
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_daily_goals_button")
                                ) {
                                    Text("Save Personal Goals")
                                }
                            }
                        }
                    }

                    item(key = "smart_reminders_settings") {
                        SmartRemindersSettingsCard(
                            backupPrefs = backupPrefs,
                            onToggleMedicineReminders = onToggleMedicineReminders,
                            onToggleHabitReminder = onToggleHabitReminder,
                            onSetMedicineReminderHour = onSetMedicineReminderHour,
                            onSetHabitReminderHour = onSetHabitReminderHour,
                            onSendTestReminder = onSendTestReminder
                        )
                    }

                    item(key = "live_auto_sync_settings") {
                        LiveAutoSyncSettingsCard(
                            backupPrefs = backupPrefs,
                            healthStatus = healthStatus,
                            screenTimeSummary = screenTimeSummary,
                            hasCalendarPermission = hasCalendarPermission,
                            isLiveSyncing = isLiveSyncing,
                            onSelectIntervalMinutes = onSetAutoSyncIntervalMinutes,
                            onToggleAutoImportCalendarTodos = onToggleAutoSyncCalendarToTodos,
                            onSyncAllNow = onSyncAllNow,
                            onRequestHealthBackgroundAccess = onRequestHealthBackgroundAccess
                        )
                    }

                    item(key = "calendar_sync_settings_card") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_calendar_sync_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Device Calendar Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = if (hasCalendarPermission) {
                                                "Connected • Meetings & reminders available in Journal Agenda"
                                            } else {
                                                "Read-only access to pull calendar meetings & birthdays into Dayleaf"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                FilledTonalButton(
                                    onClick = onConnectCalendar,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_connect_calendar_button")
                                ) {
                                    Text(if (hasCalendarPermission) "Refresh Calendar Events" else "Connect Device Calendar")
                                }
                            }
                        }
                    }

                    item(key = "screen_time_sync_settings_card") {
                        PhoneScreenTimeSyncCard(
                            dateKey = DateUtils.todayKey(),
                            screenTimeSummary = screenTimeSummary,
                            onRequestUsageAccess = onRequestScreenTimeAccess,
                            onSyncScreenTimeFromPhone = onSyncScreenTimeFromPhone
                        )
                    }

                    item(key = "health_connect_settings_card") {
                        HealthConnectSettingsCard(
                            healthStatus = healthStatus,
                            lastSyncEpochMs = backupPrefs.lastHealthSyncEpochMs,
                            onConnectOrRequestPermissions = onConnectHealthConnect,
                            onSyncRecentDays = onSyncHealthRecent,
                            onOpenHealthSettings = onOpenHealthSettings,
                            onInstallHealthConnect = onInstallHealthConnect,
                            onOpenTrackerApp = onOpenTrackerApp
                        )
                    }
                }

                // 4. Privacy Lock & Google Drive / Offline Backup
                if (showPrivacyBackup) {
                    item(key = "privacy_lock_settings_card") {
                        PrivacyLockSettingsCard(
                            prefs = backupPrefs,
                            onSaveNewPin = onSavePrivacyPin,
                            onToggleLockEnabled = onTogglePrivacyLock,
                            onToggleBiometric = onToggleBiometricUnlock,
                            onToggleHideInRecents = onToggleHideInRecents,
                            onToggleHideWidgetsWhenLocked = onToggleHideWidgetsWhenLocked,
                            onSetAutoLockDelay = onSetAutoLockDelay,
                            onRemovePin = onRemovePrivacyLock
                        )
                    }

                    item(key = "backup_settings_card") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (backupPrefs.isGoogleConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = if (backupPrefs.isGoogleConnected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Google Drive Backup", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            text = if (backupPrefs.isGoogleConnected) {
                                                "${backupPrefs.connectedEmail} • ${formatSettingsBackupTime(backupPrefs.lastBackupEpochMs)}"
                                            } else {
                                                "Saved locally on this device only"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (!backupPrefs.isGoogleConnected) {
                                    Text(
                                        text = "Optionally sign in with Google to back up and restore your journal in your private Google Drive app folder.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = onConnectGoogleDrive,
                                        enabled = !driveUiState.isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("settings_connect_drive_button")
                                    ) {
                                        if (driveUiState.isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(driveUiState.statusText ?: "Connecting…")
                                        } else {
                                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Sign in & Back Up to Google Drive")
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = onBackupToDriveNow,
                                            enabled = !driveUiState.isBusy,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("backup_now_button")
                                        ) {
                                            if (driveUiState.isBusy) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Back Up Now")
                                            }
                                        }

                                        FilledTonalButton(
                                            onClick = { showConfirmRestoreDialog = true },
                                            enabled = !driveUiState.isBusy,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("restore_drive_button")
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Restore")
                                        }
                                    }

                                    if (driveUiState.needsReauth) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Drive auto-backup paused after app restart. Tap 'Back Up Now' once to renew background authorization.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    SettingsSwitchRow(
                                        title = "Auto-backup after saving",
                                        subtitle = "Refresh your private Drive snapshot when pages are saved",
                                        checked = backupPrefs.autoBackupEnabled,
                                        onCheckedChange = onToggleAutoBackup,
                                        testTag = "auto_backup_switch"
                                    )

                                    OutlinedButton(
                                        onClick = onDisconnectGoogleDrive,
                                        enabled = !driveUiState.isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("disconnect_drive_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Disconnect Google Account")
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Text("Encrypted Offline Backup (with Photos & Voice Memos)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Exports validate against corruption, bundle media up to 64 MB, support AES-256 encryption, and save a pre-restore safety copy before importing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onExportLocalFile,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("export_json_button")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export Backup")
                                    }
                                    OutlinedButton(
                                        onClick = onImportLocalFile,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("import_json_button")
                                    ) {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Import JSON")
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "settings_bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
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

    if (showCustomMoodDialog) {
        CustomMoodEditorDialog(
            onDismiss = { showCustomMoodDialog = false },
            onSave = { option ->
                onAddCustomMood(option)
                showCustomMoodDialog = false
            }
        )
    }

    if (showTemplatesSheet) {
        LifeScoreTemplatesSheet(
            allTemplates = backupPrefs.resolvedAllTemplates(),
            activeTemplateId = backupPrefs.activeLifeScoreTemplateId,
            allMoods = backupPrefs.resolvedAllMoods(),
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

    if (showConfirmRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmRestoreDialog = false },
            title = { Text("Restore from Google Drive?") },
            text = {
                Text("Restoring replaces the journal pages, goals, habits, and medicines on this device with your saved Google Drive snapshot.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmRestoreDialog = false
                        onRestoreFromDrive()
                    }
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmRestoreDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun formatSettingsBackupTime(epochMs: Long): String {
    if (epochMs <= 0L) return "Not backed up yet"
    val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    return "Backed up ${fmt.format(Date(epochMs))}"
}
