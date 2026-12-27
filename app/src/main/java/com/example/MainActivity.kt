package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.WelcomeBackupScreen
import com.example.data.AppFontStyle
import com.example.data.AppThemeMode
import com.example.data.AppThemePreset
import com.example.data.AppWallpaperPreset
import com.example.data.DashboardMetric
import com.example.data.DashboardPeriod
import com.example.data.DateUtils
import com.example.data.LifeTrackerRepository
import com.example.data.PlaceCategory
import com.example.data.TipActionType
import com.example.data.YearlyMatrixMetric
import com.example.data.backup.BackupCrypto
import com.example.data.backup.BackupPreviewSummary
import com.example.data.backup.GoogleDriveBackupManager
import com.example.data.backup.findActivity
import com.example.data.environment.EnvironmentContextService
import com.example.data.health.HealthConnectAvailability
import com.example.data.health.HealthConnectManager
import com.example.data.local.BackupPreferencesStore
import com.example.data.local.DayleafDatabase
import com.example.data.screen.ScreenTimeManager
import com.example.data.sync.DayleafBackgroundSyncScheduler
import com.example.notifications.DayleafReminderScheduler
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.ConfirmRestoreBackupDialog
import com.example.ui.components.DayleafWallpaperBackdrop
import com.example.ui.components.DecryptBackupDialog
import com.example.ui.components.ExportBackupOptionsDialog
import com.example.ui.components.HealthConnectGuideDialog
import com.example.ui.components.PrivacyLockGate
import com.example.ui.components.QuickAddBottomSheet
import com.example.ui.components.WelcomeSplashOverlay
import com.example.data.challenges.ChallengeCategory
import com.example.ui.screens.AppTutorialOverlay
import com.example.ui.screens.CalendarArchiveScreen
import com.example.ui.screens.DailyLanguagesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DiaryStudioMode
import com.example.ui.screens.DiaryStudioOverlay
import com.example.ui.screens.ExploreHubScreen
import com.example.ui.screens.FriendCircleScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.GuidedCheckInOverlay
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.HomeQuickActionId
import com.example.ui.screens.LifeHubSection
import com.example.ui.screens.LifeListsScreen
import com.example.ui.screens.LifeSpaceModule
import com.example.ui.screens.LifeSpacesScreen
import com.example.ui.screens.MonthlyComparisonScreen
import com.example.ui.screens.NutritionJournalScreen
import com.example.ui.screens.PersonalChallengesScreen
import com.example.ui.screens.ProfileHubScreen
import com.example.ui.screens.ScrapbookEditorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSection
import com.example.ui.screens.SubscriptionsAndReceiptsScreen
import com.example.ui.screens.TodayJournalScreen
import com.example.ui.screens.YearbookScreen
import com.example.ui.screens.YearlyMatrixScreen
import com.example.ui.theme.DayleafTheme
import com.example.ui.theme.LocalHasWallpaper
import com.example.viewmodel.DayleafEcosystemViewModel
import com.example.viewmodel.DrivePendingAction
import com.example.viewmodel.HealthConnectGuideMode
import com.example.viewmodel.LifeTrackerViewModel
import com.example.widget.DayleafWidgetRefresher
import kotlinx.coroutines.flow.first
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : FragmentActivity() {
    private val _widgetLaunchIntent = MutableStateFlow<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _widgetLaunchIntent.value = intent
        enableEdgeToEdge()
        setContent {
            DayleafAppRoot(
                widgetLaunchIntent = _widgetLaunchIntent.asStateFlow(),
                onConsumedWidgetIntent = { _widgetLaunchIntent.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        _widgetLaunchIntent.value = intent
    }
}

private enum class DayleafTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Today", Icons.Rounded.Home, Icons.Outlined.Home),
    JOURNAL("journal", "Memories", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
    EXPLORE("explore", "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    INSIGHTS("insights", "Insights", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    PROFILE("profile", "You", Icons.Rounded.Person, Icons.Outlined.Person)
}

private enum class JournalSubTab(val label: String) {
    TODAY("Today"),
    SCRAPBOOK("Scrapbook"),
    ARCHIVE("Archive")
}

private enum class InsightsSubTab(val label: String) {
    ANALYTICS("Analytics"),
    COMPARISONS("Compare"),
    YEARBOOK("Yearbook")
}

private enum class ExploreOverlayModule {
    NONE,
    LANGUAGES,
    NUTRITION,
    CHALLENGES,
    SCRAPBOOK,
    SUBSCRIPTIONS,
    FRIENDS,
    SPACES,
    LISTS
}

private enum class DictationTarget {
    NONE,
    DIARY,
    REFLECTION
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayleafAppRoot(
    widgetLaunchIntent: StateFlow<Intent?> = MutableStateFlow(null),
    onConsumedWidgetIntent: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: LifeTrackerViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = DayleafDatabase.getInstance(app)
                LifeTrackerViewModel(
                    repository = LifeTrackerRepository(db.dayleafDao()),
                    preferencesStore = BackupPreferencesStore(app),
                    driveManager = GoogleDriveBackupManager(app),
                    healthManager = HealthConnectManager(app),
                    environmentService = EnvironmentContextService(app),
                    onRefreshWidgets = { DayleafWidgetRefresher.refreshAll(app) }
                )
            }
        }
    )

    val ecosystemViewModel: DayleafEcosystemViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                DayleafEcosystemViewModel(DayleafDatabase.getInstance(app).dayleafDao())
            }
        }
    )

    val prefsStore = remember(context) { BackupPreferencesStore(context.applicationContext) }
    val scrapbookState by ecosystemViewModel.scrapbookState.collectAsStateWithLifecycle()
    val languagesState by ecosystemViewModel.languagesState.collectAsStateWithLifecycle()
    val nutritionState by ecosystemViewModel.nutritionState.collectAsStateWithLifecycle()
    val challengesState by ecosystemViewModel.challengesState.collectAsStateWithLifecycle()
    val yearbookCustomization by ecosystemViewModel.yearbookCustomization.collectAsStateWithLifecycle()
    val recentSearches by ecosystemViewModel.recentSearches.collectAsStateWithLifecycle()
    val subscriptionsState by ecosystemViewModel.subscriptionsState.collectAsStateWithLifecycle()
    val friendCircleState by ecosystemViewModel.friendCircleState.collectAsStateWithLifecycle()

    val prefsLoaded by viewModel.prefsLoaded.collectAsStateWithLifecycle()
    val backupPrefs by viewModel.backupPrefs.collectAsStateWithLifecycle()
    val driveUiState by viewModel.driveUiState.collectAsStateWithLifecycle()
    val healthStatus by viewModel.healthStatus.collectAsStateWithLifecycle()
    val healthGuideMode by viewModel.healthGuideMode.collectAsStateWithLifecycle()
    val environmentUiState by viewModel.environmentUiState.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val selectedDateCycleStatus by viewModel.selectedDateCycleStatus.collectAsStateWithLifecycle()
    val draftEntry by viewModel.draftEntry.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val entries by viewModel.entriesState.collectAsStateWithLifecycle()
    val goals by viewModel.goalsState.collectAsStateWithLifecycle()
    val activeGoals by viewModel.activeGoalsForSelectedDate.collectAsStateWithLifecycle()
    val habits by viewModel.habitsState.collectAsStateWithLifecycle()
    val medicines by viewModel.medicinesState.collectAsStateWithLifecycle()
    val dueMedicines by viewModel.dueMedicinesForSelectedDate.collectAsStateWithLifecycle()
    val dashboardFilter by viewModel.dashboardFilter.collectAsStateWithLifecycle()
    val dashboardAnalytics by viewModel.dashboardAnalytics.collectAsStateWithLifecycle()
    val lifeListItems by viewModel.lifeListItemsState.collectAsStateWithLifecycle()
    val celebrations by viewModel.celebrationsState.collectAsStateWithLifecycle()
    val upcomingCelebrations by viewModel.upcomingCelebrationsState.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEventsForSelectedDate.collectAsStateWithLifecycle()
    val hasCalendarPermission by viewModel.hasCalendarPermission.collectAsStateWithLifecycle()
    val confettiNonce by viewModel.confettiNonce.collectAsStateWithLifecycle()
    val voiceRecorderState by viewModel.voiceRecorderState.collectAsStateWithLifecycle()
    val voicePlaybackState by viewModel.voicePlaybackState.collectAsStateWithLifecycle()
    val screenTimeSummary by viewModel.screenTimeSummary.collectAsStateWithLifecycle()
    val financeAccounts by viewModel.financeAccountsState.collectAsStateWithLifecycle()
    val autoVisitStatus by viewModel.autoVisitStatus.collectAsStateWithLifecycle()
    val isLiveSyncing by viewModel.isLiveSyncing.collectAsStateWithLifecycle()
    val lifeExtensions by viewModel.lifeExtensionsState.collectAsStateWithLifecycle()
    val undoEvent by viewModel.undoEvent.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var lifeHubInitialSection by remember { mutableStateOf(LifeHubSection.LISTS) }
    var spacesInitialModule by remember { mutableStateOf(LifeSpaceModule.FOCUS) }
    var showQuickAddSheet by remember { mutableStateOf(false) }

    // Backup export / encrypted import / safety-confirm dialog state
    var showExportBackupDialog by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedImportRaw by remember { mutableStateOf<String?>(null) }
    var decryptBackupError by remember { mutableStateOf<String?>(null) }
    var pendingRestorePreview by remember { mutableStateOf<Pair<String, BackupPreviewSummary>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDriveAuthorizationIntentResult(result.data)
    }

    val coarseLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.detectLocationAndRefreshWeather()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Location permission declined. You can search for your city manually anytime.")
            }
        }
    }

    var pendingPlaceCheckIn by remember { mutableStateOf<Triple<PlaceCategory, String, Int>?>(null) }
    val placeLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingPlaceCheckIn
        pendingPlaceCheckIn = null
        if (granted && pending != null) {
            viewModel.checkInCurrentLocationPlace(pending.first, pending.second, pending.third)
        } else if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Location permission declined. You can still log places manually.")
            }
        }
    }

    fun requestCurrentLocationCheckIn(category: PlaceCategory, customName: String, durationMinutes: Int) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.checkInCurrentLocationPlace(category, customName, durationMinutes)
        } else {
            pendingPlaceCheckIn = Triple(category, customName, durationMinutes)
            placeLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    val autoVisitLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setAutoDetectPlacesEnabled(context, true)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Location permission declined. Allow location to auto-detect real visits.")
            }
        }
    }

    fun handleToggleAutoDetectPlaces(enabled: Boolean) {
        if (!enabled) {
            viewModel.setAutoDetectPlacesEnabled(context, false)
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.setAutoDetectPlacesEnabled(context, true)
        } else {
            autoVisitLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    // Zero-permission Android Photo Picker for Journal Photo Memories
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachPhotoForCurrentDay(context, uri)
        }
    }

    // Zero-permission Android Photo Picker for Custom App Wallpaper
    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomWallpaper(context, uri)
        }
    }

    // Read-only Runtime Calendar Permission for Device Calendar Sync
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.refreshCalendarForSelectedDate(context, showFeedback = true)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Calendar permission declined. You can still add daily to-dos manually.")
            }
        }
    }

    fun requestOrRefreshCalendar() {
        if (hasCalendarPermission) {
            viewModel.refreshCalendarForSelectedDate(context, showFeedback = true)
        } else {
            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    LaunchedEffect(selectedDateKey) {
        viewModel.refreshCalendarForSelectedDate(context, showFeedback = false)
        viewModel.refreshScreenTimeStatus(context, autoFillIfEmpty = true)
    }

    // Speech-to-Text Dictation (On-device Android RecognizerIntent)
    var activeDictationTarget by remember { mutableStateOf(DictationTarget.NONE) }
    val speechDictationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val target = activeDictationTarget
        activeDictationTarget = DictationTarget.NONE
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty().trim()
            if (spoken.isNotBlank()) {
                when (target) {
                    DictationTarget.DIARY -> viewModel.appendDictatedTextToDiary(spoken)
                    DictationTarget.REFLECTION -> viewModel.appendDictatedTextToReflection(spoken)
                    DictationTarget.NONE -> Unit
                }
            }
        }
    }

    fun launchSpeechDictation(target: DictationTarget) {
        activeDictationTarget = target
        val promptText = if (target == DictationTarget.DIARY) {
            "Speak your diary thoughts…"
        } else {
            "Speak your evening reflection…"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, promptText)
        }
        val launched = runCatching {
            speechDictationLauncher.launch(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            activeDictationTarget = DictationTarget.NONE
            scope.launch {
                snackbarHostState.showSnackbar("Speech-to-text isn't available on this device. Try recording a Voice Memo instead.")
            }
        }
    }

    // Runtime RECORD_AUDIO permission for private Voice Memos
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceMemoRecording(context)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission declined. Allow Microphone in Settings to record voice memos.")
            }
        }
    }

    fun requestStartVoiceMemo() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startVoiceMemoRecording(context)
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openUsageAccessSettings() {
        val opened = ScreenTimeManager.openUsageAccessSettings(context)
        if (!opened) {
            scope.launch {
                snackbarHostState.showSnackbar("Open Android Settings → Apps → Special app access → Usage access and enable Dayleaf.")
            }
        }
    }

    // Android 13+ Runtime Notification Permission for Medicine & Habit Reminders
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingNotificationAction
        pendingNotificationAction = null
        if (granted) {
            action?.invoke()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Notifications permission declined. Allow notifications in Android Settings to use reminders.")
            }
        }
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !DayleafReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    var pendingSyncRecentAfterPermission by remember { mutableStateOf(true) }
    var lastHealthPermissionLaunchMs by remember { mutableLongStateOf(0L) }

    val healthPermissionContract = remember(viewModel.healthManager) {
        viewModel.healthManager.createPermissionContract() ?: NoOpHealthPermissionContract()
    }
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = healthPermissionContract
    ) { granted ->
        val elapsedMs = System.currentTimeMillis() - lastHealthPermissionLaunchMs
        viewModel.onHealthPermissionsResult(
            granted = granted,
            syncRecent = pendingSyncRecentAfterPermission,
            returnedImmediately = elapsedMs < 450L
        )
    }

    fun requestHealthConnectOrSync(syncRecent: Boolean, forcePermissionPrompt: Boolean = false) {
        scope.launch {
            val availability = viewModel.healthManager.getAvailability()
            viewModel.refreshHealthConnectStatus()
            when (availability) {
                HealthConnectAvailability.UNAVAILABLE -> {
                    snackbarHostState.showSnackbar("Health Connect requires Android 8.0+ on a supported device.")
                }
                HealthConnectAvailability.UPDATE_OR_INSTALL_REQUIRED -> {
                    viewModel.healthManager.openHealthConnectInstallPage(context)
                }
                HealthConnectAvailability.AVAILABLE -> {
                    val liveGranted = viewModel.healthManager.getGrantedPermissions()
                    val required = viewModel.healthManager.requiredPermissionsForRequest(includeBackground = true)
                    val dataOnlyGranted = liveGranted.any { it != HealthConnectManager.BACKGROUND_READ_PERMISSION }
                    val missingPermissions = required - liveGranted
                    if ((!dataOnlyGranted || (forcePermissionPrompt && missingPermissions.isNotEmpty())) &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                        required.isNotEmpty()
                    ) {
                        pendingSyncRecentAfterPermission = syncRecent
                        lastHealthPermissionLaunchMs = System.currentTimeMillis()
                        runCatching {
                            healthPermissionLauncher.launch(required)
                        }.onFailure {
                            val fallback = viewModel.healthManager.requiredPermissions
                            runCatching {
                                healthPermissionLauncher.launch(fallback)
                            }.onFailure {
                                viewModel.showHealthGuide(HealthConnectGuideMode.PERMISSIONS_NEEDED)
                            }
                        }
                    } else if (syncRecent) {
                        viewModel.syncHealthConnectRecentDays(14)
                    } else {
                        viewModel.syncHealthConnectForCurrentDate()
                    }
                }
            }
        }
    }

    fun requestHealthConnectBackgroundPermission() {
        scope.launch {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@launch
            val supported = viewModel.healthManager.isBackgroundReadSupported()
            if (!supported) {
                viewModel.healthManager.openAppHealthPermissions(context)
                return@launch
            }
            pendingSyncRecentAfterPermission = false
            lastHealthPermissionLaunchMs = System.currentTimeMillis()
            val launched = runCatching {
                healthPermissionLauncher.launch(setOf(HealthConnectManager.BACKGROUND_READ_PERMISSION))
                true
            }.getOrDefault(false)
            if (!launched) {
                viewModel.healthManager.openAppHealthPermissions(context)
            }
        }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val passphrase = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri != null) {
            scope.launch {
                val jsonRes = viewModel.exportLocalBackupJson(
                    context = context,
                    passphrase = passphrase
                )
                jsonRes.fold(
                    onSuccess = { (payload, mediaCount) ->
                        val wrote = withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openOutputStream(uri)?.use { stream ->
                                    stream.write(payload.toByteArray(Charsets.UTF_8))
                                }
                            }
                        }
                        if (wrote.isSuccess) {
                            val encNote = if (!passphrase.isNullOrBlank()) "encrypted " else ""
                            val mediaNote = if (mediaCount > 0) " with $mediaCount photo/audio files" else ""
                            snackbarHostState.showSnackbar("Saved ${encNote}backup$mediaNote.")
                        } else {
                            snackbarHostState.showSnackbar("Could not write backup file.")
                        }
                    },
                    onFailure = { err ->
                        snackbarHostState.showSnackbar(err.message ?: "Could not prepare backup data.")
                    }
                )
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val readRes = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }
                }
                val content = readRes.getOrNull()
                if (content.isNullOrBlank()) {
                    snackbarHostState.showSnackbar("Could not read selected backup file.")
                } else if (BackupCrypto.isEncryptedEnvelope(content)) {
                    decryptBackupError = null
                    pendingEncryptedImportRaw = content
                } else {
                    val inspected = viewModel.inspectLocalBackupFile(content)
                    inspected.fold(
                        onSuccess = { previewPair ->
                            pendingRestorePreview = previewPair
                        },
                        onFailure = { err ->
                            snackbarHostState.showSnackbar(err.message ?: "This file isn't a valid Dayleaf backup.")
                        }
                    )
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.authIntentRequests.collect { intentSenderRequest ->
            driveAuthLauncher.launch(intentSenderRequest)
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    LaunchedEffect(undoEvent) {
        val evt = undoEvent ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = evt.message,
            actionLabel = "Undo",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            evt.onUndo()
        }
        viewModel.clearUndoEvent()
    }

    var splashDismissed by rememberSaveable { mutableStateOf(false) }

    val activeWallpaperPreset = AppWallpaperPreset.fromRaw(backupPrefs.appWallpaperPreset)
    val hasActiveWallpaper = activeWallpaperPreset != AppWallpaperPreset.NONE &&
        (activeWallpaperPreset != AppWallpaperPreset.CUSTOM_PHOTO || backupPrefs.customWallpaperPath.isNotBlank())

    // Periodic foreground stay check while app is open and Auto-Add Real Visits is enabled
    LaunchedEffect(backupPrefs.autoDetectPlacesEnabled) {
        if (!backupPrefs.autoDetectPlacesEnabled) return@LaunchedEffect
        while (true) {
            viewModel.evaluateAutoPlaceVisit(context, userInitiated = false)
            delay(5L * 60L * 1000L) // check dwell every 5 minutes while app is open
        }
    }

    // Keep Android JobScheduler background sync registered with the user's chosen interval
    LaunchedEffect(prefsLoaded, backupPrefs.autoSyncIntervalMinutes) {
        if (!prefsLoaded) return@LaunchedEffect
        DayleafBackgroundSyncScheduler.syncSchedule(
            context = context,
            intervalMinutes = backupPrefs.autoSyncIntervalMinutes
        )
    }

    // Live foreground auto-sync loop for Health Connect, Usage Access (Screen Time), and Device Calendar
    LaunchedEffect(prefsLoaded, backupPrefs.autoSyncIntervalMinutes, backupPrefs.autoSyncCalendarToTodos) {
        if (!prefsLoaded) return@LaunchedEffect
        val intervalMinutes = backupPrefs.autoSyncIntervalMinutes
        if (intervalMinutes <= 0) return@LaunchedEffect
        while (true) {
            viewModel.syncAllIntegrationsNow(context, silent = true)
            delay(intervalMinutes * 60_000L)
        }
    }

    DayleafTheme(
        themeMode = AppThemeMode.fromRaw(backupPrefs.appThemeMode),
        themePreset = AppThemePreset.fromRaw(backupPrefs.appThemePreset),
        customAccentHex = backupPrefs.customThemeAccentHex,
        fontStyle = AppFontStyle.fromRaw(backupPrefs.appFontStyle),
        hasWallpaper = hasActiveWallpaper
    ) {
    if (!splashDismissed && (!prefsLoaded || backupPrefs.showWelcomeSplash)) {
        WelcomeSplashOverlay(
            displayName = profile.displayName.ifBlank { backupPrefs.connectedName.orEmpty() },
            isFirstVisit = prefsLoaded && !backupPrefs.onboardingCompleted,
            onFinished = { splashDismissed = true }
        )
        return@DayleafTheme
    }

    if (!prefsLoaded) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return@DayleafTheme
    }

    if (!backupPrefs.onboardingCompleted) {
        WelcomeBackupScreen(
            isConnectingDrive = driveUiState.isBusy,
            onContinueOnDevice = viewModel::skipSignInAndContinueOnDevice,
            onConnectGoogleDrive = {
                val activity = context.findActivity()
                if (activity != null) {
                    viewModel.requestDriveAction(activity, DrivePendingAction.CONNECT_AND_CHECK)
                }
            },
            onUpdateOnboardingProfile = viewModel::updateOnboardingProfile
        )
        return@DayleafTheme
    }

    if (!backupPrefs.tutorialCompleted) {
        AppTutorialOverlay(
            displayName = profile.displayName.ifBlank { backupPrefs.connectedName.orEmpty() },
            isReplay = false,
            onApplyStarterTrackers = viewModel::applyStarterTrackersAndFinishOnboarding,
            onFinish = viewModel::completeAppTutorial
        )
        return@DayleafTheme
    }

    var currentTab by rememberSaveable { mutableStateOf(DayleafTab.HOME) }
    var journalSubTab by rememberSaveable { mutableStateOf(JournalSubTab.TODAY) }
    var insightsSubTab by rememberSaveable { mutableStateOf(InsightsSubTab.ANALYTICS) }
    var activeExploreOverlay by rememberSaveable { mutableStateOf(ExploreOverlayModule.NONE) }
    var showGlobalSearch by rememberSaveable { mutableStateOf(false) }
    var showGuidedCheckIn by rememberSaveable { mutableStateOf(false) }
    var activeYearlyMetric by rememberSaveable { mutableStateOf<YearlyMatrixMetric?>(null) }
    var activeDiaryStudioMode by rememberSaveable { mutableStateOf<DiaryStudioMode?>(null) }
    var activeSettingsSection by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
    var showReplayTutorial by rememberSaveable { mutableStateOf(false) }

    // Privacy Lock session + Recent Apps FLAG_SECURE management
    var isUnlockedSession by rememberSaveable { mutableStateOf(false) }
    var lastBackgroundedMs by remember { mutableLongStateOf(0L) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Apply FLAG_SECURE to hide app preview in Recent Apps when Privacy Lock & Hide in Recents are enabled
    val shouldSecureWindow = backupPrefs.privacyLockEnabled &&
        backupPrefs.hasPinConfigured &&
        backupPrefs.hideInRecents
    LaunchedEffect(shouldSecureWindow) {
        val window = context.findActivity()?.window ?: return@LaunchedEffect
        if (shouldSecureWindow) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Re-lock session when returning from background after configured auto-lock delay
    DisposableEffect(
        lifecycleOwner,
        backupPrefs.privacyLockEnabled,
        backupPrefs.hasPinConfigured,
        backupPrefs.autoLockDelaySeconds,
        backupPrefs.autoSyncIntervalMinutes
    ) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastBackgroundedMs = System.currentTimeMillis()
                }
                Lifecycle.Event.ON_START -> {
                    if (backupPrefs.privacyLockEnabled && backupPrefs.hasPinConfigured && lastBackgroundedMs > 0L) {
                        val elapsed = System.currentTimeMillis() - lastBackgroundedMs
                        if (elapsed >= backupPrefs.autoLockDelaySeconds * 1000L) {
                            isUnlockedSession = false
                        }
                    }
                    DayleafWidgetRefresher.refreshAll(context)
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (backupPrefs.autoSyncIntervalMinutes > 0) {
                        viewModel.syncAllIntegrationsNow(context, silent = true)
                    } else {
                        viewModel.refreshHealthConnectStatus()
                        viewModel.refreshScreenTimeStatus(context, autoFillIfEmpty = true)
                    }
                    if (backupPrefs.autoDetectPlacesEnabled) {
                        viewModel.evaluateAutoPlaceVisit(context, userInitiated = false)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Handle Home Screen Widget & Actionable Notification deep-link intents
    val latestWidgetIntent by widgetLaunchIntent.collectAsStateWithLifecycle()
    LaunchedEffect(latestWidgetIntent) {
        val intent = latestWidgetIntent ?: return@LaunchedEffect
        val targetTab = intent.getStringExtra(DayleafWidgetRefresher.EXTRA_OPEN_TAB)
        val openDiary = intent.getBooleanExtra(DayleafWidgetRefresher.EXTRA_OPEN_DIARY, false)
        val deepLink = intent.getStringExtra(DayleafReminderScheduler.EXTRA_DEEP_LINK)
        if (targetTab == DayleafWidgetRefresher.TAB_DASHBOARD) {
            currentTab = DayleafTab.INSIGHTS
            activeYearlyMetric = null
            activeDiaryStudioMode = null
            activeExploreOverlay = ExploreOverlayModule.NONE
        } else if (targetTab == DayleafWidgetRefresher.TAB_JOURNAL) {
            currentTab = DayleafTab.JOURNAL
            journalSubTab = JournalSubTab.TODAY
        }
        if (openDiary || deepLink == DayleafReminderScheduler.DEEP_LINK_JOURNAL_WRITE) {
            viewModel.jumpToToday()
            currentTab = DayleafTab.JOURNAL
            journalSubTab = JournalSubTab.TODAY
            activeDiaryStudioMode = DiaryStudioMode.WRITE
        } else when (deepLink) {
            DayleafReminderScheduler.DEEP_LINK_JOURNAL_VOICE -> {
                viewModel.jumpToToday()
                currentTab = DayleafTab.JOURNAL
                journalSubTab = JournalSubTab.TODAY
                requestStartVoiceMemo()
            }
            DayleafReminderScheduler.DEEP_LINK_HYDRATION_CUSTOM -> {
                viewModel.jumpToToday()
                showQuickAddSheet = true
            }
            DayleafReminderScheduler.DEEP_LINK_LANGUAGES_LESSON,
            DayleafReminderScheduler.DEEP_LINK_LANGUAGES_REVIEW -> {
                activeExploreOverlay = ExploreOverlayModule.LANGUAGES
            }
            DayleafReminderScheduler.DEEP_LINK_NUTRITION_LOG -> {
                activeExploreOverlay = ExploreOverlayModule.NUTRITION
            }
        }
        if (targetTab != null || openDiary || deepLink != null) {
            onConsumedWidgetIntent()
        }
    }

    // Gate full app UI behind PrivacyLockGate when lock is enabled and session is locked
    val requiresPrivacyUnlock = backupPrefs.privacyLockEnabled &&
        backupPrefs.hasPinConfigured &&
        !isUnlockedSession
    if (requiresPrivacyUnlock) {
        PrivacyLockGate(
            biometricEnabled = backupPrefs.biometricEnabled,
            failedAttempts = backupPrefs.pinFailedAttempts,
            lockoutUntilEpochMs = backupPrefs.pinLockoutUntilEpochMs,
            onVerifyPin = viewModel::verifyPrivacyPin,
            onRecordPinAttempt = viewModel::recordPinAttemptResult,
            onUnlocked = { isUnlockedSession = true },
            onRecoveredViaDeviceLock = {
                viewModel.removePrivacyLock()
                isUnlockedSession = true
            }
        )
        return@DayleafTheme
    }

    if (showGlobalSearch) {
        BackHandler { showGlobalSearch = false }
        GlobalSearchScreen(
            recentSearches = recentSearches,
            entries = entries,
            habits = habits,
            goals = goals,
            lifeLists = lifeListItems,
            celebrations = celebrations,
            lifeExtensions = lifeExtensions,
            scrapbook = scrapbookState,
            nutrition = nutritionState,
            challenges = challengesState,
            languages = languagesState,
            currencySymbol = profile.currencySymbol.ifBlank { "₹" },
            onRecordSearchQuery = ecosystemViewModel::recordSearchQuery,
            onClearSearchHistory = ecosystemViewModel::clearSearchHistory,
            onOpenResult = { hit ->
                showGlobalSearch = false
                hit.dateKey?.let { viewModel.selectDate(it) }
                when (hit.targetRoute) {
                    "scrapbook" -> activeExploreOverlay = ExploreOverlayModule.SCRAPBOOK
                    "nutrition" -> activeExploreOverlay = ExploreOverlayModule.NUTRITION
                    "challenges" -> activeExploreOverlay = ExploreOverlayModule.CHALLENGES
                    "languages" -> activeExploreOverlay = ExploreOverlayModule.LANGUAGES
                    "spaces" -> activeExploreOverlay = ExploreOverlayModule.SPACES
                    "lists" -> activeExploreOverlay = ExploreOverlayModule.LISTS
                    "profile" -> currentTab = DayleafTab.PROFILE
                    else -> {
                        currentTab = DayleafTab.JOURNAL
                        journalSubTab = JournalSubTab.TODAY
                    }
                }
            },
            onBack = { showGlobalSearch = false }
        )
        return@DayleafTheme
    }

    if (activeExploreOverlay != ExploreOverlayModule.NONE) {
        BackHandler { activeExploreOverlay = ExploreOverlayModule.NONE }
        when (activeExploreOverlay) {
            ExploreOverlayModule.LANGUAGES -> DailyLanguagesScreen(
                state = languagesState,
                onSelectLanguage = ecosystemViewModel::setActiveLanguage,
                onAddEnrollment = { enrollment -> ecosystemViewModel.upsertLanguageEnrollment(enrollment) },
                onSetExplanationLanguage = ecosystemViewModel::setExplanationLanguage,
                onRecordVocabReview = { vocab, quality -> ecosystemViewModel.recordVocabReview(vocab, quality) },
                onCompleteLesson = { langCode, mins, correct, total, words ->
                    ecosystemViewModel.recordLanguageLesson(langCode, mins, correct, total, words)
                },
                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                onDismiss = { activeExploreOverlay = ExploreOverlayModule.NONE }
            )

            ExploreOverlayModule.NUTRITION -> {
                val todayKey = DateUtils.todayKey()
                val todayEntryForNut = if (selectedDateKey == todayKey) draftEntry
                else entries.firstOrNull { it.dateKey == todayKey } ?: draftEntry
                NutritionJournalScreen(
                    dateKey = selectedDateKey,
                    state = nutritionState,
                    todayWaterLiters = todayEntryForNut.waterGlasses * 0.25,
                    onAddWaterLiters = { liters ->
                        val glasses = (liters / 0.25).roundToLong().coerceAtLeast(1L)
                        viewModel.quickAddWaterWithUndo(glasses)
                        ecosystemViewModel.notifyCategoryActivity(ChallengeCategory.HYDRATION)
                    },
                    onLogMeal = ecosystemViewModel::logMeal,
                    onDeleteMealLog = ecosystemViewModel::deleteMealLog,
                    onSaveCustomFood = ecosystemViewModel::saveCustomFood,
                    onToggleFavoriteFood = ecosystemViewModel::toggleFavoriteFood,
                    onSaveMealTemplate = ecosystemViewModel::saveMealTemplate,
                    onSaveRecipe = ecosystemViewModel::saveRecipe,
                    onDeleteRecipe = ecosystemViewModel::deleteRecipe,
                    onUpdateTargets = ecosystemViewModel::updateNutritionTargets,
                    onBack = { activeExploreOverlay = ExploreOverlayModule.NONE }
                )
            }

            ExploreOverlayModule.CHALLENGES -> PersonalChallengesScreen(
                todayKey = DateUtils.todayKey(),
                state = challengesState,
                onCreateChallenge = ecosystemViewModel::createChallenge,
                onToggleCheckIn = ecosystemViewModel::toggleChallengeCheckIn,
                onUpdateStatus = ecosystemViewModel::updateChallengeStatus,
                onDeleteChallenge = ecosystemViewModel::deleteChallenge,
                onBack = { activeExploreOverlay = ExploreOverlayModule.NONE }
            )

            ExploreOverlayModule.SCRAPBOOK -> ScrapbookEditorScreen(
                dateKey = selectedDateKey,
                workspace = scrapbookState,
                dailyEntryForDate = draftEntry,
                onSavePage = ecosystemViewModel::upsertScrapbookPage,
                onDeletePage = ecosystemViewModel::deleteScrapbookPage,
                onDuplicatePage = ecosystemViewModel::duplicateScrapbookPage,
                onReorderDatePages = ecosystemViewModel::reorderScrapbookDatePages,
                onCreateCollection = ecosystemViewModel::addScrapbookCollection,
                onDeleteCollection = ecosystemViewModel::deleteScrapbookCollection,
                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                onDismiss = { activeExploreOverlay = ExploreOverlayModule.NONE }
            )

            ExploreOverlayModule.SPACES -> Scaffold(
                topBar = {
                    androidx.compose.material3.TopAppBar(
                        title = { Text("Life Spaces") },
                        navigationIcon = {
                            androidx.compose.material3.IconButton(onClick = { activeExploreOverlay = ExploreOverlayModule.NONE }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    )
                }
            ) { pad ->
                Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                    LifeSpacesScreen(
                        initialModule = spacesInitialModule,
                        bundle = lifeExtensions,
                        entries = entries,
                        profile = profile,
                        goals = goals,
                        habits = habits,
                        medicines = medicines,
                        seenHints = backupPrefs.resolvedSeenHints(),
                        gentleFeedbackEnabled = backupPrefs.gentleFeedbackEnabled,
                        onMarkHintSeen = viewModel::markFeatureHintSeen,
                        onSaveTimeCapsule = viewModel::saveTimeCapsule,
                        onOpenTimeCapsule = viewModel::markTimeCapsuleOpened,
                        onDeleteTimeCapsule = viewModel::deleteTimeCapsule,
                        onSavePerson = viewModel::savePersonContact,
                        onLogHangout = viewModel::logHangoutWithPerson,
                        onDeletePerson = viewModel::deletePersonContact,
                        onSaveTrip = viewModel::saveTripStory,
                        onDeleteTrip = viewModel::deleteTripStory,
                        onSaveRenewal = viewModel::saveRenewalDocument,
                        onDeleteRenewal = viewModel::deleteRenewalDocument,
                        onCompleteFocusSession = viewModel::completeFocusSession,
                        onOpenDateInJournal = { dateKey ->
                            activeExploreOverlay = ExploreOverlayModule.NONE
                            viewModel.selectDate(dateKey)
                            currentTab = DayleafTab.JOURNAL
                            journalSubTab = JournalSubTab.TODAY
                        },
                        onSaveGoal = viewModel::saveGoal,
                        onToggleGoalActive = viewModel::toggleGoalActive,
                        onDeleteGoal = viewModel::deleteGoal,
                        onLoadStarterGoals = viewModel::addStarterGoals,
                        onAddHabit = viewModel::addHabit,
                        onToggleHabitActive = viewModel::toggleHabitActive,
                        onDeleteHabit = viewModel::deleteHabit,
                        onLoadStarterHabits = viewModel::addStarterHabits,
                        onSaveMedicine = viewModel::saveMedicine,
                        onToggleMedicineActive = viewModel::toggleMedicineActive,
                        onDeleteMedicine = viewModel::deleteMedicine,
                        onLoadStarterMedicines = viewModel::addStarterMedicines,
                        onOpenSettings = {
                            activeExploreOverlay = ExploreOverlayModule.NONE
                            activeSettingsSection = SettingsSection.ALL
                        }
                    )
                }
            }

            ExploreOverlayModule.LISTS -> Scaffold(
                topBar = {
                    androidx.compose.material3.TopAppBar(
                        title = { Text("Life Lists & Celebrations") },
                        navigationIcon = {
                            androidx.compose.material3.IconButton(onClick = { activeExploreOverlay = ExploreOverlayModule.NONE }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    )
                }
            ) { pad ->
                Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                    LifeListsScreen(
                        items = lifeListItems,
                        celebrations = celebrations,
                        upcomingCelebrations = upcomingCelebrations,
                        initialSection = lifeHubInitialSection,
                        onSaveListItem = viewModel::saveLifeListItem,
                        onAdvanceListProgress = viewModel::advanceLifeListProgress,
                        onToggleListCompleted = viewModel::toggleLifeListCompleted,
                        onRateListItem = viewModel::rateLifeListItem,
                        onDeleteListItem = viewModel::deleteLifeListItem,
                        onLoadStarterItems = viewModel::loadStarterLifeListItems,
                        onSaveCelebration = viewModel::saveCelebration,
                        onToggleCelebrationAchieved = viewModel::toggleCelebrationAchieved,
                        onDeleteCelebration = viewModel::deleteCelebration,
                        onCelebrate = viewModel::triggerConfetti
                    )
                }
            }

            ExploreOverlayModule.SUBSCRIPTIONS -> SubscriptionsAndReceiptsScreen(
                todayKey = DateUtils.todayKey(),
                currencySymbol = profile.currencySymbol,
                profileMonthlyBudget = profile.monthlySpendingBudget,
                entries = entries,
                state = subscriptionsState,
                onSaveSubscription = ecosystemViewModel::upsertSubscription,
                onDeleteSubscription = ecosystemViewModel::deleteSubscription,
                onMarkSubscriptionPaid = { sub ->
                    val today = DateUtils.todayKey()
                    if (selectedDateKey != today) viewModel.selectDate(today)
                    viewModel.addExpenseForCurrentDay(sub.amount, sub.category, "${sub.name} (Recurring)")
                    ecosystemViewModel.markSubscriptionPaid(sub, today)
                    scope.launch { snackbarHostState.showSnackbar("Logged ${sub.name} & updated next renewal") }
                },
                onSetMonthlyBudget = { budget ->
                    ecosystemViewModel.setMonthlyBudgetOverride(budget)
                    scope.launch { snackbarHostState.showSnackbar("Monthly budget updated") }
                },
                onLogScannedExpense = { amount, category, note, dk ->
                    if (selectedDateKey != dk) viewModel.selectDate(dk)
                    viewModel.addExpenseForCurrentDay(amount, category, note)
                    scope.launch { snackbarHostState.showSnackbar("Logged scanned expense: $note") }
                },
                onBack = { activeExploreOverlay = ExploreOverlayModule.NONE }
            )

            ExploreOverlayModule.FRIENDS -> FriendCircleScreen(
                todayKey = DateUtils.todayKey(),
                profile = profile,
                entries = entries,
                habits = habits,
                challenges = challengesState,
                languages = languagesState,
                state = friendCircleState,
                onUpdateMyProfile = ecosystemViewModel::updateFriendCircleProfile,
                onUpsertFriend = ecosystemViewModel::upsertFriendSnapshot,
                onRemoveFriend = ecosystemViewModel::removeFriendSnapshot,
                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                onBack = { activeExploreOverlay = ExploreOverlayModule.NONE }
            )

            ExploreOverlayModule.NONE -> Unit
        }
        return@DayleafTheme
    }

    if (currentTab != DayleafTab.HOME &&
        !showGuidedCheckIn &&
        activeYearlyMetric == null &&
        activeDiaryStudioMode == null &&
        activeSettingsSection == null
    ) {
        BackHandler { currentTab = DayleafTab.HOME }
    }

    if (showReplayTutorial) {
        AppTutorialOverlay(
            displayName = profile.displayName.ifBlank { backupPrefs.connectedName.orEmpty() },
            isReplay = true,
            onFinish = { showReplayTutorial = false }
        )
        return@DayleafTheme
    }

    // Dedicated Settings Overlay (accessible from Journal, Dashboard, and Routines)
    val settingsSection = activeSettingsSection
    if (settingsSection != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            DayleafWallpaperBackdrop(
                preset = activeWallpaperPreset,
                customWallpaperPath = backupPrefs.customWallpaperPath,
                wallpaperOpacity = backupPrefs.wallpaperOpacity
            )
            SettingsScreen(
            initialSection = settingsSection,
            backupPrefs = backupPrefs,
            driveUiState = driveUiState,
            healthStatus = healthStatus,
            environmentUiState = environmentUiState,
            profile = profile,
            onDismiss = { activeSettingsSection = null },
            onToggleJournalWeatherStrip = viewModel::setJournalShowWeatherStrip,
            onToggleJournalGuidedCheckIn = viewModel::setJournalShowGuidedCheckIn,
            onToggleJournalReflectionTile = viewModel::setJournalShowReflectionTile,
            onToggleWelcomeSplash = viewModel::setShowWelcomeSplash,
            onMoveJournalTile = viewModel::moveJournalTile,
            onToggleJournalTileVisible = viewModel::setJournalTileVisible,
            onResetJournalTiles = viewModel::resetJournalTileCustomization,
            onSearchCity = viewModel::searchCitiesForWeather,
            onClearCitySearch = viewModel::clearCitySearchResults,
            onSelectCity = viewModel::selectWeatherCity,
            onUseDeviceLocation = {
                coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            },
            onSetDashboardDefaultPeriod = viewModel::setDashboardDefaultPeriod,
            onToggleDashboardWeatherCard = viewModel::setDashboardShowWeatherCard,
            onToggleDashboardLifeScore = viewModel::setDashboardShowLifeScore,
            onToggleDashboardWeeklyDigest = viewModel::setDashboardShowWeeklyDigest,
            onToggleDashboardActionableTips = viewModel::setDashboardShowActionableTips,
            onToggleDashboardSpendingSection = viewModel::setDashboardShowSpendingSection,
            onToggleDashboardDailyPrompt = viewModel::setDashboardShowDailyPrompt,
            onToggleMedicineReminders = { enabled ->
                if (enabled) {
                    runWithNotificationPermission { viewModel.setMedicineRemindersEnabled(context, true) }
                } else {
                    viewModel.setMedicineRemindersEnabled(context, false)
                }
            },
            onToggleHabitReminder = { enabled ->
                if (enabled) {
                    runWithNotificationPermission { viewModel.setHabitReminderEnabled(context, true) }
                } else {
                    viewModel.setHabitReminderEnabled(context, false)
                }
            },
            onSetMedicineReminderHour = { slot, hr ->
                viewModel.setMedicineReminderHour(context, slot, hr)
            },
            onSetHabitReminderHour = { hr ->
                viewModel.setHabitReminderHour(context, hr)
            },
            onSendTestReminder = {
                runWithNotificationPermission { viewModel.sendTestMedicineReminder(context) }
            },
            onSaveGoals = viewModel::saveUserGoals,
            hasCalendarPermission = hasCalendarPermission,
            onConnectCalendar = { requestOrRefreshCalendar() },
            screenTimeSummary = screenTimeSummary,
            onRequestScreenTimeAccess = { openUsageAccessSettings() },
            onSyncScreenTimeFromPhone = { viewModel.syncScreenTimeFromPhone(context, showFeedback = true) },
            isLiveSyncing = isLiveSyncing,
            onSetAutoSyncIntervalMinutes = { mins -> viewModel.setAutoSyncIntervalMinutes(context, mins) },
            onToggleAutoSyncCalendarToTodos = { enabled -> viewModel.setAutoSyncCalendarToTodos(context, enabled) },
            onSyncAllNow = { viewModel.syncAllIntegrationsNow(context, silent = false) },
            onRequestHealthBackgroundAccess = { requestHealthConnectBackgroundPermission() },
            onConnectHealthConnect = {
                requestHealthConnectOrSync(syncRecent = true, forcePermissionPrompt = true)
            },
            onSyncHealthRecent = { requestHealthConnectOrSync(syncRecent = true) },
            onOpenHealthSettings = {
                val opened = viewModel.healthManager.openHealthConnectSettings(context)
                if (!opened) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Open Android Settings → Health Connect to adjust permissions.")
                    }
                }
            },
            onInstallHealthConnect = {
                viewModel.healthManager.openHealthConnectInstallPage(context)
            },
            onOpenTrackerApp = { appName ->
                val opened = viewModel.healthManager.openTrackerApp(context, appName)
                if (!opened) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Open $appName and turn on Health Connect sync in its settings.")
                    }
                }
            },
            onSavePrivacyPin = { pin ->
                isUnlockedSession = true
                viewModel.setupPrivacyPin(pin)
            },
            onTogglePrivacyLock = { enabled ->
                if (enabled) isUnlockedSession = true
                viewModel.setPrivacyLockEnabled(enabled)
            },
            onToggleBiometricUnlock = viewModel::setBiometricUnlockEnabled,
            onToggleHideInRecents = viewModel::setHideInRecents,
            onToggleHideWidgetsWhenLocked = viewModel::setHideWidgetsWhenLocked,
            onSetAutoLockDelay = viewModel::setAutoLockDelaySeconds,
            onRemovePrivacyLock = {
                isUnlockedSession = true
                viewModel.removePrivacyLock()
            },
            onToggleGentleFeedback = viewModel::setGentleFeedbackEnabled,
            onConnectGoogleDrive = {
                context.findActivity()?.let { act ->
                    viewModel.requestDriveAction(act, DrivePendingAction.CONNECT_AND_CHECK)
                }
            },
            onBackupToDriveNow = {
                context.findActivity()?.let { act ->
                    viewModel.requestDriveAction(act, DrivePendingAction.BACKUP_NOW)
                }
            },
            onRestoreFromDrive = {
                context.findActivity()?.let { act ->
                    viewModel.requestDriveAction(act, DrivePendingAction.RESTORE_NOW)
                }
            },
            onToggleAutoBackup = viewModel::setAutoBackupEnabled,
            onDisconnectGoogleDrive = {
                viewModel.disconnectGoogleAccount(context.findActivity())
            },
            onExportLocalFile = {
                showExportBackupDialog = true
            },
            onImportLocalFile = {
                importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onAddCustomMood = viewModel::addCustomMood,
            onDeleteCustomMood = viewModel::deleteCustomMood,
            onApplyLifeScoreTemplate = viewModel::applyLifeScoreTemplate,
            onSaveCustomTemplate = viewModel::saveCustomLifeScoreTemplate,
            onDeleteCustomTemplate = viewModel::deleteCustomLifeScoreTemplate,
            onUpdateScoreWeights = viewModel::setLifeScoreWeights,
            onReplayTutorial = {
                activeSettingsSection = null
                showReplayTutorial = true
            },
            onSelectThemeMode = viewModel::setAppThemeMode,
            onSelectThemePreset = viewModel::setAppThemePreset,
            onSelectCustomThemeAccentHex = viewModel::setCustomThemeAccentHex,
            onSelectFontStyle = viewModel::setAppFontStyle,
            onSelectWallpaperPreset = viewModel::setAppWallpaperPreset,
            onPickCustomWallpaper = {
                wallpaperPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onClearCustomWallpaper = viewModel::clearCustomWallpaper,
            onChangeWallpaperOpacity = viewModel::setWallpaperOpacity
        )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            )
            BackupFlowDialogs(
                showExportBackupDialog = showExportBackupDialog,
                pendingEncryptedImportRaw = pendingEncryptedImportRaw,
                decryptBackupError = decryptBackupError,
                pendingRestorePreview = pendingRestorePreview,
                onDismissExport = { showExportBackupDialog = false },
                onConfirmExport = { passphrase ->
                    showExportBackupDialog = false
                    pendingExportPassphrase = passphrase
                    val suffix = if (!passphrase.isNullOrBlank()) "_encrypted" else ""
                    exportFileLauncher.launch("dayleaf_backup_${DateUtils.todayKey()}$suffix.json")
                },
                onDismissDecrypt = {
                    pendingEncryptedImportRaw = null
                    decryptBackupError = null
                },
                onSubmitPassphrase = { raw, passphrase ->
                    val inspected = viewModel.inspectLocalBackupFile(raw, passphrase)
                    inspected.fold(
                        onSuccess = { previewPair ->
                            pendingEncryptedImportRaw = null
                            decryptBackupError = null
                            pendingRestorePreview = previewPair
                        },
                        onFailure = { err ->
                            decryptBackupError = err.message ?: "Incorrect passphrase or corrupted backup."
                        }
                    )
                },
                onDismissRestore = { pendingRestorePreview = null },
                onConfirmRestore = { plainJson ->
                    pendingRestorePreview = null
                    viewModel.importLocalBackupJson(plainJson, context)
                }
            )
        }
        return@DayleafTheme
    }

    // Full-screen Yearly Matrix ("Year in Pixels") overlay opened from Dashboard metric cards
    val matrixMetric = activeYearlyMetric
    if (matrixMetric != null) {
        YearlyMatrixScreen(
            initialMetric = matrixMetric,
            entries = entries,
            goals = goals,
            habits = habits,
            profile = profile,
            onOpenDateInJournal = { dateKey ->
                activeYearlyMetric = null
                viewModel.selectDate(dateKey)
                currentTab = DayleafTab.JOURNAL
            },
            onDismiss = { activeYearlyMetric = null }
        )
        return@DayleafTheme
    }

    // Full-screen Distraction-Free Diary & S-Pen Ink Studio overlay
    val diaryMode = activeDiaryStudioMode
    if (diaryMode != null) {
        DiaryStudioOverlay(
            dateKey = selectedDateKey,
            diaryTitle = draftEntry.diaryTitle,
            diaryText = draftEntry.diaryText,
            diaryBgColorHex = draftEntry.diaryBgColorHex,
            diaryTextColorHex = draftEntry.diaryTextColorHex,
            inkStrokesJson = draftEntry.inkStrokesJson,
            initialMode = diaryMode,
            onTitleChange = { title -> viewModel.updateDraft { it.copy(diaryTitle = title.take(120)) } },
            onTextChange = { text -> viewModel.updateDraft { it.copy(diaryText = text.take(15000)) } },
            onUpdateDiaryColors = { bgHex, textHex ->
                viewModel.updateDraft { it.copy(diaryBgColorHex = bgHex, diaryTextColorHex = textHex) }
            },
            onInkJsonChange = { ink -> viewModel.updateDraft { it.copy(inkStrokesJson = ink) } },
            onDictateToDiary = { launchSpeechDictation(DictationTarget.DIARY) },
            onDone = {
                viewModel.saveCurrentDraftNow()
                activeDiaryStudioMode = null
            }
        )
        return@DayleafTheme
    }

    if (showGuidedCheckIn) {
        GuidedCheckInOverlay(
            dateKey = selectedDateKey,
            draft = draftEntry,
            profile = profile,
            activeGoals = activeGoals,
            habits = habits,
            medicines = medicines,
            onUpdateDraft = viewModel::updateDraft,
            onToggleGoal = viewModel::toggleGoalForCurrentDay,
            onAdjustGoal = viewModel::adjustGoalForCurrentDay,
            onToggleHabit = viewModel::toggleHabitForCurrentDay,
            onToggleMedicine = viewModel::toggleMedicineForCurrentDay,
            onToggleMoodTag = viewModel::toggleMoodTag,
            onAddExpense = viewModel::addExpenseForCurrentDay,
            onRemoveExpense = viewModel::removeExpenseForCurrentDay,
            onFinishAndSave = {
                viewModel.saveCurrentDraftNow()
                showGuidedCheckIn = false
            },
            onDismiss = { showGuidedCheckIn = false },
            allMoods = backupPrefs.resolvedAllMoods(),
            onSelectMoodOption = viewModel::selectMoodForCurrentDay
        )
        return@DayleafTheme
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        DayleafWallpaperBackdrop(
            preset = activeWallpaperPreset,
            customWallpaperPath = backupPrefs.customWallpaperPath,
            wallpaperOpacity = backupPrefs.wallpaperOpacity
        )

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = if (LocalHasWallpaper.current) Color.Transparent else MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { showQuickAddSheet = true },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null
                        )
                    },
                    text = { Text("Quick add") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                        defaultElevation = 3.dp,
                        pressedElevation = 5.dp
                    ),
                    modifier = Modifier.testTag("global_quick_add_fab")
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        DayleafTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        DayleafTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        DayleafTab.HOME -> {
                            val todayKey = DateUtils.todayKey()
                            val todayEntry = remember(todayKey, selectedDateKey, draftEntry, entries) {
                                if (selectedDateKey == todayKey) draftEntry
                                else entries.firstOrNull { it.dateKey == todayKey } ?: draftEntry
                            }
                            HomeDashboardScreen(
                                todayKey = todayKey,
                                profile = profile,
                                todayEntry = todayEntry,
                                entries = entries,
                                habits = habits,
                                dueMedicines = dueMedicines,
                                calendarEvents = calendarEvents,
                                backupPrefs = backupPrefs,
                                scrapbook = scrapbookState,
                                nutrition = nutritionState,
                                challenges = challengesState,
                                languages = languagesState,
                                subscriptions = subscriptionsState,
                                onOpenSearch = { showGlobalSearch = true },
                                onSaveHomeLayout = { orderCsv, hiddenCsv, compactCsv, quickCsv ->
                                    scope.launch {
                                        prefsStore.setHomeSectionOrderCsv(orderCsv)
                                        prefsStore.setHomeHiddenSectionsCsv(hiddenCsv)
                                        prefsStore.setHomeCompactSectionsCsv(compactCsv)
                                        prefsStore.setHomeQuickActionsCsv(quickCsv)
                                    }
                                },
                                onTriggerQuickAction = { action ->
                                    when (action) {
                                        HomeQuickActionId.WRITE_JOURNAL -> {
                                            viewModel.jumpToToday()
                                            currentTab = DayleafTab.JOURNAL
                                            journalSubTab = JournalSubTab.TODAY
                                            activeDiaryStudioMode = DiaryStudioMode.WRITE
                                        }
                                        HomeQuickActionId.SCRAPBOOK -> {
                                            viewModel.jumpToToday()
                                            activeExploreOverlay = ExploreOverlayModule.SCRAPBOOK
                                        }
                                        HomeQuickActionId.LOG_MOOD,
                                        HomeQuickActionId.ADD_EXPENSE -> {
                                            viewModel.jumpToToday()
                                            showQuickAddSheet = true
                                        }
                                        HomeQuickActionId.LOG_MEAL -> {
                                            viewModel.jumpToToday()
                                            activeExploreOverlay = ExploreOverlayModule.NUTRITION
                                        }
                                        HomeQuickActionId.ADD_WATER -> {
                                            viewModel.quickAddWaterWithUndo(1L)
                                            ecosystemViewModel.notifyCategoryActivity(ChallengeCategory.HYDRATION)
                                        }
                                        HomeQuickActionId.COMPLETE_HABIT -> {
                                            viewModel.jumpToToday()
                                            currentTab = DayleafTab.JOURNAL
                                            journalSubTab = JournalSubTab.TODAY
                                        }
                                        HomeQuickActionId.LANGUAGE_LESSON -> {
                                            activeExploreOverlay = ExploreOverlayModule.LANGUAGES
                                        }
                                        HomeQuickActionId.CHALLENGES -> {
                                            activeExploreOverlay = ExploreOverlayModule.CHALLENGES
                                        }
                                        HomeQuickActionId.SCAN_RECEIPT -> {
                                            activeExploreOverlay = ExploreOverlayModule.SUBSCRIPTIONS
                                        }
                                        HomeQuickActionId.FRIENDS -> {
                                            activeExploreOverlay = ExploreOverlayModule.FRIENDS
                                        }
                                    }
                                },
                                onToggleHabit = { habitId ->
                                    if (selectedDateKey != todayKey) viewModel.jumpToToday()
                                    viewModel.toggleHabitForCurrentDay(habitId)
                                },
                                onToggleChallengeToday = { chId ->
                                    ecosystemViewModel.toggleChallengeCheckIn(chId, todayKey)
                                },
                                onOpenDateJournal = { dateKey ->
                                    viewModel.selectDate(dateKey)
                                    currentTab = DayleafTab.JOURNAL
                                    journalSubTab = JournalSubTab.TODAY
                                },
                                onOpenMonthlyComparison = {
                                    currentTab = DayleafTab.INSIGHTS
                                    insightsSubTab = InsightsSubTab.COMPARISONS
                                },
                                onOpenChallenges = {
                                    activeExploreOverlay = ExploreOverlayModule.CHALLENGES
                                },
                                onOpenSubscriptions = {
                                    activeExploreOverlay = ExploreOverlayModule.SUBSCRIPTIONS
                                }
                            )
                        }

                        DayleafTab.JOURNAL -> {
                            TabRow(selectedTabIndex = journalSubTab.ordinal) {
                                JournalSubTab.entries.forEach { sub ->
                                    Tab(
                                        selected = journalSubTab == sub,
                                        onClick = { journalSubTab = sub },
                                        text = { Text(sub.label) },
                                        modifier = Modifier.testTag("journal_sub_${sub.name.lowercase()}")
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (journalSubTab) {
                                    JournalSubTab.TODAY -> TodayJournalScreen(
                                        selectedDateKey = selectedDateKey,
                                        draft = draftEntry,
                                        profile = profile,
                                        backupPrefs = backupPrefs,
                                        activeGoals = activeGoals,
                                        habits = habits,
                                        dueMedicines = dueMedicines,
                                        allMedicines = medicines,
                                        saveStatus = saveStatus,
                                        environmentUiState = environmentUiState,
                                        healthStatus = healthStatus,
                                        cycleStatus = selectedDateCycleStatus,
                                        onShiftDate = viewModel::shiftSelectedDate,
                                        onJumpToToday = viewModel::jumpToToday,
                                        onUpdateDraft = viewModel::updateDraft,
                                        onToggleGoal = viewModel::toggleGoalForCurrentDay,
                                        onAdjustGoal = viewModel::adjustGoalForCurrentDay,
                                        onSaveGoal = viewModel::saveGoal,
                                        onToggleHabit = viewModel::toggleHabitForCurrentDay,
                                        onMarkAllHabits = viewModel::markAllHabitsForCurrentDay,
                                        onToggleMedicine = viewModel::toggleMedicineForCurrentDay,
                                        onMarkAllMedicines = viewModel::markAllMedicinesForCurrentDay,
                                        onSaveMedicine = viewModel::saveMedicine,
                                        onToggleMoodTag = viewModel::toggleMoodTag,
                                        onAddExpense = viewModel::addExpenseForCurrentDay,
                                        onRemoveExpense = viewModel::removeExpenseForCurrentDay,
                                        onRefreshWeather = { viewModel.refreshEnvironmentForCurrentDate(silent = false) },
                                        onSearchCity = viewModel::searchCitiesForWeather,
                                        onClearCitySearch = viewModel::clearCitySearchResults,
                                        onSelectCity = viewModel::selectWeatherCity,
                                        onUseDeviceLocation = {
                                            coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        },
                                        onSyncHealthToday = { requestHealthConnectOrSync(syncRecent = false) },
                                        onSetPeriodFlow = viewModel::setPeriodFlowForCurrentDay,
                                        onToggleCycleSymptom = viewModel::toggleCycleSymptom,
                                        onPickPhoto = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onRemovePhoto = { viewModel.removePhotoForCurrentDay(context) },
                                        onSaveNow = viewModel::saveCurrentDraftNow,
                                        onOpenGuidedCheckIn = { showGuidedCheckIn = true },
                                        onOpenSetupTab = {
                                            spacesInitialModule = LifeSpaceModule.ROUTINES
                                            activeExploreOverlay = ExploreOverlayModule.SPACES
                                        },
                                        onOpenDiaryStudio = { mode -> activeDiaryStudioMode = mode },
                                        onOpenSettings = { activeSettingsSection = SettingsSection.JOURNAL },
                                        calendarEvents = calendarEvents,
                                        hasCalendarPermission = hasCalendarPermission,
                                        onConnectCalendar = { requestOrRefreshCalendar() },
                                        onRefreshCalendar = { viewModel.refreshCalendarForSelectedDate(context, showFeedback = true) },
                                        onAddTodo = { title, time -> viewModel.addTodoForCurrentDay(title, time) },
                                        onToggleTodo = viewModel::toggleTodoForCurrentDay,
                                        onRemoveTodo = viewModel::removeTodoForCurrentDay,
                                        onImportCalendarEventAsTodo = viewModel::importCalendarEventToTodos,
                                        onImportAllCalendarEvents = viewModel::importAllCalendarEventsToTodos,
                                        onImportEventAsCelebration = viewModel::importCalendarEventAsCelebration,
                                        upcomingCelebrations = upcomingCelebrations,
                                        onCelebrate = viewModel::triggerConfetti,
                                        onOpenCelebrations = {
                                            lifeHubInitialSection = LifeHubSection.CELEBRATIONS
                                            activeExploreOverlay = ExploreOverlayModule.LISTS
                                        },
                                        allEntries = entries,
                                        onSelectDate = viewModel::selectDate,
                                        recorderState = voiceRecorderState,
                                        playbackState = voicePlaybackState,
                                        screenTimeSummary = screenTimeSummary,
                                        onDictateToDiary = { launchSpeechDictation(DictationTarget.DIARY) },
                                        onDictateToReflection = { launchSpeechDictation(DictationTarget.REFLECTION) },
                                        onStartVoiceMemo = { requestStartVoiceMemo() },
                                        onStopSaveVoiceMemo = viewModel::stopAndSaveVoiceMemo,
                                        onCancelVoiceMemo = viewModel::cancelVoiceMemoRecording,
                                        onTogglePlayVoiceMemo = { memo -> viewModel.toggleVoiceMemoPlayback(context, memo) },
                                        onDeleteVoiceMemo = { memo -> viewModel.deleteVoiceMemo(context, memo) },
                                        onRequestScreenTimeAccess = { openUsageAccessSettings() },
                                        onSyncScreenTimeFromPhone = { viewModel.syncScreenTimeFromPhone(context, showFeedback = true) },
                                        onSelectMoodOption = viewModel::selectMoodForCurrentDay,
                                        onAddCustomMood = viewModel::addCustomMood,
                                        onDeleteCustomMood = viewModel::deleteCustomMood,
                                        onApplyLifeScoreTemplate = viewModel::applyLifeScoreTemplate,
                                        onSaveCustomTemplate = viewModel::saveCustomLifeScoreTemplate,
                                        onDeleteCustomTemplate = viewModel::deleteCustomLifeScoreTemplate,
                                        onUpdateScoreWeights = viewModel::setLifeScoreWeights,
                                        financeAccounts = financeAccounts,
                                        onAddExpenseWithAccount = viewModel::addExpenseForCurrentDayWithAccount,
                                        onSaveFinanceAccount = viewModel::saveFinanceAccount,
                                        onDeleteFinanceAccount = viewModel::deleteFinanceAccount,
                                        onApplyParsedBankAlert = viewModel::applyParsedBankAlert,
                                        onCheckInCurrentLocationPlace = ::requestCurrentLocationCheckIn,
                                        onAddManualPlace = viewModel::addManualVisitedPlace,
                                        onRemoveVisitedPlace = viewModel::removeVisitedPlace,
                                        autoVisitStatus = autoVisitStatus,
                                        onToggleAutoDetectPlaces = ::handleToggleAutoDetectPlaces,
                                        onSetAutoDetectMinDwell = viewModel::setAutoDetectMinDwellMinutes,
                                        onScanAutoVisitNow = { viewModel.evaluateAutoPlaceVisit(context, userInitiated = true) }
                                    )

                                    JournalSubTab.SCRAPBOOK -> ScrapbookEditorScreen(
                                        dateKey = selectedDateKey,
                                        workspace = scrapbookState,
                                        dailyEntryForDate = draftEntry,
                                        onSavePage = ecosystemViewModel::upsertScrapbookPage,
                                        onDeletePage = ecosystemViewModel::deleteScrapbookPage,
                                        onDuplicatePage = ecosystemViewModel::duplicateScrapbookPage,
                                        onReorderDatePages = ecosystemViewModel::reorderScrapbookDatePages,
                                        onCreateCollection = ecosystemViewModel::addScrapbookCollection,
                                        onDeleteCollection = ecosystemViewModel::deleteScrapbookCollection,
                                        onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                        onDismiss = { journalSubTab = JournalSubTab.TODAY }
                                    )

                                    JournalSubTab.ARCHIVE -> CalendarArchiveScreen(
                                        entries = entries,
                                        profile = profile,
                                        onOpenDateInJournal = { dateKey ->
                                            viewModel.selectDate(dateKey)
                                            journalSubTab = JournalSubTab.TODAY
                                        },
                                        onDeleteEntry = viewModel::deleteEntry
                                    )
                                }
                            }
                        }

                        DayleafTab.EXPLORE -> ExploreHubScreen(
                            todayKey = DateUtils.todayKey(),
                            currencySymbol = profile.currencySymbol,
                            languagesState = languagesState,
                            nutritionState = nutritionState,
                            challengesState = challengesState,
                            scrapbookState = scrapbookState,
                            subscriptionsState = subscriptionsState,
                            friendCircleState = friendCircleState,
                            lifeListsCount = lifeListItems.size,
                            onOpenSearch = { showGlobalSearch = true },
                            onOpenLanguages = { activeExploreOverlay = ExploreOverlayModule.LANGUAGES },
                            onOpenNutrition = { activeExploreOverlay = ExploreOverlayModule.NUTRITION },
                            onOpenChallenges = { activeExploreOverlay = ExploreOverlayModule.CHALLENGES },
                            onOpenScrapbook = { activeExploreOverlay = ExploreOverlayModule.SCRAPBOOK },
                            onOpenSubscriptions = { activeExploreOverlay = ExploreOverlayModule.SUBSCRIPTIONS },
                            onOpenFriendCircle = { activeExploreOverlay = ExploreOverlayModule.FRIENDS },
                            onOpenLifeSpaces = { activeExploreOverlay = ExploreOverlayModule.SPACES },
                            onOpenLifeLists = { activeExploreOverlay = ExploreOverlayModule.LISTS }
                        )

                        DayleafTab.INSIGHTS -> {
                            TabRow(selectedTabIndex = insightsSubTab.ordinal) {
                                InsightsSubTab.entries.forEach { sub ->
                                    Tab(
                                        selected = insightsSubTab == sub,
                                        onClick = { insightsSubTab = sub },
                                        text = { Text(sub.label) },
                                        modifier = Modifier.testTag("insights_sub_${sub.name.lowercase()}")
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (insightsSubTab) {
                                    InsightsSubTab.ANALYTICS -> {
                                        val focusedDiaryDateKey = if (dashboardFilter.period == DashboardPeriod.DAY) {
                                            dashboardFilter.anchorDateKey
                                        } else {
                                            DateUtils.todayKey()
                                        }
                                        val focusedDiaryEntry = remember(focusedDiaryDateKey, selectedDateKey, draftEntry, entries) {
                                            if (selectedDateKey == focusedDiaryDateKey) draftEntry
                                            else entries.firstOrNull { it.dateKey == focusedDiaryDateKey }
                                        }
                                        DashboardScreen(
                                            filter = dashboardFilter,
                                            analytics = dashboardAnalytics,
                                            profile = profile,
                                            backupPrefs = backupPrefs,
                                            todayEnvironment = environmentUiState.latestTodayContext,
                                            onSelectPeriod = viewModel::setDashboardPeriod,
                                            onShiftPeriod = viewModel::shiftDashboardPeriod,
                                            onResetToCurrentPeriod = viewModel::resetDashboardToCurrentPeriod,
                                            onSetCustomRange = viewModel::setDashboardCustomRange,
                                            onSelectMetric = viewModel::setDashboardMetric,
                                            onOpenDateInJournal = { dateKey ->
                                                viewModel.selectDate(dateKey)
                                                currentTab = DayleafTab.JOURNAL
                                                journalSubTab = JournalSubTab.TODAY
                                            },
                                            onInspectMonth = viewModel::inspectDashboardMonth,
                                            onTipAction = { tip ->
                                                when (tip.actionType) {
                                                    TipActionType.OPEN_TODAY_JOURNAL -> {
                                                        viewModel.jumpToToday()
                                                        currentTab = DayleafTab.JOURNAL
                                                        journalSubTab = JournalSubTab.TODAY
                                                    }
                                                    TipActionType.OPEN_GUIDED_CHECKIN -> {
                                                        viewModel.jumpToToday()
                                                        showGuidedCheckIn = true
                                                    }
                                                    TipActionType.SYNC_HEALTH_CONNECT -> {
                                                        requestHealthConnectOrSync(syncRecent = true)
                                                    }
                                                    TipActionType.REFRESH_WEATHER -> {
                                                        if (backupPrefs.hasSavedLocation) {
                                                            viewModel.jumpToToday()
                                                            viewModel.refreshEnvironmentForCurrentDate(silent = false)
                                                        } else {
                                                            coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                                        }
                                                    }
                                                    TipActionType.ADD_SUGGESTED_GOAL -> {
                                                        tip.suggestedGoal?.let { viewModel.saveGoal(it) }
                                                    }
                                                    TipActionType.FOCUS_SPENDING_CHART -> {
                                                        viewModel.setDashboardMetric(DashboardMetric.SPENDING)
                                                    }
                                                    TipActionType.FOCUS_GOALS_CHART -> {
                                                        viewModel.setDashboardMetric(DashboardMetric.GOALS)
                                                    }
                                                }
                                            },
                                            onAnswerPersonalizedPrompt = { question ->
                                                viewModel.applyPersonalizedPromptToToday(question)
                                                currentTab = DayleafTab.JOURNAL
                                                journalSubTab = JournalSubTab.TODAY
                                            },
                                            onRefreshWeather = {
                                                if (backupPrefs.hasSavedLocation) {
                                                    viewModel.jumpToToday()
                                                    viewModel.refreshEnvironmentForCurrentDate(silent = false)
                                                } else {
                                                    activeSettingsSection = SettingsSection.JOURNAL
                                                }
                                            },
                                            onOpenYearlyMatrix = { metric -> activeYearlyMetric = metric },
                                            onOpenSettings = { activeSettingsSection = SettingsSection.DASHBOARD },
                                            upcomingCelebrations = upcomingCelebrations,
                                            onCelebrate = viewModel::triggerConfetti,
                                            onOpenCelebrations = {
                                                lifeHubInitialSection = LifeHubSection.CELEBRATIONS
                                                activeExploreOverlay = ExploreOverlayModule.LISTS
                                            },
                                            onUpdateScoreWeights = viewModel::setLifeScoreWeights,
                                            onApplyLifeScoreTemplate = viewModel::applyLifeScoreTemplate,
                                            onSaveCustomTemplate = viewModel::saveCustomLifeScoreTemplate,
                                            onDeleteCustomTemplate = viewModel::deleteCustomLifeScoreTemplate,
                                            focusedDiaryEntry = focusedDiaryEntry,
                                            playbackState = voicePlaybackState,
                                            onTogglePlayVoiceMemo = { memo -> viewModel.toggleVoiceMemoPlayback(context, memo) },
                                            financeAccounts = financeAccounts,
                                            onSaveFinanceAccount = viewModel::saveFinanceAccount,
                                            onDeleteFinanceAccount = viewModel::deleteFinanceAccount,
                                            onApplyParsedBankAlert = viewModel::applyParsedBankAlert,
                                            onMoveDashboardCard = viewModel::moveDashboardCard,
                                            onToggleDashboardCardPinned = viewModel::toggleDashboardCardPinned,
                                            onSetDashboardCardVisible = viewModel::setDashboardCardVisible,
                                            onResetDashboardCards = viewModel::resetDashboardCardCustomization,
                                            seenHints = backupPrefs.resolvedSeenHints(),
                                            onMarkHintSeen = viewModel::markFeatureHintSeen
                                        )
                                    }

                                    InsightsSubTab.COMPARISONS -> MonthlyComparisonScreen(
                                        entries = entries,
                                        nutritionState = nutritionState,
                                        challengesState = challengesState,
                                        languagesState = languagesState,
                                        currencySymbol = profile.currencySymbol.ifBlank { "₹" }
                                    )

                                    InsightsSubTab.YEARBOOK -> YearbookScreen(
                                        entries = entries,
                                        scrapbook = scrapbookState,
                                        nutrition = nutritionState,
                                        challenges = challengesState,
                                        languages = languagesState,
                                        customization = yearbookCustomization,
                                        currencySymbol = profile.currencySymbol.ifBlank { "₹" },
                                        onUpdateCustomization = ecosystemViewModel::updateYearbookCustomization
                                    )
                                }
                            }
                        }

                        DayleafTab.PROFILE -> ProfileHubScreen(
                            profile = profile,
                            backupPrefs = backupPrefs,
                            totalEntriesCount = entries.size,
                            onOpenSettingsSection = { sec -> activeSettingsSection = sec },
                            onToggleQuietHours = { en, s, e ->
                                scope.launch {
                                    prefsStore.setQuietHours(en, s, e)
                                    DayleafReminderScheduler.syncAll(context, prefsStore.preferencesFlow.first())
                                }
                            },
                            onToggleHydrationReminder = { en, h ->
                                val apply = {
                                    scope.launch {
                                        prefsStore.setHydrationReminder(en, h)
                                        DayleafReminderScheduler.syncAll(context, prefsStore.preferencesFlow.first())
                                    }
                                }
                                if (en) runWithNotificationPermission { apply() } else apply()
                            },
                            onToggleMoodReminder = { en, h ->
                                val apply = {
                                    scope.launch {
                                        prefsStore.setMoodReminder(en, h)
                                        DayleafReminderScheduler.syncAll(context, prefsStore.preferencesFlow.first())
                                    }
                                }
                                if (en) runWithNotificationPermission { apply() } else apply()
                            },
                            onToggleJournalReminder = { en, h ->
                                val apply = {
                                    scope.launch {
                                        prefsStore.setJournalReminder(en, h)
                                        DayleafReminderScheduler.syncAll(context, prefsStore.preferencesFlow.first())
                                    }
                                }
                                if (en) runWithNotificationPermission { apply() } else apply()
                            },
                            onToggleLanguageReminder = { en, h ->
                                val apply = {
                                    scope.launch {
                                        prefsStore.setLanguageReminder(en, h)
                                        DayleafReminderScheduler.syncAll(context, prefsStore.preferencesFlow.first())
                                    }
                                }
                                if (en) runWithNotificationPermission { apply() } else apply()
                            },
                            onToggleNutritionReminder = { en, h ->
                                val apply = {
                                    scope.launch {
                                        prefsStore.setNutritionReminder(en, h)
                                        DayleafReminderScheduler.syncAll(context, prefsStore.preferencesFlow.first())
                                    }
                                }
                                if (en) runWithNotificationPermission { apply() } else apply()
                            },
                            onToggleHideNotifDetailsWhenLocked = { hide ->
                                scope.launch { prefsStore.setHideNotificationDetailsWhenLocked(hide) }
                            }
                        )
                    }
                }
            }
        }

        // Global non-blocking celebratory confetti burst overlay
        ConfettiBurstOverlay(triggerNonce = confettiNonce)
    }

    if (healthGuideMode != HealthConnectGuideMode.NONE) {
        HealthConnectGuideDialog(
            mode = healthGuideMode,
            healthStatus = healthStatus,
            onRequestPermissions = {
                requestHealthConnectOrSync(syncRecent = true, forcePermissionPrompt = true)
            },
            onOpenAppPermissions = {
                val opened = viewModel.healthManager.openAppHealthPermissions(context)
                if (!opened) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Open Android Settings → Health Connect → App permissions → Dayleaf.")
                    }
                }
            },
            onOpenHealthConnectSettings = {
                val opened = viewModel.healthManager.openHealthConnectSettings(context)
                if (!opened) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Open Android Settings → Health Connect to link your fitness apps.")
                    }
                }
            },
            onOpenTrackerApp = { appName ->
                val opened = viewModel.healthManager.openTrackerApp(context, appName)
                if (!opened) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Open $appName and turn on Health Connect sync in its settings.")
                    }
                }
            },
            onDismiss = viewModel::dismissHealthGuide
        )
    }

    if (driveUiState.showRestorePromptAfterConnect) {
        AlertDialog(
            onDismissRequest = viewModel::dismissRestorePromptAfterConnect,
            title = { Text("Backup found in Google Drive") },
            text = {
                Text("We found an existing Dayleaf backup in your Google Drive account. Would you like to restore it onto this device or keep your current device journal?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissRestorePromptAfterConnect()
                        context.findActivity()?.let { act ->
                            viewModel.requestDriveAction(act, DrivePendingAction.RESTORE_NOW)
                        }
                    }
                ) {
                    Text("Restore from Drive")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRestorePromptAfterConnect) {
                    Text("Keep Device Data")
                }
            }
        )
    }

    if (showQuickAddSheet) {
        val todayKey = DateUtils.todayKey()
        val todayEntryForQuickAdd = if (selectedDateKey == todayKey) {
            draftEntry
        } else {
            entries.firstOrNull { it.dateKey == todayKey } ?: draftEntry
        }
        QuickAddBottomSheet(
            allMoods = backupPrefs.resolvedAllMoods(),
            selectedMoodLabel = todayEntryForQuickAdd.moodLabel,
            waterGlassesToday = todayEntryForQuickAdd.waterGlasses,
            waterGoal = profile.waterGoalGlasses,
            currencySymbol = profile.currencySymbol.ifBlank { "₹" },
            gentleFeedbackEnabled = backupPrefs.gentleFeedbackEnabled,
            onSelectMood = { mood ->
                if (selectedDateKey != todayKey) viewModel.jumpToToday()
                viewModel.selectMoodForCurrentDay(mood)
            },
            onAddWater = {
                viewModel.quickAddWaterWithUndo(1L)
            },
            onAddExpense = { amount, category, note ->
                if (selectedDateKey != todayKey) viewModel.jumpToToday()
                viewModel.addExpenseForCurrentDay(amount, category, note)
            },
            onAddQuickNote = { note ->
                viewModel.quickAppendDiaryNote(note)
            },
            onStartVoiceMemo = {
                if (selectedDateKey != todayKey) viewModel.jumpToToday()
                currentTab = DayleafTab.JOURNAL
                requestStartVoiceMemo()
            },
            onOpenFocusTimer = {
                spacesInitialModule = LifeSpaceModule.FOCUS
                activeExploreOverlay = ExploreOverlayModule.SPACES
            },
            onDismiss = { showQuickAddSheet = false }
        )
    }

    BackupFlowDialogs(
        showExportBackupDialog = showExportBackupDialog,
        pendingEncryptedImportRaw = pendingEncryptedImportRaw,
        decryptBackupError = decryptBackupError,
        pendingRestorePreview = pendingRestorePreview,
        onDismissExport = { showExportBackupDialog = false },
        onConfirmExport = { passphrase ->
            showExportBackupDialog = false
            pendingExportPassphrase = passphrase
            val suffix = if (!passphrase.isNullOrBlank()) "_encrypted" else ""
            exportFileLauncher.launch("dayleaf_backup_${DateUtils.todayKey()}$suffix.json")
        },
        onDismissDecrypt = {
            pendingEncryptedImportRaw = null
            decryptBackupError = null
        },
        onSubmitPassphrase = { raw, passphrase ->
            val inspected = viewModel.inspectLocalBackupFile(raw, passphrase)
            inspected.fold(
                onSuccess = { previewPair ->
                    pendingEncryptedImportRaw = null
                    decryptBackupError = null
                    pendingRestorePreview = previewPair
                },
                onFailure = { err ->
                    decryptBackupError = err.message ?: "Incorrect passphrase or corrupted backup."
                }
            )
        },
        onDismissRestore = { pendingRestorePreview = null },
        onConfirmRestore = { plainJson ->
            pendingRestorePreview = null
            viewModel.importLocalBackupJson(plainJson, context)
        }
    )
    }
}

