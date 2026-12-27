package com.example.viewmodel

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CelebrationCalendarHelper
import com.example.data.CelebrationMilestone
import com.example.data.CelebrationType
import com.example.data.DailyEntry
import com.example.data.DailyTodoItem
import com.example.data.DashboardAnalytics
import com.example.data.DashboardAnalyticsEngine
import com.example.data.DashboardFilterState
import com.example.data.DashboardMetric
import com.example.data.DashboardPeriod
import com.example.data.DateUtils
import com.example.data.AppFontStyle
import com.example.data.AppThemeMode
import com.example.data.AppThemePreset
import com.example.data.AppWallpaperPreset
import com.example.data.AppWallpaperStorage
import com.example.data.AutoVisitStatus
import com.example.data.ExpenseItem
import com.example.data.FinanceAccount
import com.example.data.FinanceAccountType
import com.example.data.GoalDayStatus
import com.example.data.GoalItem
import com.example.data.GoalScheduleEngine
import com.example.data.GoalTrackingType
import com.example.data.HabitCategory
import com.example.data.HabitItem
import com.example.data.JournalTileId
import com.example.data.LifeListItem
import com.example.data.LifeListStatus
import com.example.data.LifeScoreTemplate
import com.example.data.LifeScoreTemplateCatalog
import com.example.data.LifeTrackerRepository
import com.example.data.MedicineItem
import com.example.data.MedicineScheduleHelper
import com.example.data.MedicineTimeOfDay
import com.example.data.MemoryPhotoStorage
import com.example.data.MoodOption
import com.example.data.ParsedBankAlert
import com.example.data.PeriodFlow
import com.example.data.PlaceCategory
import com.example.data.ScoreMetricKey
import com.example.data.SpendingCategory
import com.example.data.TrackerCatalog
import com.example.data.UpcomingCelebration
import com.example.data.UserProfile
import com.example.data.VisitedPlaceItem
import com.example.data.VoiceMemoItem
import com.example.data.audio.VoiceMemoAudioManager
import com.example.data.audio.VoicePlaybackState
import com.example.data.audio.VoiceRecorderState
import com.example.data.backup.DriveBackupMetadata
import com.example.data.backup.GoogleDriveBackupManager
import com.example.data.calendar.CalendarEventItem
import com.example.data.calendar.DeviceCalendarManager
import com.example.data.environment.AstronomyCalculator
import com.example.data.environment.CitySearchResult
import com.example.data.environment.CycleStatusInfo
import com.example.data.environment.DayEnvironmentContext
import com.example.data.environment.EnvironmentContextService
import com.example.data.environment.SmartDwellAnchor
import com.example.data.environment.SmartPlaceVisitDetector
import com.example.data.environment.SmartVisitOutcome
import com.example.data.health.HealthConnectManager
import com.example.data.health.HealthConnectPermissionsRequiredException
import com.example.data.health.HealthConnectStatus
import com.example.data.health.HealthDaySnapshot
import com.example.data.local.BackupPreferences
import com.example.data.local.BackupPreferencesStore
import com.example.data.screen.ScreenTimeManager
import com.example.data.DashboardCardId
import com.example.data.FocusActivityType
import com.example.data.FocusSessionLog
import com.example.data.LifeExtensionsBundle
import com.example.data.PersonContactLog
import com.example.data.RenewalDocument
import com.example.data.TimeCapsuleLetter
import com.example.data.TripStory
import com.example.data.backup.BackupCrypto
import com.example.data.backup.BackupPreviewSummary
import com.example.data.screen.ScreenTimeSummary
import com.example.data.sync.DayleafAutoSyncEngine
import com.example.data.sync.DayleafBackgroundSyncScheduler
import com.example.notifications.DayleafReminderScheduler
import com.example.security.PrivacyLockManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class SaveStatus {
    IDLE,
    DIRTY,
    SAVING,
    SAVED,
    ERROR
}

enum class DrivePendingAction {
    CONNECT_AND_CHECK,
    BACKUP_NOW,
    RESTORE_NOW
}

enum class HealthConnectGuideMode {
    NONE,
    PERMISSIONS_NEEDED,
    NO_DATA_LINK_APPS
}

data class DriveBackupUiState(
    val isBusy: Boolean = false,
    val statusText: String? = null,
    val remoteBackupFound: DriveBackupMetadata? = null,
    val showRestorePromptAfterConnect: Boolean = false,
    val needsReauth: Boolean = false
)

data class UndoActionEvent(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val onUndo: () -> Unit
)

data class EnvironmentUiState(
    val isLoading: Boolean = false,
    val isSearchingCities: Boolean = false,
    val cityResults: List<CitySearchResult> = emptyList(),
    val latestTodayContext: DayEnvironmentContext? = null
)

class LifeTrackerViewModel(
    private val repository: LifeTrackerRepository,
    private val preferencesStore: BackupPreferencesStore,
    private val driveManager: GoogleDriveBackupManager,
    val healthManager: HealthConnectManager,
    private val environmentService: EnvironmentContextService,
    private val onRefreshWidgets: () -> Unit = {}
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(DateUtils.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _saveStatus = MutableStateFlow(SaveStatus.IDLE)
    val saveStatus: StateFlow<SaveStatus> = _saveStatus.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _undoEvent = MutableStateFlow<UndoActionEvent?>(null)
    val undoEvent: StateFlow<UndoActionEvent?> = _undoEvent.asStateFlow()

    private val _draftEntry = MutableStateFlow(DailyEntry.blankFor(DateUtils.todayKey()))
    val draftEntry: StateFlow<DailyEntry> = _draftEntry.asStateFlow()

    val lifeExtensionsState: StateFlow<LifeExtensionsBundle> = repository.observeLifeExtensions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), LifeExtensionsBundle())

    private val _driveUiState = MutableStateFlow(DriveBackupUiState())
    val driveUiState: StateFlow<DriveBackupUiState> = _driveUiState.asStateFlow()

    private val _autoVisitStatus = MutableStateFlow(AutoVisitStatus())
    val autoVisitStatus: StateFlow<AutoVisitStatus> = _autoVisitStatus.asStateFlow()

    private val _healthStatus = MutableStateFlow(
        HealthConnectStatus(
            availability = healthManager.getAvailability(),
            requiredPermissionCount = healthManager.requiredPermissions.size,
            installedTrackerApps = healthManager.detectInstalledTrackerApps()
        )
    )
    val healthStatus: StateFlow<HealthConnectStatus> = _healthStatus.asStateFlow()

    private val _healthGuideMode = MutableStateFlow(HealthConnectGuideMode.NONE)
    val healthGuideMode: StateFlow<HealthConnectGuideMode> = _healthGuideMode.asStateFlow()

    private val _environmentUiState = MutableStateFlow(EnvironmentUiState())
    val environmentUiState: StateFlow<EnvironmentUiState> = _environmentUiState.asStateFlow()

    private val _authIntentRequests = MutableSharedFlow<IntentSenderRequest>(extraBufferCapacity = 1)
    val authIntentRequests: SharedFlow<IntentSenderRequest> = _authIntentRequests.asSharedFlow()

    private val _dashboardFilter = MutableStateFlow(DashboardFilterState())
    val dashboardFilter: StateFlow<DashboardFilterState> = _dashboardFilter.asStateFlow()

    private val voiceMemoManager = VoiceMemoAudioManager(viewModelScope)
    val voiceRecorderState: StateFlow<VoiceRecorderState> = voiceMemoManager.recorderState
    val voicePlaybackState: StateFlow<VoicePlaybackState> = voiceMemoManager.playbackState

    private val _screenTimeSummary = MutableStateFlow(ScreenTimeSummary())
    val screenTimeSummary: StateFlow<ScreenTimeSummary> = _screenTimeSummary.asStateFlow()

    private var pendingDriveAction: DrivePendingAction = DrivePendingAction.CONNECT_AND_CHECK
    private var hasUnsavedDraft = false
    private var autoSaveJob: Job? = null

    val backupPrefs: StateFlow<BackupPreferences> = preferencesStore.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = BackupPreferences(onboardingCompleted = false)
        )

    private val _prefsLoaded = MutableStateFlow(false)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

    val profileState: StateFlow<UserProfile> = repository.observeUserProfile()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserProfile()
        )

    val entriesState: StateFlow<List<DailyEntry>> = repository.observeEntries()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val habitsState: StateFlow<List<HabitItem>> = repository.observeHabits()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val medicinesState: StateFlow<List<MedicineItem>> = repository.observeMedicines()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val goalsState: StateFlow<List<GoalItem>> = repository.observeGoals()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val lifeListItemsState: StateFlow<List<LifeListItem>> = repository.observeLifeListItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val celebrationsState: StateFlow<List<CelebrationMilestone>> = repository.observeCelebrations()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val upcomingCelebrationsState: StateFlow<List<UpcomingCelebration>> = celebrationsState
        .map { list -> CelebrationCalendarHelper.upcomingWithin(list, withinDays = 14) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val _calendarEventsForSelectedDate = MutableStateFlow<List<CalendarEventItem>>(emptyList())
    val calendarEventsForSelectedDate: StateFlow<List<CalendarEventItem>> = _calendarEventsForSelectedDate.asStateFlow()

    private val _hasCalendarPermission = MutableStateFlow(false)
    val hasCalendarPermission: StateFlow<Boolean> = _hasCalendarPermission.asStateFlow()

    private val _confettiNonce = MutableStateFlow(0)
    val confettiNonce: StateFlow<Int> = _confettiNonce.asStateFlow()

    val activeGoalsForSelectedDate: StateFlow<List<GoalDayStatus>> = combine(
        goalsState,
        selectedDateKey,
        draftEntry,
        entriesState
    ) { goals, dateKey, draft, entries ->
        GoalScheduleEngine.evaluateForDate(
            goals = goals,
            dateKey = dateKey,
            draftEntry = draft,
            allEntries = entries
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val dueMedicinesForSelectedDate: StateFlow<List<MedicineItem>> = combine(
        medicinesState,
        selectedDateKey
    ) { meds, dateKey ->
        meds.filter { MedicineScheduleHelper.isDueOnDate(it, dateKey) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val selectedDateCycleStatus: StateFlow<CycleStatusInfo?> = combine(
        selectedDateKey,
        draftEntry,
        entriesState,
        profileState
    ) { dateKey, draft, entries, profile ->
        if (!profile.isCycleTrackingActive) return@combine null
        val merged = entries.filterNot { it.dateKey == draft.dateKey } + draft
        AstronomyCalculator.estimateCycleStatus(
            dateKey = dateKey,
            allEntries = merged,
            averageCycleLength = profile.averageCycleLengthDays,
            averagePeriodLength = profile.averagePeriodLengthDays
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    val financeAccountsState: StateFlow<List<FinanceAccount>> = repository.observeFinanceAccounts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val dashboardAnalytics: StateFlow<DashboardAnalytics> = combine(
        dashboardFilter,
        entriesState,
        habitsState,
        medicinesState,
        goalsState,
        profileState,
        healthStatus,
        lifeListItemsState,
        celebrationsState,
        backupPrefs,
        financeAccountsState
    ) { values ->
        val filter = values[0] as DashboardFilterState
        @Suppress("UNCHECKED_CAST")
        val entries = values[1] as List<DailyEntry>
        @Suppress("UNCHECKED_CAST")
        val habits = values[2] as List<HabitItem>
        @Suppress("UNCHECKED_CAST")
        val meds = values[3] as List<MedicineItem>
        @Suppress("UNCHECKED_CAST")
        val goals = values[4] as List<GoalItem>
        val profile = values[5] as UserProfile
        val hcStatus = values[6] as HealthConnectStatus
        @Suppress("UNCHECKED_CAST")
        val lifeItems = values[7] as List<LifeListItem>
        @Suppress("UNCHECKED_CAST")
        val celebrations = values[8] as List<CelebrationMilestone>
        val prefs = values[9] as BackupPreferences
        @Suppress("UNCHECKED_CAST")
        val financeAccounts = values[10] as List<FinanceAccount>
        DashboardAnalyticsEngine.compute(
            filter = filter,
            entries = entries,
            activeHabits = habits.filter { it.active },
            activeMedicines = meds.filter { it.active },
            activeGoals = goals.filter { it.active },
            profile = profile,
            healthConnected = hcStatus.hasAnyPermission,
            lifeListItems = lifeItems,
            celebrations = celebrations,
            lifeScoreWeights = prefs.resolvedLifeScoreWeights(),
            financeAccounts = financeAccounts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DashboardAnalytics()
    )

    init {
        viewModelScope.launch {
            preferencesStore.preferencesFlow.collect { prefs ->
                val wasLoaded = _prefsLoaded.value
                _prefsLoaded.value = true
                if (!wasLoaded) {
                    val savedDefault = DashboardPeriod.entries.firstOrNull {
                        it.name.equals(prefs.dashboardDefaultPeriod, ignoreCase = true)
                    }
                    if (savedDefault != null && savedDefault != DashboardPeriod.CUSTOM) {
                        _dashboardFilter.value = _dashboardFilter.value.copy(period = savedDefault)
                    }
                    if (prefs.hasSavedLocation) {
                        refreshEnvironmentForCurrentDate(silent = true)
                    }
                }
            }
        }
        viewModelScope.launch {
            refreshHealthConnectStatus()
        }
        viewModelScope.launch {
            combine(selectedDateKey, entriesState) { dateKey, entries ->
                dateKey to entries
            }.collect { (dateKey, entries) ->
                val existing = entries.firstOrNull { it.dateKey == dateKey }
                if (!hasUnsavedDraft || _draftEntry.value.dateKey != dateKey) {
                    val base = existing ?: DailyEntry.blankFor(dateKey)
                    val moon = AstronomyCalculator.moonPhaseForDate(dateKey)
                    _draftEntry.value = if (base.moonPhaseName.isBlank()) {
                        base.copy(
                            moonPhaseName = moon.name,
                            moonIlluminationPercent = moon.illuminationPercent
                        )
                    } else base
                    hasUnsavedDraft = false
                    if (_saveStatus.value != SaveStatus.SAVED) {
                        _saveStatus.value = SaveStatus.IDLE
                    }
                }
            }
        }
    }

    // --- Interactive Dashboard Controls ---

    fun setDashboardPeriod(period: DashboardPeriod) {
        _dashboardFilter.value = _dashboardFilter.value.copy(period = period)
    }

    fun setDashboardMetric(metric: DashboardMetric) {
        _dashboardFilter.value = _dashboardFilter.value.copy(selectedMetric = metric)
    }

    fun shiftDashboardPeriod(delta: Int) {
        val current = _dashboardFilter.value
        val today = DateUtils.todayKey()
        val (todayYear, todayMonth) = DateUtils.yearMonthOf(today)

        _dashboardFilter.value = when (current.period) {
            DashboardPeriod.DAY -> {
                val next = DateUtils.shiftDateKey(current.anchorDateKey, delta)
                if (delta > 0 && DateUtils.isFutureDate(next)) current
                else current.copy(anchorDateKey = next)
            }

            DashboardPeriod.WEEK -> {
                val next = DateUtils.shiftDateKey(current.anchorDateKey, delta * 7)
                val clamped = if (next > today) today else next
                current.copy(anchorDateKey = clamped)
            }

            DashboardPeriod.MONTH -> {
                var yr = current.selectedYear
                var mo = current.selectedMonthZeroBased + delta
                while (mo < 0) {
                    mo += 12
                    yr -= 1
                }
                while (mo > 11) {
                    mo -= 12
                    yr += 1
                }
                if (yr > todayYear || (yr == todayYear && mo > todayMonth)) {
                    current.copy(selectedYear = todayYear, selectedMonthZeroBased = todayMonth)
                } else {
                    current.copy(selectedYear = yr, selectedMonthZeroBased = mo)
                }
            }

            DashboardPeriod.YEAR -> {
                val nextYr = (current.selectedYear + delta).coerceIn(2000, todayYear)
                current.copy(selectedYear = nextYr)
            }

            DashboardPeriod.CUSTOM -> current
        }
    }

    fun resetDashboardToCurrentPeriod() {
        val today = DateUtils.todayKey()
        val (todayYear, todayMonth) = DateUtils.yearMonthOf(today)
        _dashboardFilter.value = _dashboardFilter.value.copy(
            anchorDateKey = today,
            selectedYear = todayYear,
            selectedMonthZeroBased = todayMonth
        )
    }

    fun setDashboardCustomRange(startKey: String, endKey: String) {
        val (orderedStart, orderedEnd) = if (startKey <= endKey) startKey to endKey else endKey to startKey
        _dashboardFilter.value = _dashboardFilter.value.copy(
            period = DashboardPeriod.CUSTOM,
            customStartKey = orderedStart,
            customEndKey = orderedEnd
        )
    }

    fun inspectDashboardMonth(year: Int, monthZeroBased: Int) {
        _dashboardFilter.value = _dashboardFilter.value.copy(
            period = DashboardPeriod.MONTH,
            selectedYear = year,
            selectedMonthZeroBased = monthZeroBased.coerceIn(0, 11)
        )
    }

    // --- Health Connect (Samsung Health, Fitbit, Strava, Google Fit) ---

    fun showHealthGuide(mode: HealthConnectGuideMode) {
        _healthGuideMode.value = mode
    }

    fun dismissHealthGuide() {
        _healthGuideMode.value = HealthConnectGuideMode.NONE
    }

    fun refreshHealthConnectStatus() {
        viewModelScope.launch {
            val availability = healthManager.getAvailability()
            val granted = healthManager.getGrantedPermissions()
            val installed = healthManager.detectInstalledTrackerApps()
            val bgSupported = healthManager.isBackgroundReadSupported()
            _healthStatus.value = _healthStatus.value.copy(
                availability = availability,
                grantedPermissions = granted,
                requiredPermissionCount = healthManager.requiredPermissions.size,
                installedTrackerApps = installed,
                backgroundReadSupported = bgSupported
            )
        }
    }

    fun onHealthPermissionsResult(
        granted: Set<String>,
        syncRecent: Boolean = true,
        returnedImmediately: Boolean = false
    ) {
        viewModelScope.launch {
            val effectiveGranted = if (granted.isNotEmpty()) granted else healthManager.getGrantedPermissions()
            val bgSupported = healthManager.isBackgroundReadSupported()
            _healthStatus.value = _healthStatus.value.copy(
                availability = healthManager.getAvailability(),
                grantedPermissions = effectiveGranted,
                requiredPermissionCount = healthManager.requiredPermissions.size,
                installedTrackerApps = healthManager.detectInstalledTrackerApps(),
                backgroundReadSupported = bgSupported
            )
            val hasDataPerms = effectiveGranted.any { it != HealthConnectManager.BACKGROUND_READ_PERMISSION }
            if (hasDataPerms) {
                _healthGuideMode.value = HealthConnectGuideMode.NONE
                if (syncRecent) {
                    syncHealthConnectRecentDays(days = 14)
                } else {
                    syncHealthConnectForCurrentDate()
                }
            } else {
                _healthGuideMode.value = HealthConnectGuideMode.PERMISSIONS_NEEDED
                if (returnedImmediately) {
                    _actionMessage.value = "Android didn't show the permission popup. Tap 'Open Health Connect Permissions' to allow Dayleaf."
                }
            }
        }
    }

    fun syncHealthConnectForCurrentDate() {
        viewModelScope.launch {
            val dateKey = _selectedDateKey.value
            val liveGranted = healthManager.getGrantedPermissions()
            val bgSupported = healthManager.isBackgroundReadSupported()
            _healthStatus.value = _healthStatus.value.copy(
                availability = healthManager.getAvailability(),
                grantedPermissions = liveGranted,
                requiredPermissionCount = healthManager.requiredPermissions.size,
                installedTrackerApps = healthManager.detectInstalledTrackerApps(),
                backgroundReadSupported = bgSupported
            )
            if (liveGranted.none { it != HealthConnectManager.BACKGROUND_READ_PERMISSION }) {
                _healthGuideMode.value = HealthConnectGuideMode.PERMISSIONS_NEEDED
                return@launch
            }
            _healthStatus.value = _healthStatus.value.copy(isSyncing = true)
            val result = healthManager.readDaySnapshot(dateKey)
            result.fold(
                onSuccess = { snap ->
                    if (snap.hasAnyData()) {
                        val merged = mergeHealthSnapshotIntoEntry(_draftEntry.value, snap)
                        _draftEntry.value = merged
                        repository.saveDailyEntry(merged)
                        preferencesStore.setLastHealthSyncEpochMs(System.currentTimeMillis())
                        _healthStatus.value = _healthStatus.value.copy(
                            isSyncing = false,
                            lastSyncedSources = snap.sources
                        )
                        val srcLabel = snap.sources.joinToString(", ").ifBlank { "Health Connect" }
                        _actionMessage.value = "Synced ${DateUtils.formatShortDate(dateKey)} from $srcLabel."
                        onRefreshWidgets()
                        triggerSilentDriveAutoBackupIfReady()
                    } else {
                        _healthStatus.value = _healthStatus.value.copy(isSyncing = false)
                        _healthGuideMode.value = HealthConnectGuideMode.NO_DATA_LINK_APPS
                    }
                },
                onFailure = { err ->
                    _healthStatus.value = _healthStatus.value.copy(isSyncing = false)
                    if (err is HealthConnectPermissionsRequiredException) {
                        _healthGuideMode.value = HealthConnectGuideMode.PERMISSIONS_NEEDED
                    } else {
                        _actionMessage.value = err.localizedMessage ?: "Couldn't sync from Health Connect."
                    }
                }
            )
        }
    }

    fun syncHealthConnectRecentDays(days: Int = 14) {
        viewModelScope.launch {
            val liveGranted = healthManager.getGrantedPermissions()
            _healthStatus.value = _healthStatus.value.copy(
                availability = healthManager.getAvailability(),
                grantedPermissions = liveGranted,
                requiredPermissionCount = healthManager.requiredPermissions.size,
                installedTrackerApps = healthManager.detectInstalledTrackerApps()
            )
            if (liveGranted.isEmpty()) {
                _healthGuideMode.value = HealthConnectGuideMode.PERMISSIONS_NEEDED
                return@launch
            }
            _healthStatus.value = _healthStatus.value.copy(isSyncing = true)
            val result = healthManager.readRecentDays(days)
            result.fold(
                onSuccess = { snapshots ->
                    val existingByDate = entriesState.value.associateBy { it.dateKey }
                    val allSources = linkedSetOf<String>()
                    var updatedDays = 0
                    snapshots.forEach { snap ->
                        if (snap.hasAnyData()) {
                            val base = existingByDate[snap.dateKey] ?: DailyEntry.blankFor(snap.dateKey)
                            val merged = mergeHealthSnapshotIntoEntry(base, snap)
                            repository.saveDailyEntry(merged)
                            if (snap.dateKey == _selectedDateKey.value) {
                                _draftEntry.value = mergeHealthSnapshotIntoEntry(_draftEntry.value, snap)
                            }
                            allSources.addAll(snap.sources)
                            updatedDays++
                        }
                    }
                    preferencesStore.setLastHealthSyncEpochMs(System.currentTimeMillis())
                    _healthStatus.value = _healthStatus.value.copy(
                        isSyncing = false,
                        lastSyncedSources = allSources.toList()
                    )
                    if (updatedDays > 0) {
                        val srcLabel = allSources.joinToString(", ").ifBlank { "Health Connect" }
                        _actionMessage.value = "Synced $updatedDays day${if (updatedDays == 1) "" else "s"} from $srcLabel."
                        onRefreshWidgets()
                        triggerSilentDriveAutoBackupIfReady()
                    } else {
                        _healthGuideMode.value = HealthConnectGuideMode.NO_DATA_LINK_APPS
                    }
                },
                onFailure = { err ->
                    _healthStatus.value = _healthStatus.value.copy(isSyncing = false)
                    if (err is HealthConnectPermissionsRequiredException) {
                        _healthGuideMode.value = HealthConnectGuideMode.PERMISSIONS_NEEDED
                    } else {
                        _actionMessage.value = err.localizedMessage ?: "Health Connect sync failed."
                    }
                }
            )
        }
    }

    private fun mergeHealthSnapshotIntoEntry(entry: DailyEntry, snap: HealthDaySnapshot): DailyEntry =
        DayleafAutoSyncEngine.mergeHealthSnapshotIntoEntry(entry, snap)

    // --- Weather, Local Time, Sunrise/Sunset & Moon Phase ---

    fun searchCitiesForWeather(query: String) {
        viewModelScope.launch {
            if (query.trim().length < 2) {
                _environmentUiState.value = _environmentUiState.value.copy(
                    isSearchingCities = false,
                    cityResults = emptyList()
                )
                return@launch
            }
            _environmentUiState.value = _environmentUiState.value.copy(isSearchingCities = true)
            val res = environmentService.searchCities(query)
            res.fold(
                onSuccess = { list ->
                    _environmentUiState.value = _environmentUiState.value.copy(
                        isSearchingCities = false,
                        cityResults = list
                    )
                },
                onFailure = {
                    _environmentUiState.value = _environmentUiState.value.copy(
                        isSearchingCities = false,
                        cityResults = emptyList()
                    )
                }
            )
        }
    }

    fun clearCitySearchResults() {
        _environmentUiState.value = _environmentUiState.value.copy(cityResults = emptyList())
    }

    fun selectWeatherCity(city: CitySearchResult) {
        viewModelScope.launch {
            preferencesStore.setSavedLocation(city.displayName, city.latitude, city.longitude)
            _environmentUiState.value = _environmentUiState.value.copy(cityResults = emptyList())
            refreshEnvironmentForCurrentDate(
                silent = false,
                overrideLocation = Triple(city.displayName, city.latitude, city.longitude)
            )
        }
    }

    fun detectLocationAndRefreshWeather() {
        viewModelScope.launch {
            _environmentUiState.value = _environmentUiState.value.copy(isLoading = true)
            val locRes = environmentService.detectCoarseLocation()
            locRes.fold(
                onSuccess = { city ->
                    preferencesStore.setSavedLocation(city.displayName, city.latitude, city.longitude)
                    refreshEnvironmentForCurrentDate(
                        silent = false,
                        overrideLocation = Triple(city.displayName, city.latitude, city.longitude)
                    )
                },
                onFailure = { err ->
                    _environmentUiState.value = _environmentUiState.value.copy(isLoading = false)
                    _actionMessage.value = err.localizedMessage ?: "Couldn't read device location. Try picking your city by name."
                }
            )
        }
    }

    fun refreshEnvironmentForCurrentDate(
        silent: Boolean = false,
        overrideLocation: Triple<String, Double, Double>? = null
    ) {
        viewModelScope.launch {
            val prefs = backupPrefs.value
            val locName = overrideLocation?.first ?: prefs.savedLocationName
            val lat = overrideLocation?.second ?: prefs.savedLatitude
            val lon = overrideLocation?.third ?: prefs.savedLongitude
            val dateKey = _selectedDateKey.value
            val isToday = dateKey == DateUtils.todayKey()

            _environmentUiState.value = _environmentUiState.value.copy(isLoading = true)
            val ctx = environmentService.fetchEnvironmentForDate(
                dateKey = dateKey,
                locationName = locName,
                latitude = lat,
                longitude = lon,
                isToday = isToday
            )
            _environmentUiState.value = _environmentUiState.value.copy(
                isLoading = false,
                latestTodayContext = if (isToday) ctx else _environmentUiState.value.latestTodayContext
            )

            // Apply to draft entry (and persist if user already has content or explicitly refreshed)
            val updated = _draftEntry.value.copy(
                loggedTimeText = ctx.loggedTimeText,
                locationName = ctx.locationName.ifBlank { _draftEntry.value.locationName },
                weatherCondition = ctx.weatherCondition.ifBlank { _draftEntry.value.weatherCondition },
                weatherCode = if (ctx.weatherCode >= 0) ctx.weatherCode else _draftEntry.value.weatherCode,
                temperatureC = if (ctx.temperatureC > -100.0) ctx.temperatureC else _draftEntry.value.temperatureC,
                humidityPercent = if (ctx.humidityPercent >= 0) ctx.humidityPercent else _draftEntry.value.humidityPercent,
                precipitationChancePercent = if (ctx.precipitationChancePercent >= 0) ctx.precipitationChancePercent else _draftEntry.value.precipitationChancePercent,
                sunriseTime = ctx.sunriseTime.ifBlank { _draftEntry.value.sunriseTime },
                sunsetTime = ctx.sunsetTime.ifBlank { _draftEntry.value.sunsetTime },
                daylightMinutes = if (ctx.daylightMinutes > 0) ctx.daylightMinutes else _draftEntry.value.daylightMinutes,
                moonPhaseName = ctx.moonPhaseName,
                moonIlluminationPercent = ctx.moonIlluminationPercent
            )
            _draftEntry.value = updated
            if (!silent || updated.hasAnyContent()) {
                repository.saveDailyEntry(updated)
            }
            if (!silent) {
                _actionMessage.value = if (ctx.isLiveWeather) {
                    "Updated weather, sunrise/sunset & moon phase for ${ctx.locationName.ifBlank { "your area" }}."
                } else {
                    "Updated moon phase and local sky times."
                }
            }
        }
    }

    fun setPeriodFlowForCurrentDay(flow: PeriodFlow) {
        updateDraft { entry ->
            entry.copy(periodFlow = flow.name)
        }
    }

    fun toggleCycleSymptom(symptom: String) {
        updateDraft { entry ->
            val current = entry.cycleSymptoms
            val next = if (symptom in current) current - symptom else (current + symptom).take(10)
            entry.copy(cycleSymptoms = next)
        }
    }

    fun applyPersonalizedPromptToToday(question: String) {
        val today = DateUtils.todayKey()
        if (_selectedDateKey.value != today) {
            selectDate(today)
        }
        updateDraft { it.copy(promptQuestion = question.take(200)) }
    }

    // --- Optional Google Drive Backup & Local Export ---

    fun skipSignInAndContinueOnDevice() {
        viewModelScope.launch {
            preferencesStore.markOnboardingCompleted()
        }
    }

    fun requestDriveAction(activity: Activity, action: DrivePendingAction) {
        pendingDriveAction = action
        viewModelScope.launch {
            _driveUiState.value = _driveUiState.value.copy(
                isBusy = true,
                statusText = when (action) {
                    DrivePendingAction.CONNECT_AND_CHECK -> "Connecting to Google Drive…"
                    DrivePendingAction.BACKUP_NOW -> "Backing up to your Google Drive…"
                    DrivePendingAction.RESTORE_NOW -> "Checking Google Drive backup…"
                }
            )
            try {
                val result = driveManager.authorize(activity)
                if (result.hasResolution()) {
                    val pendingIntent = result.pendingIntent
                    if (pendingIntent != null) {
                        _authIntentRequests.emit(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    } else {
                        finishDriveError("Google sign-in consent could not be opened.")
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        completeAuthorizedDriveAction(token, action)
                    } else {
                        finishDriveError("No authorization token returned from Google.")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Google Drive authorization failed", e)
                finishDriveError(e.localizedMessage ?: "Couldn't authorize Google Drive right now.")
            }
        }
    }

    fun onDriveAuthorizationIntentResult(data: Intent?) {
        viewModelScope.launch {
            try {
                val authResult = driveManager.parseAuthorizationIntentResult(data)
                val token = authResult.accessToken
                if (token.isNullOrBlank()) {
                    _driveUiState.value = _driveUiState.value.copy(isBusy = false, statusText = null)
                    _actionMessage.value = "Google Drive sign-in was cancelled. Your journal stays saved on device."
                    return@launch
                }
                completeAuthorizedDriveAction(token, pendingDriveAction)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Google Drive authorization result failed", e)
                _driveUiState.value = _driveUiState.value.copy(isBusy = false, statusText = null)
                _actionMessage.value = "Sign-in did not complete. Your data remains safely on this device."
            }
        }
    }

    private suspend fun completeAuthorizedDriveAction(token: String, action: DrivePendingAction) {
        try {
            val userInfo = driveManager.fetchUserInfo(token)
            preferencesStore.setConnectedAccount(userInfo.email, userInfo.name)

            when (action) {
                DrivePendingAction.CONNECT_AND_CHECK -> {
                    val existingRemote = driveManager.findBackupMetadata(token)
                    val localEntriesCount = entriesState.value.count { it.hasAnyContent() }
                    if (existingRemote != null) {
                        _driveUiState.value = DriveBackupUiState(
                            isBusy = false,
                            statusText = null,
                            remoteBackupFound = existingRemote,
                            showRestorePromptAfterConnect = true
                        )
                        _actionMessage.value = "Connected ${userInfo.email}. Found an existing backup in your Google Drive."
                    } else if (localEntriesCount > 0) {
                        val json = repository.exportSnapshotJson().getOrThrow()
                        val uploaded = driveManager.uploadBackupJson(json, token)
                        val now = System.currentTimeMillis()
                        preferencesStore.setLastBackupEpochMs(now)
                        _driveUiState.value = DriveBackupUiState(
                            isBusy = false,
                            remoteBackupFound = uploaded
                        )
                        _actionMessage.value = "Connected ${userInfo.email} and backed up $localEntriesCount journal pages."
                    } else {
                        _driveUiState.value = DriveBackupUiState(isBusy = false)
                        _actionMessage.value = "Connected ${userInfo.email}. Future pages can back up to your Google Drive."
                    }
                }

                DrivePendingAction.BACKUP_NOW -> {
                    val json = repository.exportSnapshotJson().getOrThrow()
                    val uploaded = driveManager.uploadBackupJson(json, token)
                    val now = System.currentTimeMillis()
                    preferencesStore.setLastBackupEpochMs(now)
                    _driveUiState.value = DriveBackupUiState(
                        isBusy = false,
                        remoteBackupFound = uploaded
                    )
                    _actionMessage.value = "Backed up to your private Google Drive folder."
                }

                DrivePendingAction.RESTORE_NOW -> {
                    val remoteJson = driveManager.downloadBackupJson(token)
                    if (remoteJson.isNullOrBlank()) {
                        _driveUiState.value = DriveBackupUiState(isBusy = false)
                        _actionMessage.value = "No Dayleaf backup found in your Google Drive yet."
                    } else {
                        val restoredCount = repository.importSnapshotJson(remoteJson).getOrThrow()
                        hasUnsavedDraft = false
                        _driveUiState.value = DriveBackupUiState(isBusy = false)
                        _actionMessage.value = "Restored $restoredCount journal pages from your Google Drive."
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Drive backup action failed", e)
            finishDriveError(e.localizedMessage ?: "Google Drive operation failed.")
        }
    }

    fun dismissRestorePromptAfterConnect() {
        _driveUiState.value = _driveUiState.value.copy(showRestorePromptAfterConnect = false)
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAutoBackupEnabled(enabled)
        }
    }

    fun disconnectGoogleAccount(activity: Activity?) {
        viewModelScope.launch {
            driveManager.clearSession(activity)
            preferencesStore.clearConnectedAccount()
            _driveUiState.value = DriveBackupUiState()
            _actionMessage.value = "Disconnected Google Drive. All your journal data stays saved on this device."
        }
    }

    private fun finishDriveError(message: String) {
        _driveUiState.value = _driveUiState.value.copy(isBusy = false, statusText = null)
        _actionMessage.value = message
    }

    private fun triggerSilentDriveAutoBackupIfReady() {
        val prefs = backupPrefs.value
        if (!prefs.isGoogleConnected || !prefs.autoBackupEnabled) return
        viewModelScope.launch {
            if (!driveManager.hasActiveAccessToken()) {
                val refreshed = driveManager.tryRefreshTokenSilently()
                if (!refreshed) {
                    _driveUiState.value = _driveUiState.value.copy(needsReauth = true)
                    return@launch
                }
            }
            runCatching {
                val json = repository.exportSnapshotJson().getOrThrow()
                val uploaded = driveManager.uploadBackupJson(json)
                preferencesStore.setLastBackupEpochMs(System.currentTimeMillis())
                _driveUiState.value = _driveUiState.value.copy(
                    remoteBackupFound = uploaded,
                    needsReauth = false
                )
            }.onFailure { err ->
                if (err is CancellationException) throw err
                if (!driveManager.hasActiveAccessToken()) {
                    _driveUiState.value = _driveUiState.value.copy(needsReauth = true)
                }
                Log.w(TAG, "Silent Drive auto-backup skipped: ${err.message}")
            }
        }
    }

    suspend fun exportLocalBackupJson(
        context: Context? = null,
        passphrase: String? = null
    ): Result<Pair<String, Int>> {
        val baseRes = if (context != null) {
            repository.exportSnapshotJsonWithMedia(context)
        } else {
            repository.exportSnapshotJson().map { it to 0 }
        }
        return baseRes.mapCatching { (json, mediaCount) ->
            val cleanPass = passphrase?.trim().orEmpty()
            val finalPayload = if (cleanPass.isNotEmpty()) {
                BackupCrypto.encrypt(json, cleanPass)
            } else {
                json
            }
            finalPayload to mediaCount
        }
    }

    fun inspectLocalBackupFile(rawContent: String, passphrase: String? = null): Result<Pair<String, BackupPreviewSummary>> {
        return runCatching {
            val plainJson = if (BackupCrypto.isEncryptedEnvelope(rawContent)) {
                BackupCrypto.decrypt(rawContent, passphrase.orEmpty())
            } else {
                rawContent
            }
            val summary = repository.inspectBackupJson(plainJson).getOrThrow()
            plainJson to summary
        }
    }

    fun importLocalBackupJson(rawJson: String, context: Context? = null) {
        viewModelScope.launch {
            val result = repository.importSnapshotJson(rawJson, context)
            result.fold(
                onSuccess = { count ->
                    hasUnsavedDraft = false
                    onRefreshWidgets()
                    _actionMessage.value = "Restored $count journal pages safely (pre-restore safety copy saved)."
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not import backup file."
                }
            )
        }
    }

    // --- Journal Editing & Effortless Input Helpers ---

    fun selectDate(dateKey: String) {
        if (dateKey == _selectedDateKey.value) return
        if (hasUnsavedDraft) {
            saveEntryImmediately(_draftEntry.value)
        }
        hasUnsavedDraft = false
        _saveStatus.value = SaveStatus.IDLE
        _selectedDateKey.value = dateKey
        _draftEntry.value = entriesState.value.firstOrNull { it.dateKey == dateKey }
            ?: DailyEntry.blankFor(dateKey)
    }

    fun shiftSelectedDate(daysDelta: Int) {
        val nextKey = DateUtils.shiftDateKey(_selectedDateKey.value, daysDelta)
        if (daysDelta > 0 && DateUtils.isFutureDate(nextKey)) return
        selectDate(nextKey)
    }

    fun jumpToToday() {
        selectDate(DateUtils.todayKey())
    }

    fun updateDraft(transform: (DailyEntry) -> DailyEntry) {
        _draftEntry.value = transform(_draftEntry.value)
        hasUnsavedDraft = true
        _saveStatus.value = SaveStatus.DIRTY
        scheduleAutoSave()
    }

    fun addExpenseForCurrentDay(amount: Double, category: SpendingCategory, note: String) {
        addExpenseForCurrentDayWithAccount(amount, category, note, null)
    }

    fun addExpenseForCurrentDayWithAccount(
        amount: Double,
        category: SpendingCategory,
        note: String,
        accountId: String?
    ) {
        val cleanAmt = amount.coerceIn(0.0, 10_000_000.0)
        if (cleanAmt <= 0.0) return
        val linkedId = accountId.orEmpty().trim()
        val newItem = ExpenseItem(
            id = UUID.randomUUID().toString(),
            amount = cleanAmt,
            category = category.name,
            note = note.trim().take(80),
            createdAtMillis = System.currentTimeMillis(),
            accountId = linkedId
        )
        updateDraft { entry ->
            val updatedList = (listOf(newItem) + entry.expenses).take(100)
            entry.copy(
                expenses = updatedList,
                spendingAmount = updatedList.sumOf { it.amount }
            )
        }
        if (linkedId.isNotBlank()) {
            adjustFinanceAccountBalance(accountId = linkedId, deltaExpense = cleanAmt, isCredit = false)
        }
    }

    fun removeExpenseForCurrentDay(expenseId: String) {
        val removed = _draftEntry.value.expenses.firstOrNull { it.id == expenseId } ?: return
        val entryDateKey = _draftEntry.value.dateKey
        updateDraft { entry ->
            val updatedList = entry.expenses.filterNot { it.id == expenseId }
            entry.copy(
                expenses = updatedList,
                spendingAmount = updatedList.sumOf { it.amount }
            )
        }
        if (removed.accountId.isNotBlank()) {
            adjustFinanceAccountBalance(accountId = removed.accountId, deltaExpense = removed.amount, isCredit = true)
        }
        val currency = profileState.value.currencySymbol.ifBlank { "₹" }
        emitUndo("Removed expense $currency${"%.0f".format(removed.amount)}") {
            if (_draftEntry.value.dateKey == entryDateKey) {
                updateDraft { entry ->
                    if (entry.expenses.any { it.id == removed.id }) entry
                    else {
                        val restored = (listOf(removed) + entry.expenses).take(100)
                        entry.copy(expenses = restored, spendingAmount = restored.sumOf { it.amount })
                    }
                }
            }
            if (removed.accountId.isNotBlank()) {
                adjustFinanceAccountBalance(accountId = removed.accountId, deltaExpense = removed.amount, isCredit = false)
            }
        }
    }

    private fun adjustFinanceAccountBalance(
        accountId: String,
        deltaExpense: Double,
        isCredit: Boolean,
        explicitNewBalance: Double? = null
    ) {
        viewModelScope.launch {
            val acc = financeAccountsState.value.firstOrNull { it.id == accountId } ?: return@launch
            val updatedBalance = if (explicitNewBalance != null && acc.resolvedType != FinanceAccountType.CREDIT_CARD) {
                explicitNewBalance.coerceAtLeast(0.0)
            } else {
                when (acc.resolvedType) {
                    FinanceAccountType.CREDIT_CARD -> {
                        if (isCredit) (acc.balance - deltaExpense).coerceAtLeast(0.0)
                        else (acc.balance + deltaExpense).coerceAtLeast(0.0)
                    }
                    else -> {
                        if (isCredit) (acc.balance + deltaExpense).coerceAtLeast(0.0)
                        else (acc.balance - deltaExpense).coerceAtLeast(0.0)
                    }
                }
            }
            repository.saveFinanceAccount(
                acc.copy(
                    balance = updatedBalance,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun saveFinanceAccount(account: FinanceAccount) {
        viewModelScope.launch {
            val clean = account.copy(
                id = account.id.ifBlank { UUID.randomUUID().toString() },
                name = account.name.trim().take(60),
                institution = account.institution.trim().take(50),
                lastFourDigits = account.lastFourDigits.filter { it.isDigit() }.take(4),
                updatedAtMillis = System.currentTimeMillis()
            )
            repository.saveFinanceAccount(clean)
            _actionMessage.value = "Saved ${clean.name}."
            triggerSilentDriveAutoBackupIfReady()
        }
    }

    fun deleteFinanceAccount(accountId: String) {
        viewModelScope.launch {
            val target = financeAccountsState.value.firstOrNull { it.id == accountId }
            repository.deleteFinanceAccount(accountId)
            if (target != null) {
                _actionMessage.value = "Removed ${target.name}."
            }
        }
    }

    fun applyParsedBankAlert(alert: ParsedBankAlert, linkedAccountId: String?) {
        val cleanAmt = alert.amount.coerceIn(0.0, 10_000_000.0)
        if (cleanAmt <= 0.0) return
        val currency = profileState.value.currencySymbol.ifBlank { "₹" }
        val lastFour = alert.lastFourDigits.orEmpty()
        val resolvedAccountId = linkedAccountId?.takeIf { it.isNotBlank() }
            ?: lastFour.takeIf { it.isNotBlank() }?.let { digits ->
                financeAccountsState.value.firstOrNull { it.lastFourDigits == digits }?.id
            }

        if (!alert.isCredit) {
            val noteText = buildString {
                append(alert.merchant.ifBlank { "Card / Bank spend" })
                if (lastFour.isNotBlank()) append(" (••$lastFour)")
            }.take(80)
            val newItem = ExpenseItem(
                id = UUID.randomUUID().toString(),
                amount = cleanAmt,
                category = alert.guessedCategory.name,
                note = noteText,
                createdAtMillis = System.currentTimeMillis(),
                accountId = resolvedAccountId.orEmpty()
            )
            updateDraft { entry ->
                val updatedList = (listOf(newItem) + entry.expenses).take(100)
                entry.copy(
                    expenses = updatedList,
                    spendingAmount = updatedList.sumOf { it.amount }
                )
            }
        }

        if (!resolvedAccountId.isNullOrBlank()) {
            adjustFinanceAccountBalance(
                accountId = resolvedAccountId,
                deltaExpense = cleanAmt,
                isCredit = alert.isCredit,
                explicitNewBalance = alert.availableBalance
            )
        }

        val actionLabel = if (alert.isCredit) "Logged credit" else "Logged spend"
        _actionMessage.value = "$actionLabel $currency${"%.0f".format(cleanAmt)} (${alert.merchant})."
    }

    // --- Places Visited & Location Check-In ---

    fun addManualVisitedPlace(
        name: String,
        category: PlaceCategory,
        area: String,
        durationMinutes: Int,
        note: String
    ) {
        val cleanName = name.trim().take(70)
        if (cleanName.isBlank()) return
        val item = VisitedPlaceItem(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            category = category.name,
            areaLabel = area.trim().take(70),
            arrivedTimeText = AstronomyCalculator.currentTimeFormatted(),
            durationMinutes = durationMinutes.coerceIn(0, 1440),
            note = note.trim().take(120)
        )
        updateDraft { entry ->
            entry.copy(visitedPlaces = (listOf(item) + entry.visitedPlaces).take(50))
        }
        _actionMessage.value = "Checked in at ${category.emoji} $cleanName."
    }

    fun removeVisitedPlace(placeId: String) {
        val removed = _draftEntry.value.visitedPlaces.firstOrNull { it.id == placeId } ?: return
        val entryDateKey = _draftEntry.value.dateKey
        updateDraft { entry ->
            entry.copy(visitedPlaces = entry.visitedPlaces.filterNot { it.id == placeId })
        }
        emitUndo("Removed place \"${removed.name}\"") {
            if (_draftEntry.value.dateKey == entryDateKey) {
                updateDraft { entry ->
                    if (entry.visitedPlaces.any { it.id == removed.id }) entry
                    else entry.copy(visitedPlaces = (listOf(removed) + entry.visitedPlaces).take(50))
                }
            }
        }
    }

    fun checkInCurrentLocationPlace(
        category: PlaceCategory,
        customName: String,
        durationMinutes: Int
    ) {
        viewModelScope.launch {
            _environmentUiState.value = _environmentUiState.value.copy(isLoading = true)
            val locResult = environmentService.detectCoarseLocation()
            _environmentUiState.value = _environmentUiState.value.copy(isLoading = false)
            locResult.fold(
                onSuccess = { city ->
                    val displayName = customName.trim().take(70).ifBlank {
                        city.name.ifBlank { city.displayName.ifBlank { category.label } }
                    }
                    val areaLabel = city.displayName.take(70)
                    val item = VisitedPlaceItem(
                        id = UUID.randomUUID().toString(),
                        name = displayName,
                        category = category.name,
                        areaLabel = areaLabel,
                        arrivedTimeText = AstronomyCalculator.currentTimeFormatted(),
                        durationMinutes = durationMinutes.coerceIn(0, 1440),
                        latitude = city.latitude,
                        longitude = city.longitude
                    )
                    updateDraft { entry ->
                        entry.copy(visitedPlaces = (listOf(item) + entry.visitedPlaces).take(50))
                    }
                    _actionMessage.value = "Checked in at ${category.emoji} $displayName ($areaLabel)."
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage
                        ?: "Couldn't read device location. You can still log a place manually."
                }
            )
        }
    }

    fun setAutoDetectPlacesEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAutoDetectPlacesEnabled(enabled)
            if (enabled) {
                evaluateAutoPlaceVisit(context, userInitiated = true)
            } else {
                preferencesStore.setPendingStayAnchorJson("")
                _autoVisitStatus.value = AutoVisitStatus()
                _actionMessage.value = "Auto-detect visited places paused."
            }
        }
    }

    fun setAutoDetectMinDwellMinutes(minutes: Int) {
        viewModelScope.launch {
            val clean = minutes.coerceIn(5, 60)
            preferencesStore.setAutoDetectMinDwellMinutes(clean)
            _autoVisitStatus.value = _autoVisitStatus.value.copy(thresholdMinutes = clean)
        }
    }

    fun evaluateAutoPlaceVisit(context: Context, userInitiated: Boolean = false) {
        val prefs = backupPrefs.value
        if (!prefs.autoDetectPlacesEnabled && !userInitiated) return

        viewModelScope.launch {
            val detector = SmartPlaceVisitDetector(context)
            if (!detector.hasLocationPermission()) {
                _autoVisitStatus.value = AutoVisitStatus(
                    isScanning = false,
                    statusHeadline = "Location access needed",
                    statusDetail = "Allow foreground location to detect stays while Dayleaf is open."
                )
                return@launch
            }

            _autoVisitStatus.value = _autoVisitStatus.value.copy(isScanning = true)
            val fix = detector.captureLocationFix()
            if (fix == null) {
                _autoVisitStatus.value = _autoVisitStatus.value.copy(
                    isScanning = false,
                    statusHeadline = "Waiting for location signal",
                    statusDetail = "Move near a window or try again in a moment."
                )
                return@launch
            }

            val todayKey = DateUtils.todayKey()
            val todayEntry = if (_selectedDateKey.value == todayKey) {
                _draftEntry.value
            } else {
                entriesState.value.firstOrNull { it.dateKey == todayKey } ?: DailyEntry.blankFor(todayKey)
            }
            val historicalPlaces = entriesState.value
                .filterNot { it.dateKey == todayKey }
                .flatMap { it.visitedPlaces }

            val previousAnchor = SmartDwellAnchor.fromJson(prefs.pendingStayAnchorJson)
            val outcome = detector.evaluateFix(
                fix = fix,
                previousAnchor = previousAnchor,
                todayLoggedPlaces = todayEntry.visitedPlaces,
                historicalPlaces = historicalPlaces,
                minDwellMinutes = prefs.autoDetectMinDwellMinutes,
                todayDateKey = todayKey
            )

            when (outcome) {
                SmartVisitOutcome.PermissionMissing, SmartVisitOutcome.NoFixAvailable -> {
                    _autoVisitStatus.value = _autoVisitStatus.value.copy(isScanning = false)
                }

                is SmartVisitOutcome.InTransitIgnored -> {
                    // Clear any previous stay anchor so transit/driving spots are never logged
                    preferencesStore.setPendingStayAnchorJson("")
                    _autoVisitStatus.value = AutoVisitStatus(
                        isScanning = false,
                        isInTransit = true,
                        statusHeadline = "In transit (~${outcome.speedKmh} km/h) — ignored",
                        statusDetail = "Skipping travel pass-through${if (outcome.areaLabel.isNotBlank()) " near ${outcome.areaLabel}" else ""}. Will log once you stop and stay.",
                        thresholdMinutes = prefs.autoDetectMinDwellMinutes
                    )
                    if (userInitiated) {
                        _actionMessage.value = "Looks like you're moving — travel stops won't be auto-added."
                    }
                }

                is SmartVisitOutcome.MonitoringStay -> {
                    preferencesStore.setPendingStayAnchorJson(outcome.updatedAnchor.toJson())
                    val spot = outcome.updatedAnchor.placeName.ifBlank { outcome.updatedAnchor.areaLabel.ifBlank { "current area" } }
                    _autoVisitStatus.value = AutoVisitStatus(
                        isScanning = false,
                        isInTransit = false,
                        elapsedMinutesAtSpot = outcome.elapsedMinutes,
                        thresholdMinutes = outcome.thresholdMinutes,
                        currentSpotLabel = spot,
                        statusHeadline = "Tracking stay at $spot (${outcome.elapsedMinutes}m / ${outcome.thresholdMinutes}m)",
                        statusDetail = "Will auto-add once you stay put here for ${outcome.thresholdMinutes}+ min."
                    )
                    if (userInitiated) {
                        _actionMessage.value = "Monitoring stay at $spot (${outcome.elapsedMinutes}/${outcome.thresholdMinutes}m)."
                    }
                }

                is SmartVisitOutcome.ConfirmedNewVisit -> {
                    preferencesStore.setPendingStayAnchorJson(outcome.updatedAnchor.toJson())
                    val updatedPlaces = (listOf(outcome.visitItem) + todayEntry.visitedPlaces).take(50)
                    val updatedEntry = todayEntry.copy(
                        visitedPlaces = updatedPlaces,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    if (_selectedDateKey.value == todayKey) {
                        _draftEntry.value = updatedEntry
                    }
                    repository.saveDailyEntry(updatedEntry)
                    onRefreshWidgets()

                    val spot = outcome.visitItem.name
                    _autoVisitStatus.value = AutoVisitStatus(
                        isScanning = false,
                        isInTransit = false,
                        elapsedMinutesAtSpot = outcome.visitItem.durationMinutes,
                        thresholdMinutes = prefs.autoDetectMinDwellMinutes,
                        currentSpotLabel = spot,
                        statusHeadline = "Auto-added visit: ${outcome.visitItem.resolvedCategory.emoji} $spot",
                        statusDetail = "Confirmed ${outcome.visitItem.durationMinutes}m stay — duration updates while you remain here."
                    )
                    _actionMessage.value = "Auto-added visited place: ${outcome.visitItem.resolvedCategory.emoji} $spot (${outcome.visitItem.durationMinutes}m)."
                }

                is SmartVisitOutcome.UpdatedExistingVisit -> {
                    preferencesStore.setPendingStayAnchorJson(outcome.updatedAnchor.toJson())
                    val updatedPlaces = todayEntry.visitedPlaces.map { item ->
                        if (item.id == outcome.visitId) {
                            item.copy(durationMinutes = outcome.newDurationMinutes)
                        } else item
                    }
                    val updatedEntry = todayEntry.copy(
                        visitedPlaces = updatedPlaces,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    if (_selectedDateKey.value == todayKey) {
                        _draftEntry.value = updatedEntry
                    }
                    repository.saveDailyEntry(updatedEntry)

                    _autoVisitStatus.value = AutoVisitStatus(
                        isScanning = false,
                        isInTransit = false,
                        elapsedMinutesAtSpot = outcome.newDurationMinutes,
                        thresholdMinutes = prefs.autoDetectMinDwellMinutes,
                        currentSpotLabel = outcome.placeName,
                        statusHeadline = "Still at ${outcome.placeName} (${outcome.newDurationMinutes}m logged)",
                        statusDetail = "Updated today's visit duration automatically without duplicates."
                    )
                    if (userInitiated) {
                        _actionMessage.value = "Updated stay at ${outcome.placeName} to ${outcome.newDurationMinutes}m."
                    }
                }
            }
        }
    }

    // --- Goals Progress & Management ---

    fun toggleGoalForCurrentDay(goal: GoalItem) {
        updateDraft { entry ->
            val current = entry.goalProgress[goal.id] ?: 0.0
            val nextMap = entry.goalProgress.toMutableMap()
            val type = GoalTrackingType.fromRaw(goal.trackingType)
            if (current > 0.0) {
                nextMap.remove(goal.id)
            } else {
                val fillAmount = if (type == GoalTrackingType.CHECKBOX) 1.0 else goal.targetValue.coerceAtLeast(1.0)
                nextMap[goal.id] = fillAmount
            }
            entry.copy(goalProgress = nextMap)
        }
    }

    fun adjustGoalForCurrentDay(goal: GoalItem, delta: Double) {
        updateDraft { entry ->
            val current = entry.goalProgress[goal.id] ?: 0.0
            val nextVal = (current + delta).coerceIn(0.0, 100_000.0)
            val nextMap = entry.goalProgress.toMutableMap()
            if (nextVal <= 0.0) nextMap.remove(goal.id) else nextMap[goal.id] = nextVal
            entry.copy(goalProgress = nextMap)
        }
    }

    fun saveGoal(goal: GoalItem) {
        viewModelScope.launch {
            val isEdit = goalsState.value.any { it.id == goal.id }
            val result = repository.saveGoal(goal)
            result.fold(
                onSuccess = {
                    _actionMessage.value = if (isEdit) "Goal updated." else "Goal added to your check-in schedule."
                    triggerSilentDriveAutoBackupIfReady()
                },
                onFailure = { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't save goal." }
            )
        }
    }

    fun toggleGoalActive(goal: GoalItem) {
        viewModelScope.launch {
            val result = repository.saveGoal(goal.copy(active = !goal.active))
            result.onSuccess { triggerSilentDriveAutoBackupIfReady() }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't update goal." }
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            val result = repository.deleteGoal(goalId)
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Goal removed."
                    triggerSilentDriveAutoBackupIfReady()
                },
                onFailure = { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't delete goal." }
            )
        }
    }

    fun addStarterGoals() {
        viewModelScope.launch {
            val existingTitles = goalsState.value.map { it.title.lowercase() }.toSet()
            var addedCount = 0
            for (starter in GoalScheduleEngine.starterGoals) {
                if (starter.title.lowercase() !in existingTitles) {
                    val res = repository.saveGoal(
                        starter.copy(
                            id = UUID.randomUUID().toString(),
                            startDateKey = DateUtils.todayKey()
                        )
                    )
                    if (res.isSuccess) addedCount++
                }
            }
            if (addedCount > 0) triggerSilentDriveAutoBackupIfReady()
            _actionMessage.value = if (addedCount > 0) {
                "Added $addedCount starter recurring goals."
            } else {
                "Starter goals are already in your tracker."
            }
        }
    }

    // --- Habits, Medicine & Mood ---

    fun toggleHabitForCurrentDay(habitId: String) {
        updateDraft { entry ->
            val current = entry.completedHabitIds
            val next = if (habitId in current) current - habitId else (current + habitId).take(50)
            entry.copy(completedHabitIds = next)
        }
    }

    fun markAllHabitsForCurrentDay() {
        val activeIds = habitsState.value.filter { it.active }.map { it.id }
        if (activeIds.isEmpty()) return
        updateDraft { entry ->
            entry.copy(completedHabitIds = (entry.completedHabitIds + activeIds).distinct().take(50))
        }
    }

    fun toggleMedicineForCurrentDay(medicineId: String) {
        updateDraft { entry ->
            val current = entry.takenMedicineIds
            val next = if (medicineId in current) current - medicineId else (current + medicineId).take(50)
            entry.copy(takenMedicineIds = next)
        }
    }

    fun markAllMedicinesForCurrentDay() {
        val dueIds = dueMedicinesForSelectedDate.value.map { it.id }
            .ifEmpty { medicinesState.value.filter { it.active }.map { it.id } }
        if (dueIds.isEmpty()) return
        updateDraft { entry ->
            entry.copy(takenMedicineIds = (entry.takenMedicineIds + dueIds).distinct().take(50))
        }
    }

    fun toggleMoodTag(tag: String) {
        updateDraft { entry ->
            val current = entry.moodTags
            val next = if (tag in current) {
                current - tag
            } else if (current.size < 8) {
                current + tag
            } else {
                current
            }
            entry.copy(moodTags = next)
        }
    }

    fun saveCurrentDraftNow() {
        autoSaveJob?.cancel()
        saveEntryImmediately(_draftEntry.value)
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(800L)
            saveEntryImmediately(_draftEntry.value)
        }
    }

    private fun saveEntryImmediately(entryToSave: DailyEntry) {
        viewModelScope.launch {
            _saveStatus.value = SaveStatus.SAVING
            val moon = AstronomyCalculator.moonPhaseForDate(entryToSave.dateKey)
            val stampedEntry = entryToSave.copy(
                loggedTimeText = entryToSave.loggedTimeText.ifBlank { AstronomyCalculator.currentTimeFormatted() },
                moonPhaseName = entryToSave.moonPhaseName.ifBlank { moon.name },
                moonIlluminationPercent = if (entryToSave.moonIlluminationPercent >= 0) entryToSave.moonIlluminationPercent else moon.illuminationPercent
            )
            val result = repository.saveDailyEntry(stampedEntry)
            result.fold(
                onSuccess = {
                    if (_draftEntry.value.dateKey == entryToSave.dateKey) {
                        hasUnsavedDraft = false
                    }
                    _saveStatus.value = SaveStatus.SAVED
                    onRefreshWidgets()
                    triggerSilentDriveAutoBackupIfReady()
                },
                onFailure = { err ->
                    _saveStatus.value = SaveStatus.ERROR
                    _actionMessage.value = err.localizedMessage ?: "Couldn't save journal entry."
                }
            )
        }
    }

    fun deleteEntry(dateKey: String) {
        viewModelScope.launch {
            val result = repository.deleteDailyEntry(dateKey)
            result.fold(
                onSuccess = {
                    if (_selectedDateKey.value == dateKey) {
                        hasUnsavedDraft = false
                        _draftEntry.value = DailyEntry.blankFor(dateKey)
                        _saveStatus.value = SaveStatus.IDLE
                    }
                    _actionMessage.value = "Journal entry cleared."
                    onRefreshWidgets()
                    triggerSilentDriveAutoBackupIfReady()
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Couldn't delete entry."
                }
            )
        }
    }

    fun addHabit(name: String, category: HabitCategory, cue: String) {
        viewModelScope.launch {
            val currentCount = habitsState.value.size.toLong()
            val result = repository.addHabit(name, category, cue, currentCount)
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Habit added."
                    triggerSilentDriveAutoBackupIfReady()
                },
                onFailure = { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't add habit." }
            )
        }
    }

    fun toggleHabitActive(habit: HabitItem) {
        viewModelScope.launch {
            val result = repository.updateHabit(
                habitId = habit.id,
                name = habit.name,
                category = HabitCategory.fromRaw(habit.category),
                cue = habit.cue,
                active = !habit.active,
                sortOrder = habit.sortOrder,
                createdAtMillis = habit.createdAtMillis
            )
            result.onSuccess { triggerSilentDriveAutoBackupIfReady() }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't update habit." }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            val result = repository.deleteHabit(habitId)
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Habit removed."
                    triggerSilentDriveAutoBackupIfReady()
                },
                onFailure = { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't remove habit." }
            )
        }
    }

    fun addStarterHabits() {
        viewModelScope.launch {
            val existingNames = habitsState.value.map { it.name.lowercase() }.toSet()
            var index = existingNames.size.toLong()
            var addedCount = 0
            for ((name, category, cue) in TrackerCatalog.starterHabits) {
                if (name.lowercase() !in existingNames) {
                    val res = repository.addHabit(name, category, cue, index++)
                    if (res.isSuccess) addedCount++
                }
            }
            if (addedCount > 0) triggerSilentDriveAutoBackupIfReady()
            _actionMessage.value = if (addedCount > 0) {
                "Added $addedCount starter habits."
            } else {
                "Starter habits are already in your list."
            }
        }
    }

    fun saveMedicine(medicine: MedicineItem) {
        viewModelScope.launch {
            val isEdit = medicinesState.value.any { it.id == medicine.id }
            val result = repository.saveMedicine(medicine)
            result.fold(
                onSuccess = {
                    _actionMessage.value = if (isEdit) "Medicine schedule updated." else "Medicine added."
                    triggerSilentDriveAutoBackupIfReady()
                },
                onFailure = { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't save medicine." }
            )
        }
    }

    fun toggleMedicineActive(medicine: MedicineItem) {
        viewModelScope.launch {
            val result = repository.saveMedicine(medicine.copy(active = !medicine.active))
            result.onSuccess { triggerSilentDriveAutoBackupIfReady() }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't update medicine." }
        }
    }

    fun addMedicine(name: String, dosage: String, timeOfDay: MedicineTimeOfDay) {
        viewModelScope.launch {
            val result = repository.addMedicine(name, dosage, timeOfDay)
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Medicine added."
                    triggerSilentDriveAutoBackupIfReady()
                },
                onFailure = { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't add medicine." }
            )
        }
    }

    fun deleteMedicine(medicineId: String) {
        viewModelScope.launch {
            val result = repository.deleteMedicine(medicineId)
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Medicine removed."
                    triggerSilentDriveAutoBackupIfReady()
                },
                onFailure = { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't remove medicine." }
            )
        }
    }

    fun addStarterMedicines() {
        viewModelScope.launch {
            val existingNames = medicinesState.value.map { it.name.lowercase() }.toSet()
            var addedCount = 0
            for ((name, dosage, timeOfDay) in TrackerCatalog.starterMedicines) {
                if (name.lowercase() !in existingNames) {
                    val res = repository.addMedicine(name, dosage, timeOfDay)
                    if (res.isSuccess) addedCount++
                }
            }
            if (addedCount > 0) triggerSilentDriveAutoBackupIfReady()
            _actionMessage.value = if (addedCount > 0) {
                "Added $addedCount starter supplements."
            } else {
                "Starter supplements are already in your list."
            }
        }
    }

    fun saveUserGoals(updatedProfile: UserProfile) {
        viewModelScope.launch {
            val result = repository.saveUserProfile(updatedProfile)
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Daily goals saved."
                    onRefreshWidgets()
                    triggerSilentDriveAutoBackupIfReady()
                },
                onFailure = { err -> _actionMessage.value = err.localizedMessage ?: "Couldn't save goals." }
            )
        }
    }

    // --- Privacy Lock (PIN + Biometrics + Recent Apps Privacy) ---

    fun setupPrivacyPin(pin: String) {
        val clean = pin.filter { it.isDigit() }
        if (clean.length !in 4..6) return
        viewModelScope.launch {
            val salt = PrivacyLockManager.generateSalt()
            val hash = PrivacyLockManager.hashPin(clean, salt)
            preferencesStore.setPrivacyPin(pinHash = hash, pinSalt = salt, enableLock = true)
            _actionMessage.value = "Privacy PIN saved and lock enabled."
        }
    }

    fun verifyPrivacyPin(pin: String): Boolean {
        val prefs = backupPrefs.value
        if (prefs.pinLockoutUntilEpochMs > System.currentTimeMillis()) return false
        return PrivacyLockManager.verifyPin(pin, prefs.pinHash, prefs.pinSalt)
    }

    fun recordPinAttemptResult(success: Boolean) {
        viewModelScope.launch {
            if (success) {
                preferencesStore.resetPinFailures()
            } else {
                val nextFails = backupPrefs.value.pinFailedAttempts + 1
                val lockoutMs = when {
                    nextFails >= 10 -> 5L * 60_000L
                    nextFails >= 8 -> 60_000L
                    nextFails >= 5 -> 30_000L
                    else -> 0L
                }
                val until = if (lockoutMs > 0L) System.currentTimeMillis() + lockoutMs else 0L
                preferencesStore.recordPinFailure(nextFails, until)
            }
        }
    }

    fun setPrivacyLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setPrivacyLockEnabled(enabled)
            onRefreshWidgets()
            _actionMessage.value = if (enabled) "Privacy lock enabled." else "Privacy lock paused."
        }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setBiometricEnabled(enabled)
        }
    }

    fun setHideInRecents(hide: Boolean) {
        viewModelScope.launch {
            preferencesStore.setHideInRecents(hide)
        }
    }

    fun setHideWidgetsWhenLocked(hide: Boolean) {
        viewModelScope.launch {
            preferencesStore.setHideWidgetsWhenLocked(hide)
            onRefreshWidgets()
        }
    }

    fun setAutoLockDelaySeconds(seconds: Long) {
        viewModelScope.launch {
            preferencesStore.setAutoLockDelaySeconds(seconds)
        }
    }

    fun removePrivacyLock() {
        viewModelScope.launch {
            preferencesStore.clearPrivacyLock()
            preferencesStore.resetPinFailures()
            onRefreshWidgets()
            _actionMessage.value = "Privacy lock removed."
        }
    }

    // --- Journal & Dashboard Display Preferences ---

    fun setJournalShowWeatherStrip(show: Boolean) {
        viewModelScope.launch { preferencesStore.setJournalShowWeatherStrip(show) }
    }

    fun setJournalShowGuidedCheckIn(show: Boolean) {
        viewModelScope.launch { preferencesStore.setJournalShowGuidedCheckIn(show) }
    }

    fun setJournalShowReflectionTile(show: Boolean) {
        viewModelScope.launch { preferencesStore.setJournalShowReflectionTile(show) }
    }

    fun moveJournalTile(tileId: JournalTileId, delta: Int) {
        viewModelScope.launch {
            val current = backupPrefs.value.resolvedTileOrder(includeCycle = true).toMutableList()
            val idx = current.indexOf(tileId)
            val targetIdx = idx + delta
            if (idx >= 0 && targetIdx in current.indices) {
                val moved = current.removeAt(idx)
                current.add(targetIdx, moved)
                preferencesStore.setJournalTileOrder(current)
            }
        }
    }

    fun setJournalTileVisible(tileId: JournalTileId, visible: Boolean) {
        viewModelScope.launch { preferencesStore.setJournalTileVisible(tileId, visible) }
    }

    fun resetJournalTileCustomization() {
        viewModelScope.launch {
            preferencesStore.resetJournalTileCustomization()
            _actionMessage.value = "Journal tiles reset to default layout."
        }
    }

    fun setDashboardShowWeatherCard(show: Boolean) {
        viewModelScope.launch { preferencesStore.setDashboardShowWeatherCard(show) }
    }

    fun setDashboardShowWeeklyDigest(show: Boolean) {
        viewModelScope.launch { preferencesStore.setDashboardShowWeeklyDigest(show) }
    }

    fun setDashboardShowActionableTips(show: Boolean) {
        viewModelScope.launch { preferencesStore.setDashboardShowActionableTips(show) }
    }

    fun setDashboardShowDailyPrompt(show: Boolean) {
        viewModelScope.launch { preferencesStore.setDashboardShowDailyPrompt(show) }
    }

    fun setDashboardShowSpendingSection(show: Boolean) {
        viewModelScope.launch { preferencesStore.setDashboardShowSpendingSection(show) }
    }

    fun setDashboardDefaultPeriod(period: DashboardPeriod) {
        if (period == DashboardPeriod.CUSTOM) return
        _dashboardFilter.value = _dashboardFilter.value.copy(period = period)
        viewModelScope.launch { preferencesStore.setDashboardDefaultPeriod(period.name) }
    }

    // --- Photo Memories (Zero-Permission Photo Picker -> Internal App Storage) ---

    fun attachPhotoForCurrentDay(context: Context, uri: Uri) {
        val currentDraft = _draftEntry.value
        viewModelScope.launch {
            val saved = MemoryPhotoStorage.savePickedPhoto(
                context = context,
                dateKey = currentDraft.dateKey,
                sourceUri = uri,
                previousRelativePath = currentDraft.photoPath
            )
            saved.fold(
                onSuccess = { relPath ->
                    val updated = _draftEntry.value.copy(photoPath = relPath)
                    _draftEntry.value = updated
                    saveEntryImmediately(updated)
                    _actionMessage.value = "Photo memory attached."
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Couldn't attach selected photo."
                }
            )
        }
    }

    fun removePhotoForCurrentDay(context: Context) {
        val path = _draftEntry.value.photoPath
        viewModelScope.launch {
            if (path.isNotBlank()) {
                MemoryPhotoStorage.deletePhoto(context, path)
            }
            val updated = _draftEntry.value.copy(photoPath = "", photoCaption = "")
            _draftEntry.value = updated
            saveEntryImmediately(updated)
            _actionMessage.value = "Photo memory removed."
        }
    }

    // --- Smart Medicine & Habit Reminders ---

    fun setMedicineRemindersEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setMedicineRemindersEnabled(enabled)
            val nextPrefs = backupPrefs.value.copy(medicineRemindersEnabled = enabled)
            DayleafReminderScheduler.syncAll(context, nextPrefs)
            _actionMessage.value = if (enabled) {
                "Medicine dose reminders scheduled."
            } else {
                "Medicine reminders turned off."
            }
        }
    }

    fun setHabitReminderEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setHabitReminderEnabled(enabled)
            val nextPrefs = backupPrefs.value.copy(habitReminderEnabled = enabled)
            DayleafReminderScheduler.syncAll(context, nextPrefs)
            _actionMessage.value = if (enabled) {
                "Evening habit reminder scheduled."
            } else {
                "Habit reminder turned off."
            }
        }
    }

    fun setMedicineReminderHour(context: Context, slot: MedicineTimeOfDay, hour24: Int) {
        viewModelScope.launch {
            preferencesStore.setMedicineReminderHour(slot, hour24)
            val current = backupPrefs.value
            val updated = when (slot) {
                MedicineTimeOfDay.MORNING -> current.copy(morningReminderHour = hour24)
                MedicineTimeOfDay.AFTERNOON -> current.copy(afternoonReminderHour = hour24)
                MedicineTimeOfDay.EVENING -> current.copy(eveningReminderHour = hour24)
                MedicineTimeOfDay.BEDTIME -> current.copy(bedtimeReminderHour = hour24)
            }
            DayleafReminderScheduler.syncAll(context, updated)
        }
    }

    fun setHabitReminderHour(context: Context, hour24: Int) {
        viewModelScope.launch {
            preferencesStore.setHabitReminderHour(hour24)
            val updated = backupPrefs.value.copy(habitReminderHour = hour24)
            DayleafReminderScheduler.syncAll(context, updated)
        }
    }

    fun sendTestMedicineReminder(context: Context) {
        val todayKey = DateUtils.todayKey()
        val activeMeds = medicinesState.value.filter { it.active }
        val dueToday = activeMeds.filter { MedicineScheduleHelper.isDueOnDate(it, todayKey) }
        val sampleList = when {
            dueToday.isNotEmpty() -> dueToday.take(3)
            activeMeds.isNotEmpty() -> activeMeds.take(3)
            else -> listOf(
                MedicineItem(
                    id = "sample_test_med",
                    name = "Daily Vitamin",
                    dosage = "1 tablet",
                    timeOfDay = MedicineTimeOfDay.MORNING.name
                )
            )
        }
        val slot = MedicineTimeOfDay.fromRaw(sampleList.first().timeOfDay)
        val posted = DayleafReminderScheduler.postMedicineNotification(
            context = context,
            slot = slot,
            dueMedicines = sampleList,
            dateKey = todayKey,
            isTest = true
        )
        _actionMessage.value = if (posted) {
            "Test reminder sent — pull down notifications to try one-tap Mark Taken."
        } else {
            "Enable notification permission for Dayleaf in Android Settings to receive reminders."
        }
    }

    // --- Gamified Life Score Settings ---

    fun setDashboardShowLifeScore(show: Boolean) {
        viewModelScope.launch {
            preferencesStore.setDashboardShowLifeScore(show)
        }
    }

    fun setLifeScoreWeights(weights: Map<ScoreMetricKey, Int>) {
        viewModelScope.launch {
            preferencesStore.setLifeScoreWeights(weights)
            _actionMessage.value = "Life Score priorities updated."
        }
    }

    // --- Life Lists / Bucket Lists ---

    fun saveLifeListItem(item: LifeListItem) {
        viewModelScope.launch {
            val wasDone = lifeListItemsState.value.firstOrNull { it.id == item.id }
                ?.let { LifeListStatus.fromRaw(it.status) == LifeListStatus.COMPLETED } ?: false
            val nowDone = LifeListStatus.fromRaw(item.status) == LifeListStatus.COMPLETED
            repository.saveLifeListItem(item).onSuccess {
                if (nowDone && !wasDone) {
                    triggerConfetti()
                    _actionMessage.value = "Completed \"${item.title}\"! +60 XP"
                } else {
                    _actionMessage.value = "Saved \"${item.title}\"."
                }
            }
        }
    }

    fun advanceLifeListProgress(item: LifeListItem, deltaPercent: Int) {
        val nextPct = (item.progressPercent + deltaPercent).coerceIn(0, 100)
        val completedNow = nextPct >= 100
        val updated = item.copy(
            progressPercent = nextPct,
            status = if (completedNow) LifeListStatus.COMPLETED.name else LifeListStatus.IN_PROGRESS.name,
            completedDateKey = if (completedNow) DateUtils.todayKey() else item.completedDateKey
        )
        saveLifeListItem(updated)
    }

    fun toggleLifeListCompleted(item: LifeListItem) {
        val currentlyDone = LifeListStatus.fromRaw(item.status) == LifeListStatus.COMPLETED
        val updated = if (currentlyDone) {
            item.copy(
                status = LifeListStatus.IN_PROGRESS.name,
                progressPercent = 50,
                completedDateKey = ""
            )
        } else {
            item.copy(
                status = LifeListStatus.COMPLETED.name,
                progressPercent = 100,
                completedDateKey = DateUtils.todayKey()
            )
        }
        saveLifeListItem(updated)
    }

    fun rateLifeListItem(item: LifeListItem, stars: Int) {
        saveLifeListItem(item.copy(rating = stars.coerceIn(0, 5)))
    }

    fun deleteLifeListItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteLifeListItem(itemId)
            _actionMessage.value = "Item removed from Life Lists."
        }
    }

    fun loadStarterLifeListItems() {
        viewModelScope.launch {
            CelebrationCalendarHelper.starterLifeListItems.forEach { sample ->
                repository.saveLifeListItem(sample.copy(id = UUID.randomUUID().toString()))
            }
            _actionMessage.value = "Added starter ideas across all 7 Life List categories."
        }
    }

    // --- Celebrations & Milestones ---

    fun triggerConfetti() {
        _confettiNonce.value = _confettiNonce.value + 1
    }

    fun saveCelebration(milestone: CelebrationMilestone) {
        viewModelScope.launch {
            val wasAchieved = celebrationsState.value.firstOrNull { it.id == milestone.id }?.isAchieved ?: false
            repository.saveCelebration(milestone).onSuccess {
                if (milestone.isAchieved && !wasAchieved) {
                    triggerConfetti()
                    _actionMessage.value = "Milestone achieved! +100 XP"
                } else {
                    _actionMessage.value = "Saved \"${milestone.title}\"."
                }
            }
        }
    }

    fun toggleCelebrationAchieved(milestone: CelebrationMilestone) {
        val nextAchieved = !milestone.isAchieved
        saveCelebration(milestone.copy(isAchieved = nextAchieved))
    }

    fun deleteCelebration(milestoneId: String) {
        viewModelScope.launch {
            repository.deleteCelebration(milestoneId)
            _actionMessage.value = "Celebration removed."
        }
    }

    // --- Device Calendar Integration & Daily To-Dos ---

    fun refreshCalendarForSelectedDate(context: Context, showFeedback: Boolean = false) {
        val granted = DeviceCalendarManager.hasPermission(context)
        _hasCalendarPermission.value = granted
        if (!granted) {
            _calendarEventsForSelectedDate.value = emptyList()
            return
        }
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            val events = DeviceCalendarManager.loadEventsForDate(context, dateKey)
            _calendarEventsForSelectedDate.value = events
            if (showFeedback) {
                _actionMessage.value = if (events.isEmpty()) {
                    "Calendar connected • No events on ${DateUtils.formatShortDate(dateKey)}."
                } else {
                    "Synced ${events.size} calendar event${if (events.size == 1) "" else "s"}."
                }
            }
        }
    }

    fun addTodoForCurrentDay(title: String, timeLabel: String = "", sourceCalendarEventId: String = "") {
        val clean = title.trim().take(120)
        if (clean.isEmpty()) return
        updateDraft { entry ->
            val exists = sourceCalendarEventId.isNotBlank() &&
                entry.dailyTodos.any { it.sourceCalendarEventId == sourceCalendarEventId }
            if (exists) {
                entry
            } else {
                entry.copy(
                    dailyTodos = entry.dailyTodos + DailyTodoItem(
                        id = UUID.randomUUID().toString(),
                        title = clean,
                        timeLabel = timeLabel.trim().take(32),
                        completed = false,
                        sourceCalendarEventId = sourceCalendarEventId
                    )
                )
            }
        }
    }

    fun toggleTodoForCurrentDay(todoId: String) {
        updateDraft { entry ->
            entry.copy(
                dailyTodos = entry.dailyTodos.map { todo ->
                    if (todo.id == todoId) todo.copy(completed = !todo.completed) else todo
                }
            )
        }
    }

    fun removeTodoForCurrentDay(todoId: String) {
        val removed = _draftEntry.value.dailyTodos.firstOrNull { it.id == todoId } ?: return
        val entryDateKey = _draftEntry.value.dateKey
        updateDraft { entry ->
            entry.copy(dailyTodos = entry.dailyTodos.filterNot { it.id == todoId })
        }
        emitUndo("Removed task \"${removed.title}\"") {
            if (_draftEntry.value.dateKey == entryDateKey) {
                updateDraft { entry ->
                    if (entry.dailyTodos.any { it.id == removed.id }) entry
                    else entry.copy(dailyTodos = (listOf(removed) + entry.dailyTodos).take(60))
                }
            }
        }
    }

    fun importCalendarEventToTodos(event: CalendarEventItem) {
        addTodoForCurrentDay(
            title = event.title,
            timeLabel = event.timeLabel,
            sourceCalendarEventId = event.id
        )
        _actionMessage.value = "Added \"${event.title}\" to daily tracker."
    }

    fun importAllCalendarEventsToTodos() {
        val events = _calendarEventsForSelectedDate.value
        if (events.isEmpty()) return
        val existingIds = _draftEntry.value.dailyTodos.map { it.sourceCalendarEventId }.toSet()
        val toAdd = events.filter { it.id !in existingIds }
        if (toAdd.isEmpty()) {
            _actionMessage.value = "All calendar events are already in your tracker."
            return
        }
        updateDraft { entry ->
            entry.copy(
                dailyTodos = entry.dailyTodos + toAdd.map { ev ->
                    DailyTodoItem(
                        id = UUID.randomUUID().toString(),
                        title = ev.title,
                        timeLabel = ev.timeLabel,
                        completed = false,
                        sourceCalendarEventId = ev.id
                    )
                }
            )
        }
        _actionMessage.value = "Imported ${toAdd.size} calendar event${if (toAdd.size == 1) "" else "s"} to tracker."
    }

    fun importCalendarEventAsCelebration(event: CalendarEventItem) {
        val lower = event.title.lowercase()
        val type = when {
            lower.contains("birthday") || lower.contains("bday") -> CelebrationType.BIRTHDAY
            lower.contains("anniversary") || lower.contains("wedding") -> CelebrationType.ANNIVERSARY
            else -> CelebrationType.SPECIAL_DAY
        }
        saveCelebration(
            CelebrationMilestone(
                title = event.title,
                type = type.name,
                dateKey = _selectedDateKey.value,
                repeatsYearly = type.defaultRepeatsYearly,
                note = "Imported from ${event.calendarName.ifBlank { "Device Calendar" }}"
            )
        )
    }

    fun setShowWelcomeSplash(show: Boolean) {
        viewModelScope.launch { preferencesStore.setShowWelcomeSplash(show) }
    }

    fun updateOnboardingProfile(displayName: String, gender: com.example.data.UserGender) {
        viewModelScope.launch {
            val current = profileState.value
            val cleanName = displayName.trim().take(60)
            val updated = current.copy(
                displayName = if (cleanName.isNotBlank()) cleanName else current.displayName,
                gender = gender.name,
                trackCycleEnabled = gender == com.example.data.UserGender.FEMALE
            )
            repository.saveUserProfile(updated)
        }
    }

    // --- Phone Screen Time Sync (Android UsageStatsManager) ---

    fun refreshScreenTimeStatus(context: Context, autoFillIfEmpty: Boolean = false) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            val summary = ScreenTimeManager.queryScreenTimeForDate(context, dateKey)
            _screenTimeSummary.value = summary
            if (autoFillIfEmpty &&
                summary.hasPermission &&
                summary.totalMinutes > 0L &&
                _draftEntry.value.dateKey == dateKey &&
                _draftEntry.value.screenTimeMinutes == 0L
            ) {
                updateDraft { entry ->
                    if (entry.screenTimeMinutes == 0L) {
                        entry.copy(screenTimeMinutes = summary.totalMinutes)
                    } else entry
                }
            }
        }
    }

    fun syncScreenTimeFromPhone(context: Context, showFeedback: Boolean = true) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            val summary = ScreenTimeManager.queryScreenTimeForDate(context, dateKey)
            _screenTimeSummary.value = summary
            if (!summary.hasPermission) {
                if (showFeedback) {
                    _actionMessage.value = "Allow Usage Access in Android Settings to read phone screen time."
                }
                return@launch
            }
            if (summary.totalMinutes > 0L) {
                if (_draftEntry.value.dateKey == dateKey) {
                    updateDraft { it.copy(screenTimeMinutes = summary.totalMinutes) }
                }
                if (showFeedback) {
                    val hrs = summary.totalMinutes / 60L
                    val mins = summary.totalMinutes % 60L
                    val formatted = if (hrs > 0L) "${hrs}h ${mins}m" else "${mins}m"
                    _actionMessage.value = "Synced $formatted screen time from your phone."
                }
            } else if (showFeedback) {
                _actionMessage.value = "No phone usage recorded for ${DateUtils.formatShortDate(dateKey)} yet."
            }
        }
    }

    // --- Voice Memos & Speech-to-Text Dictation ---

    fun startVoiceMemoRecording(context: Context) {
        val dateKey = _selectedDateKey.value
        voiceMemoManager.startRecording(context, dateKey).onFailure { err ->
            _actionMessage.value = err.localizedMessage ?: "Couldn't start voice recording."
        }
    }

    fun stopAndSaveVoiceMemo() {
        val memo = voiceMemoManager.stopAndSaveRecording()
        if (memo == null) {
            _actionMessage.value = "Recording was too short to save."
            return
        }
        updateDraft { entry ->
            entry.copy(voiceMemos = (listOf(memo) + entry.voiceMemos).take(20))
        }
        saveCurrentDraftNow()
        _actionMessage.value = "Voice memo saved."
    }

    fun cancelVoiceMemoRecording() {
        voiceMemoManager.cancelRecording()
    }

    fun toggleVoiceMemoPlayback(context: Context, memo: VoiceMemoItem) {
        val ok = voiceMemoManager.togglePlayback(context, memo)
        if (!ok) {
            _actionMessage.value = "Voice memo audio file isn't available on this device."
        }
    }

    fun deleteVoiceMemo(context: Context, memo: VoiceMemoItem) {
        if (voicePlaybackState.value.playingMemoId == memo.id) {
            voiceMemoManager.stopPlayback()
        }
        voiceMemoManager.deleteMemoFile(context, memo.filePath)
        updateDraft { entry ->
            entry.copy(voiceMemos = entry.voiceMemos.filterNot { it.id == memo.id })
        }
        saveCurrentDraftNow()
        _actionMessage.value = "Voice memo deleted."
    }

    fun appendDictatedTextToDiary(spokenText: String) {
        val clean = spokenText.trim()
        if (clean.isEmpty()) return
        updateDraft { entry ->
            val separator = when {
                entry.diaryText.isBlank() -> ""
                entry.diaryText.endsWith("\n") || entry.diaryText.endsWith(" ") -> ""
                else -> " "
            }
            entry.copy(diaryText = (entry.diaryText + separator + clean).take(20_000))
        }
    }

    fun appendDictatedTextToReflection(spokenText: String) {
        val clean = spokenText.trim()
        if (clean.isEmpty()) return
        updateDraft { entry ->
            val separator = when {
                entry.journalText.isBlank() -> ""
                entry.journalText.endsWith("\n") || entry.journalText.endsWith(" ") -> ""
                else -> " "
            }
            entry.copy(journalText = (entry.journalText + separator + clean).take(4000))
        }
    }

    // --- Emoji Moods, Custom Moods & Life Score Templates ---

    fun selectMoodForCurrentDay(option: MoodOption) {
        updateDraft { entry ->
            val isSame = entry.moodEmoji == option.emoji &&
                entry.moodLabel.equals(option.label, ignoreCase = true)
            if (isSame) {
                entry.copy(moodScore = 0L, moodEmoji = "", moodLabel = "")
            } else {
                entry.copy(
                    moodScore = option.score.coerceIn(1L, 5L),
                    moodEmoji = option.emoji,
                    moodLabel = option.label
                )
            }
        }
    }

    fun addCustomMood(option: MoodOption) {
        viewModelScope.launch {
            val existing = backupPrefs.value.resolvedCustomMoods()
            val updated = (existing.filterNot { it.id == option.id } + option.copy(isCustom = true)).take(24)
            preferencesStore.setCustomMoods(updated)
            selectMoodForCurrentDay(option)
            _actionMessage.value = "Added custom mood ${option.emoji} ${option.label}."
        }
    }

    fun deleteCustomMood(moodId: String) {
        viewModelScope.launch {
            val existing = backupPrefs.value.resolvedCustomMoods()
            val removed = existing.firstOrNull { it.id == moodId }
            val updated = existing.filterNot { it.id == moodId }
            preferencesStore.setCustomMoods(updated)
            if (removed != null) {
                _actionMessage.value = "Removed custom mood ${removed.emoji} ${removed.label}."
            }
        }
    }

    fun applyLifeScoreTemplate(template: LifeScoreTemplate) {
        viewModelScope.launch {
            preferencesStore.setActiveLifeScoreTemplate(template.id, template.weights)
            val currentDraft = _draftEntry.value
            val shouldApplyPrompt = template.diaryPrompt.isNotBlank() && currentDraft.journalText.isBlank()
            val shouldApplyMood = template.suggestedMoodEmoji.isNotBlank() &&
                currentDraft.moodScore == 0L &&
                currentDraft.moodEmoji.isBlank()
            if (shouldApplyPrompt || shouldApplyMood) {
                val matchedMood = backupPrefs.value.resolvedAllMoods().firstOrNull {
                    it.emoji == template.suggestedMoodEmoji &&
                        it.label.equals(template.suggestedMoodLabel, ignoreCase = true)
                }
                updateDraft { entry ->
                    entry.copy(
                        promptQuestion = if (shouldApplyPrompt) template.diaryPrompt.take(200) else entry.promptQuestion,
                        moodScore = if (shouldApplyMood) (matchedMood?.score ?: 3L) else entry.moodScore,
                        moodEmoji = if (shouldApplyMood) template.suggestedMoodEmoji else entry.moodEmoji,
                        moodLabel = if (shouldApplyMood) template.suggestedMoodLabel else entry.moodLabel
                    )
                }
            }
            _actionMessage.value = "Applied ${template.emoji} ${template.name} template."
        }
    }

    fun saveCustomLifeScoreTemplate(template: LifeScoreTemplate) {
        viewModelScope.launch {
            val existing = backupPrefs.value.resolvedCustomTemplates()
            val cleanTemplate = template.copy(isCustom = true)
            val updated = (existing.filterNot { it.id == cleanTemplate.id } + cleanTemplate).take(20)
            preferencesStore.setCustomLifeScoreTemplates(updated)
            applyLifeScoreTemplate(cleanTemplate)
        }
    }

    fun deleteCustomLifeScoreTemplate(templateId: String) {
        viewModelScope.launch {
            val existing = backupPrefs.value.resolvedCustomTemplates()
            val removed = existing.firstOrNull { it.id == templateId }
            val updated = existing.filterNot { it.id == templateId }
            preferencesStore.setCustomLifeScoreTemplates(updated)
            if (backupPrefs.value.activeLifeScoreTemplateId == templateId) {
                val fallback = LifeScoreTemplateCatalog.builtInTemplates.first()
                preferencesStore.setActiveLifeScoreTemplate(fallback.id, fallback.weights)
            }
            if (removed != null) {
                _actionMessage.value = "Deleted template ${removed.emoji} ${removed.name}."
            }
        }
    }

    // --- Customized App Theme Picker ---

    fun setAppThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesStore.setAppThemeMode(mode.name)
        }
    }

    fun setAppThemePreset(preset: AppThemePreset) {
        viewModelScope.launch {
            preferencesStore.setAppThemePreset(preset.name)
        }
    }

    fun setCustomThemeAccentHex(hex: String) {
        viewModelScope.launch {
            preferencesStore.setCustomThemeAccentHex(hex)
            if (backupPrefs.value.appThemePreset != AppThemePreset.CUSTOM.name) {
                preferencesStore.setAppThemePreset(AppThemePreset.CUSTOM.name)
            }
        }
    }

    fun setAppFontStyle(style: AppFontStyle) {
        viewModelScope.launch {
            preferencesStore.setAppFontStyle(style.name)
        }
    }

    fun setAppWallpaperPreset(preset: AppWallpaperPreset) {
        viewModelScope.launch {
            preferencesStore.setAppWallpaperPreset(preset.name)
        }
    }

    fun importCustomWallpaper(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = AppWallpaperStorage.importWallpaperFromUri(context, uri)
            result.fold(
                onSuccess = { path ->
                    preferencesStore.setCustomWallpaperPath(path)
                    preferencesStore.setAppWallpaperPreset(AppWallpaperPreset.CUSTOM_PHOTO.name)
                    _actionMessage.value = "Custom wallpaper applied."
                },
                onFailure = {
                    _actionMessage.value = "Couldn't load that photo as wallpaper. Please try another image."
                }
            )
        }
    }

    fun clearCustomWallpaper() {
        viewModelScope.launch {
            AppWallpaperStorage.deleteWallpaperFile(backupPrefs.value.customWallpaperPath)
            preferencesStore.setCustomWallpaperPath("")
            if (backupPrefs.value.appWallpaperPreset == AppWallpaperPreset.CUSTOM_PHOTO.name) {
                preferencesStore.setAppWallpaperPreset(AppWallpaperPreset.NONE.name)
            }
            _actionMessage.value = "Removed custom wallpaper."
        }
    }

    fun setWallpaperOpacity(opacity: Float) {
        viewModelScope.launch {
            preferencesStore.setWallpaperOpacity(opacity)
        }
    }

    // --- Live & Background Auto-Sync (Health Connect, Phone Screen Time, Device Calendar) ---

    private val _isLiveSyncing = MutableStateFlow(false)
    val isLiveSyncing: StateFlow<Boolean> = _isLiveSyncing.asStateFlow()

    fun setAutoSyncIntervalMinutes(context: Context, minutes: Int) {
        viewModelScope.launch {
            val sanitized = when (minutes) {
                0, 5, 15, 30 -> minutes
                else -> 5
            }
            preferencesStore.setAutoSyncIntervalMinutes(sanitized)
            DayleafBackgroundSyncScheduler.syncSchedule(context.applicationContext, sanitized)
            _actionMessage.value = when (sanitized) {
                0 -> "Automatic live & background sync paused."
                5 -> "Live sync every 5 min • Background refresh every 15 min."
                else -> "Live & background auto-sync set to every $sanitized min."
            }
            if (sanitized > 0) {
                syncAllIntegrationsNow(context, silent = true)
            }
        }
    }

    fun setAutoSyncCalendarToTodos(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAutoSyncCalendarToTodos(enabled)
            if (enabled) {
                syncAllIntegrationsNow(context, silent = true)
            }
        }
    }

    fun syncAllIntegrationsNow(context: Context, silent: Boolean = true) {
        if (_isLiveSyncing.value) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            _isLiveSyncing.value = true
            try {
                val availability = healthManager.getAvailability()
                val granted = healthManager.getGrantedPermissions()
                val bgSupported = healthManager.isBackgroundReadSupported()
                _healthStatus.value = _healthStatus.value.copy(
                    availability = availability,
                    grantedPermissions = granted,
                    requiredPermissionCount = healthManager.requiredPermissions.size,
                    installedTrackerApps = healthManager.detectInstalledTrackerApps(),
                    backgroundReadSupported = bgSupported
                )

                val result = DayleafAutoSyncEngine.runSyncForToday(
                    context = appContext,
                    isBackground = false,
                    autoImportCalendarTodos = backupPrefs.value.autoSyncCalendarToTodos
                )

                _hasCalendarPermission.value = result.hasCalendarPermission
                val syncedHealthSources = result.healthSnapshot?.sources.orEmpty()
                if (syncedHealthSources.isNotEmpty()) {
                    _healthStatus.value = _healthStatus.value.copy(lastSyncedSources = syncedHealthSources)
                }

                if (_selectedDateKey.value == result.dateKey) {
                    _screenTimeSummary.value = result.screenTimeSummary
                    _calendarEventsForSelectedDate.value = result.calendarEvents

                    val updated = result.updatedEntry
                    if (updated != null && _draftEntry.value.dateKey == result.dateKey) {
                        val currentDraft = _draftEntry.value
                        val existingCalendarIds = currentDraft.dailyTodos
                            .mapNotNull { it.sourceCalendarEventId.takeIf { id -> id.isNotBlank() } }
                            .toSet()
                        val newCalendarTodos = updated.dailyTodos.filter { todo ->
                            todo.sourceCalendarEventId.isNotBlank() && todo.sourceCalendarEventId !in existingCalendarIds
                        }
                        _draftEntry.value = currentDraft.copy(
                            screenTimeMinutes = maxOf(currentDraft.screenTimeMinutes, updated.screenTimeMinutes),
                            stepsCount = maxOf(currentDraft.stepsCount, updated.stepsCount),
                            sleepHours = if (currentDraft.sleepHours > 0.0) currentDraft.sleepHours else updated.sleepHours,
                            exerciseMinutes = maxOf(currentDraft.exerciseMinutes, updated.exerciseMinutes),
                            exerciseType = if (currentDraft.exerciseType.isBlank()) updated.exerciseType else currentDraft.exerciseType,
                            restingHeartRate = if (currentDraft.restingHeartRate > 0L) currentDraft.restingHeartRate else updated.restingHeartRate,
                            periodFlow = if (currentDraft.periodFlow != PeriodFlow.NONE.name) currentDraft.periodFlow else updated.periodFlow,
                            healthSyncSources = (currentDraft.healthSyncSources + updated.healthSyncSources).distinct().take(8),
                            dailyTodos = currentDraft.dailyTodos + newCalendarTodos
                        )
                    }
                } else {
                    refreshScreenTimeStatus(appContext, autoFillIfEmpty = true)
                    refreshCalendarForSelectedDate(appContext, showFeedback = false)
                }

                if (result.entryChanged) {
                    onRefreshWidgets()
                    triggerSilentDriveAutoBackupIfReady()
                }

                if (!silent) {
                    _actionMessage.value = if (result.syncedLabels.isEmpty()) {
                        "Connect Health Connect, Usage Access, or Calendar below to enable live sync."
                    } else {
                        "Live synced: ${result.syncedLabels.joinToString(", ")}."
                    }
                }
            } finally {
                _isLiveSyncing.value = false
            }
        }
    }

    // --- Undo, Gentle Feedback, Dashboard Cards & Starter Trackers ---

    fun emitUndo(message: String, onUndo: () -> Unit) {
        _undoEvent.value = UndoActionEvent(message = message, onUndo = onUndo)
    }

    fun clearUndoEvent() {
        _undoEvent.value = null
    }

    fun setGentleFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setGentleFeedbackEnabled(enabled) }
    }

    fun moveDashboardCard(card: DashboardCardId, delta: Int) {
        viewModelScope.launch {
            val current = backupPrefs.value.resolvedDashboardCardOrder().toMutableList()
            val idx = current.indexOf(card)
            val target = idx + delta
            if (idx >= 0 && target in current.indices) {
                val item = current.removeAt(idx)
                current.add(target, item)
                preferencesStore.setDashboardCardOrder(current)
            }
        }
    }

    fun toggleDashboardCardPinned(card: DashboardCardId) {
        viewModelScope.launch { preferencesStore.toggleDashboardCardPinned(card) }
    }

    fun setDashboardCardVisible(card: DashboardCardId, visible: Boolean) {
        viewModelScope.launch { preferencesStore.setDashboardCardVisible(card, visible) }
    }

    fun resetDashboardCardCustomization() {
        viewModelScope.launch {
            preferencesStore.resetDashboardCardCustomization()
            _actionMessage.value = "Dashboard cards reset to default layout."
        }
    }

    fun markFeatureHintSeen(hintId: String) {
        viewModelScope.launch { preferencesStore.markFeatureHintSeen(hintId) }
    }

    fun applyStarterTrackersAndFinishOnboarding(selectedTiles: Set<JournalTileId>) {
        viewModelScope.launch {
            if (selectedTiles.isNotEmpty()) {
                val allTiles = JournalTileId.defaultOrder
                allTiles.forEach { tile ->
                    preferencesStore.setJournalTileVisible(tile, tile in selectedTiles)
                }
            }
            preferencesStore.setTutorialCompleted(true)
        }
    }

    // --- Quick-Add Anywhere Helpers (with Undo) ---

    fun quickAddWaterWithUndo(delta: Long = 1L) {
        val todayKey = DateUtils.todayKey()
        val prev = if (_draftEntry.value.dateKey == todayKey) {
            _draftEntry.value
        } else {
            entriesState.value.firstOrNull { it.dateKey == todayKey } ?: DailyEntry.blankFor(todayKey)
        }
        val nextCount = (prev.waterGlasses + delta).coerceIn(0L, 30L)
        if (nextCount == prev.waterGlasses) return
        val updated = prev.copy(waterGlasses = nextCount)
        if (_draftEntry.value.dateKey == todayKey) {
            updateDraft { it.copy(waterGlasses = nextCount) }
        } else {
            viewModelScope.launch { repository.saveDailyEntry(updated); onRefreshWidgets() }
        }
        emitUndo("Water updated to $nextCount glasses") {
            if (_draftEntry.value.dateKey == todayKey) {
                updateDraft { it.copy(waterGlasses = prev.waterGlasses) }
            } else {
                viewModelScope.launch { repository.saveDailyEntry(prev); onRefreshWidgets() }
            }
        }
    }

    fun quickAppendDiaryNote(note: String) {
        val clean = note.trim()
        if (clean.isEmpty()) return
        val todayKey = DateUtils.todayKey()
        val prev = if (_draftEntry.value.dateKey == todayKey) {
            _draftEntry.value
        } else {
            entriesState.value.firstOrNull { it.dateKey == todayKey } ?: DailyEntry.blankFor(todayKey)
        }
        val joined = if (prev.diaryText.isBlank()) clean else "${prev.diaryText.trimEnd()}\n\n$clean"
        if (_draftEntry.value.dateKey == todayKey) {
            updateDraft { it.copy(diaryText = joined) }
            saveCurrentDraftNow()
        } else {
            viewModelScope.launch {
                repository.saveDailyEntry(prev.copy(diaryText = joined))
                onRefreshWidgets()
            }
        }
        _actionMessage.value = "Added note to today's diary."
    }

    // --- Life Spaces Extensions: Time Capsules, People Log, Trips, Renewals, Focus Timer ---

    private fun updateLifeExtensions(transform: (LifeExtensionsBundle) -> LifeExtensionsBundle) {
        viewModelScope.launch {
            val updated = transform(lifeExtensionsState.value)
            repository.saveLifeExtensions(updated)
            triggerSilentDriveAutoBackupIfReady()
        }
    }

    fun saveTimeCapsule(letter: TimeCapsuleLetter) {
        val cleanTitle = letter.title.trim().take(120).ifBlank { "Letter to Future Me" }
        val normalized = letter.copy(
            id = letter.id.ifBlank { UUID.randomUUID().toString() },
            title = cleanTitle
        )
        updateLifeExtensions { b ->
            val filtered = b.timeCapsules.filterNot { it.id == normalized.id }
            b.copy(timeCapsules = listOf(normalized) + filtered)
        }
        _actionMessage.value = "Time capsule sealed until ${DateUtils.formatShortDate(normalized.unlockDateKey)}."
    }

    fun markTimeCapsuleOpened(id: String) {
        updateLifeExtensions { b ->
            b.copy(timeCapsules = b.timeCapsules.map { c ->
                if (c.id == id && c.openedAtMillis == 0L) c.copy(openedAtMillis = System.currentTimeMillis()) else c
            })
        }
    }

    fun deleteTimeCapsule(id: String) {
        val existing = lifeExtensionsState.value.timeCapsules.firstOrNull { it.id == id } ?: return
        updateLifeExtensions { b -> b.copy(timeCapsules = b.timeCapsules.filterNot { it.id == id }) }
        emitUndo("Removed letter \"${existing.title}\"") {
            updateLifeExtensions { b -> b.copy(timeCapsules = listOf(existing) + b.timeCapsules) }
        }
    }

    fun savePersonContact(person: PersonContactLog) {
        val cleanName = person.name.trim().take(80)
        if (cleanName.isEmpty()) return
        val normalized = person.copy(
            id = person.id.ifBlank { UUID.randomUUID().toString() },
            name = cleanName
        )
        updateLifeExtensions { b ->
            val filtered = b.peopleLogs.filterNot { it.id == normalized.id }
            b.copy(peopleLogs = listOf(normalized) + filtered)
        }
        _actionMessage.value = "Saved $cleanName to your People Log."
    }

    fun logHangoutWithPerson(personId: String, note: String = "") {
        val today = DateUtils.todayKey()
        updateLifeExtensions { b ->
            b.copy(peopleLogs = b.peopleLogs.map { p ->
                if (p.id == personId) {
                    val mergedNote = if (note.isNotBlank()) note.trim().take(400) else p.notes
                    p.copy(
                        lastSeenDateKey = today,
                        hangoutCount = p.hangoutCount + 1,
                        notes = mergedNote
                    )
                } else p
            })
        }
        _actionMessage.value = "Logged catch-up for today."
    }

    fun deletePersonContact(personId: String) {
        val existing = lifeExtensionsState.value.peopleLogs.firstOrNull { it.id == personId } ?: return
        updateLifeExtensions { b -> b.copy(peopleLogs = b.peopleLogs.filterNot { it.id == personId }) }
        emitUndo("Removed ${existing.name}") {
            updateLifeExtensions { b -> b.copy(peopleLogs = listOf(existing) + b.peopleLogs) }
        }
    }

    fun saveTripStory(trip: TripStory) {
        val cleanName = trip.name.trim().take(100)
        if (cleanName.isEmpty()) return
        val normalized = trip.copy(
            id = trip.id.ifBlank { UUID.randomUUID().toString() },
            name = cleanName,
            endDateKey = if (trip.endDateKey < trip.startDateKey) trip.startDateKey else trip.endDateKey
        )
        updateLifeExtensions { b ->
            val filtered = b.trips.filterNot { it.id == normalized.id }
            b.copy(trips = (listOf(normalized) + filtered).sortedByDescending { it.startDateKey })
        }
        _actionMessage.value = "Saved trip \"${normalized.name}\"."
    }

    fun deleteTripStory(tripId: String) {
        val existing = lifeExtensionsState.value.trips.firstOrNull { it.id == tripId } ?: return
        updateLifeExtensions { b -> b.copy(trips = b.trips.filterNot { it.id == tripId }) }
        emitUndo("Removed trip \"${existing.name}\"") {
            updateLifeExtensions { b -> b.copy(trips = listOf(existing) + b.trips) }
        }
    }

    fun saveRenewalDocument(doc: RenewalDocument) {
        val cleanTitle = doc.title.trim().take(100)
        if (cleanTitle.isEmpty()) return
        val normalized = doc.copy(
            id = doc.id.ifBlank { UUID.randomUUID().toString() },
            title = cleanTitle
        )
        updateLifeExtensions { b ->
            val filtered = b.renewalDocuments.filterNot { it.id == normalized.id }
            b.copy(renewalDocuments = (listOf(normalized) + filtered).sortedBy { it.expiryDateKey })
        }
        _actionMessage.value = "Tracking renewal for \"${normalized.title}\"."
    }

    fun deleteRenewalDocument(docId: String) {
        val existing = lifeExtensionsState.value.renewalDocuments.firstOrNull { it.id == docId } ?: return
        updateLifeExtensions { b -> b.copy(renewalDocuments = b.renewalDocuments.filterNot { it.id == docId }) }
        emitUndo("Removed \"${existing.title}\"") {
            updateLifeExtensions { b -> b.copy(renewalDocuments = listOf(existing) + b.renewalDocuments) }
        }
    }

    fun completeFocusSession(activity: FocusActivityType, durationMinutes: Int, note: String = "") {
        val mins = durationMinutes.coerceIn(1, 300)
        val todayKey = DateUtils.todayKey()
        val session = FocusSessionLog(
            dateKey = todayKey,
            activity = activity.name,
            durationMinutes = mins,
            note = note.trim().take(200)
        )
        updateLifeExtensions { b ->
            b.copy(focusSessions = (listOf(session) + b.focusSessions).take(300))
        }
        // Auto-log into today's journal entry!
        val applyToEntry: (DailyEntry) -> DailyEntry = { entry ->
            when (activity) {
                FocusActivityType.READING -> entry.copy(
                    readingMinutes = (entry.readingMinutes + mins).coerceAtMost(600L),
                    focusMinutes = (entry.focusMinutes + mins).coerceAtMost(960L)
                )
                FocusActivityType.MEDITATION -> entry.copy(
                    focusMinutes = (entry.focusMinutes + mins).coerceAtMost(960L),
                    calmScore = if (entry.calmScore == 0L) 4L else entry.calmScore
                )
                else -> entry.copy(
                    focusMinutes = (entry.focusMinutes + mins).coerceAtMost(960L)
                )
            }
        }
        if (_draftEntry.value.dateKey == todayKey) {
            updateDraft(applyToEntry)
            saveCurrentDraftNow()
        } else {
            viewModelScope.launch {
                val base = entriesState.value.firstOrNull { it.dateKey == todayKey } ?: DailyEntry.blankFor(todayKey)
                repository.saveDailyEntry(applyToEntry(base))
                onRefreshWidgets()
            }
        }
        _actionMessage.value = "Logged ${mins}m of ${activity.label} to today's journal."
    }

    fun completeAppTutorial() {
        viewModelScope.launch {
            preferencesStore.setTutorialCompleted(true)
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    override fun onCleared() {
        voiceMemoManager.release()
        super.onCleared()
    }

    private companion object {
        const val TAG = "LifeTrackerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