@Composable
private fun BackupFlowDialogs(
    showExportBackupDialog: Boolean,
    pendingEncryptedImportRaw: String?,
    decryptBackupError: String?,
    pendingRestorePreview: Pair<String, BackupPreviewSummary>?,
    onDismissExport: () -> Unit,
    onConfirmExport: (String?) -> Unit,
    onDismissDecrypt: () -> Unit,
    onSubmitPassphrase: (String, String) -> Unit,
    onDismissRestore: () -> Unit,
    onConfirmRestore: (String) -> Unit
) {
    if (showExportBackupDialog) {
        ExportBackupOptionsDialog(
            onDismiss = onDismissExport,
            onConfirmExport = onConfirmExport
        )
    }

    if (pendingEncryptedImportRaw != null) {
        DecryptBackupDialog(
            errorText = decryptBackupError,
            onDismiss = onDismissDecrypt,
            onSubmitPassphrase = { passphrase -> onSubmitPassphrase(pendingEncryptedImportRaw, passphrase) }
        )
    }

    if (pendingRestorePreview != null) {
        ConfirmRestoreBackupDialog(
            summary = pendingRestorePreview.second,
            onDismiss = onDismissRestore,
            onConfirmRestore = { onConfirmRestore(pendingRestorePreview.first) }
        )
    }
}

private class NoOpHealthPermissionContract : ActivityResultContract<Set<String>, Set<String>>() {
    override fun createIntent(context: Context, input: Set<String>): Intent = Intent()
    override fun parseResult(resultCode: Int, intent: Intent?): Set<String> = emptySet()
}
