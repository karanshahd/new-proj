package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.DashboardCardId
import com.example.data.JournalTileId
import com.example.data.LifeScoreTemplate
import com.example.data.LifeScoreTemplateCatalog
import com.example.data.MedicineTimeOfDay
import com.example.data.MoodCatalog
import com.example.data.MoodOption
import com.example.data.ScoreMetricKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.backupDataStore: DataStore<Preferences> by preferencesDataStore(name = "dayleaf_backup_prefs")

data class BackupPreferences(
    val onboardingCompleted: Boolean = false,
    val connectedEmail: String? = null,
    val connectedName: String? = null,
    val lastBackupEpochMs: Long = 0L,
    val autoBackupEnabled: Boolean = true,
    val savedLocationName: String = "",
    val savedLatitude: Double = Double.NaN,
    val savedLongitude: Double = Double.NaN,
    val lastHealthSyncEpochMs: Long = 0L,
    val privacyLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false,
    val hideInRecents: Boolean = true,
    val autoLockDelaySeconds: Long = 60L,
    // Journal-specific settings
    val journalShowWeatherStrip: Boolean = true,
    val journalShowGuidedCheckIn: Boolean = true,
    val journalShowReflectionTile: Boolean = true,
    val journalTileOrderCsv: String = "",
    val journalHiddenTilesCsv: String = "",
    // Dashboard-specific settings
    val dashboardShowWeatherCard: Boolean = true,
    val dashboardShowLifeScore: Boolean = true,
    val dashboardShowActionableTips: Boolean = true,
    val dashboardShowWeeklyDigest: Boolean = true,
    val dashboardShowDailyPrompt: Boolean = true,
    val dashboardShowSpendingSection: Boolean = true,
    val dashboardDefaultPeriod: String = "WEEK",
    val lifeScoreWeightsCsv: String = "",
    // Smart Reminder settings
    val medicineRemindersEnabled: Boolean = false,
    val habitReminderEnabled: Boolean = false,
    val morningReminderHour: Int = 8,
    val afternoonReminderHour: Int = 13,
    val eveningReminderHour: Int = 19,
    val bedtimeReminderHour: Int = 21,
    val habitReminderHour: Int = 20,
    val showWelcomeSplash: Boolean = true,
    val customMoodsJson: String = "",
    val lifeScoreTemplatesJson: String = "",
    val activeLifeScoreTemplateId: String = "tpl_balanced",
    val tutorialCompleted: Boolean = false,
    val appThemeMode: String = "SYSTEM",
    val appThemePreset: String = "FOREST_SAGE",
    val customThemeAccentHex: String = "#3A6B52",
    val appFontStyle: String = "EDITORIAL",
    val appWallpaperPreset: String = "NONE",
    val customWallpaperPath: String = "",
    val wallpaperOpacity: Float = 0.28f,
    val autoDetectPlacesEnabled: Boolean = false,
    val autoDetectMinDwellMinutes: Int = 15,
    val pendingStayAnchorJson: String = "",
    // Live & Background Auto-Sync (Health Connect, Phone Screen Time, Device Calendar)
    val autoSyncIntervalMinutes: Int = 5,
    val autoSyncCalendarToTodos: Boolean = true,
    val lastAutoSyncEpochMs: Long = 0L,
    val lastAutoSyncSummary: String = "",
    // Security, Widget Privacy, Feedback & Dashboard Arrangement
    val pinFailedAttempts: Int = 0,
    val pinLockoutUntilEpochMs: Long = 0L,
    val hideWidgetsWhenLocked: Boolean = false,
    val gentleFeedbackEnabled: Boolean = true,
    val dashboardCardOrderCsv: String = "",
    val dashboardPinnedCardsCsv: String = "",
    val dashboardHiddenCardsCsv: String = "",
    val seenFeatureHintsCsv: String = "",
    // Modular Home Screen Layout
    val homeSectionOrderCsv: String = "",
    val homeHiddenSectionsCsv: String = "",
    val homeCompactSectionsCsv: String = "",
    val homeQuickActionsCsv: String = "",
    // Actionable Notifications & Quiet Hours
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val hydrationReminderEnabled: Boolean = false,
    val hydrationReminderHour: Int = 11,
    val moodReminderEnabled: Boolean = false,
    val moodReminderHour: Int = 18,
    val journalReminderEnabled: Boolean = false,
    val journalReminderHour: Int = 21,
    val languageReminderEnabled: Boolean = false,
    val languageReminderHour: Int = 9,
    val nutritionReminderEnabled: Boolean = false,
    val nutritionReminderHour: Int = 13,
    val hideNotificationDetailsWhenLocked: Boolean = true
) {
    val isGoogleConnected: Boolean
        get() = !connectedEmail.isNullOrBlank()

    val hasSavedLocation: Boolean
        get() = !savedLatitude.isNaN() && !savedLongitude.isNaN()

    val hasPinConfigured: Boolean
        get() = pinHash.isNotBlank() && pinSalt.isNotBlank()

    fun resolvedTileOrder(includeCycle: Boolean): List<JournalTileId> {
        val parsed = journalTileOrderCsv
            .split(",")
            .mapNotNull { JournalTileId.fromRaw(it) }
            .filterNot { it == JournalTileId.DIARY }
            .distinct()
        val combined = (parsed + JournalTileId.defaultOrder.filterNot { it in parsed })
            .filterNot { it == JournalTileId.DIARY }
        return if (includeCycle) combined else combined.filterNot { it == JournalTileId.CYCLE }
    }

    fun hiddenTileIds(): Set<JournalTileId> {
        val set = journalHiddenTilesCsv
            .split(",")
            .mapNotNull { JournalTileId.fromRaw(it) }
            .toMutableSet()
        if (!journalShowReflectionTile) {
            set.add(JournalTileId.REFLECTION)
        }
        return set
    }

    fun visibleOrderedTiles(includeCycle: Boolean): List<JournalTileId> {
        val hidden = hiddenTileIds()
        return resolvedTileOrder(includeCycle).filterNot { it in hidden }
    }

    fun reminderHourFor(slot: MedicineTimeOfDay): Int = when (slot) {
        MedicineTimeOfDay.MORNING -> morningReminderHour.coerceIn(5, 11)
        MedicineTimeOfDay.AFTERNOON -> afternoonReminderHour.coerceIn(11, 16)
        MedicineTimeOfDay.EVENING -> eveningReminderHour.coerceIn(16, 21)
        MedicineTimeOfDay.BEDTIME -> bedtimeReminderHour.coerceIn(19, 23)
    }

    fun resolvedLifeScoreWeights(): Map<ScoreMetricKey, Int> =
        ScoreMetricKey.parseWeightsCsv(lifeScoreWeightsCsv)

    fun resolvedCustomMoods(): List<MoodOption> =
        MoodCatalog.decodeCustomMoods(customMoodsJson)

    fun resolvedAllMoods(): List<MoodOption> =
        MoodCatalog.builtInMoods + resolvedCustomMoods()

    fun resolvedCustomTemplates(): List<LifeScoreTemplate> =
        LifeScoreTemplateCatalog.decodeCustomTemplates(lifeScoreTemplatesJson)

    fun resolvedAllTemplates(): List<LifeScoreTemplate> =
        LifeScoreTemplateCatalog.builtInTemplates + resolvedCustomTemplates()

    fun resolvedActiveTemplate(): LifeScoreTemplate? =
        resolvedAllTemplates().firstOrNull { it.id == activeLifeScoreTemplateId }

    fun resolvedDashboardCardOrder(): List<DashboardCardId> {
        val parsed = dashboardCardOrderCsv.split(",").mapNotNull { DashboardCardId.fromRaw(it) }.distinct()
        return parsed + DashboardCardId.defaultOrder.filterNot { it in parsed }
    }

    fun pinnedDashboardCards(): Set<DashboardCardId> =
        dashboardPinnedCardsCsv.split(",").mapNotNull { DashboardCardId.fromRaw(it) }.toSet()

    fun resolvedPinnedDashboardCards(): Set<DashboardCardId> = pinnedDashboardCards()

    fun hiddenDashboardCards(): Set<DashboardCardId> =
        dashboardHiddenCardsCsv.split(",").mapNotNull { DashboardCardId.fromRaw(it) }.toSet()

    fun resolvedHiddenDashboardCards(): Set<DashboardCardId> = hiddenDashboardCards()

    fun resolvedSeenHints(): Set<String> =
        seenFeatureHintsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun hasSeenHint(hintId: String): Boolean =
        seenFeatureHintsCsv.split(",").any { it.trim().equals(hintId, ignoreCase = true) }
}

class BackupPreferencesStore(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CONNECTED_EMAIL = stringPreferencesKey("connected_email")
        val CONNECTED_NAME = stringPreferencesKey("connected_name")
        val LAST_BACKUP_EPOCH_MS = longPreferencesKey("last_backup_epoch_ms")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val SAVED_LOCATION_NAME = stringPreferencesKey("saved_location_name")
        val SAVED_LATITUDE = doublePreferencesKey("saved_latitude")
        val SAVED_LONGITUDE = doublePreferencesKey("saved_longitude")
        val LAST_HEALTH_SYNC_EPOCH_MS = longPreferencesKey("last_health_sync_epoch_ms")
        val PRIVACY_LOCK_ENABLED = booleanPreferencesKey("privacy_lock_enabled")
        val PIN_HASH = stringPreferencesKey("privacy_pin_hash")
        val PIN_SALT = stringPreferencesKey("privacy_pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("privacy_biometric_enabled")
        val HIDE_IN_RECENTS = booleanPreferencesKey("privacy_hide_in_recents")
        val AUTO_LOCK_DELAY_SEC = longPreferencesKey("privacy_auto_lock_delay_sec")
        val JOURNAL_SHOW_WEATHER = booleanPreferencesKey("journal_show_weather")
        val JOURNAL_SHOW_GUIDED = booleanPreferencesKey("journal_show_guided")
        val JOURNAL_SHOW_REFLECTION = booleanPreferencesKey("journal_show_reflection")
        val JOURNAL_TILE_ORDER_CSV = stringPreferencesKey("journal_tile_order_csv")
        val JOURNAL_HIDDEN_TILES_CSV = stringPreferencesKey("journal_hidden_tiles_csv")
        val DASHBOARD_SHOW_WEATHER = booleanPreferencesKey("dashboard_show_weather")
        val DASHBOARD_SHOW_LIFE_SCORE = booleanPreferencesKey("dashboard_show_life_score")
        val DASHBOARD_SHOW_TIPS = booleanPreferencesKey("dashboard_show_tips")
        val DASHBOARD_SHOW_WEEKLY_DIGEST = booleanPreferencesKey("dashboard_show_weekly_digest")
        val DASHBOARD_SHOW_PROMPT = booleanPreferencesKey("dashboard_show_prompt")
        val DASHBOARD_SHOW_SPENDING = booleanPreferencesKey("dashboard_show_spending")
        val DASHBOARD_DEFAULT_PERIOD = stringPreferencesKey("dashboard_default_period")
        val LIFE_SCORE_WEIGHTS_CSV = stringPreferencesKey("life_score_weights_csv")
        val MEDICINE_REMINDERS_ENABLED = booleanPreferencesKey("medicine_reminders_enabled")
        val HABIT_REMINDER_ENABLED = booleanPreferencesKey("habit_reminder_enabled")
        val MORNING_REMINDER_HOUR = intPreferencesKey("morning_reminder_hour")
        val AFTERNOON_REMINDER_HOUR = intPreferencesKey("afternoon_reminder_hour")
        val EVENING_REMINDER_HOUR = intPreferencesKey("evening_reminder_hour")
        val BEDTIME_REMINDER_HOUR = intPreferencesKey("bedtime_reminder_hour")
        val HABIT_REMINDER_HOUR = intPreferencesKey("habit_reminder_hour")
        val SHOW_WELCOME_SPLASH = booleanPreferencesKey("show_welcome_splash")
        val CUSTOM_MOODS_JSON = stringPreferencesKey("custom_moods_json")
        val LIFE_SCORE_TEMPLATES_JSON = stringPreferencesKey("life_score_templates_json")
        val ACTIVE_LIFE_SCORE_TEMPLATE_ID = stringPreferencesKey("active_life_score_template_id")
        val TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val APP_THEME_PRESET = stringPreferencesKey("app_theme_preset")
        val CUSTOM_THEME_ACCENT_HEX = stringPreferencesKey("custom_theme_accent_hex")
        val APP_FONT_STYLE = stringPreferencesKey("app_font_style")
        val APP_WALLPAPER_PRESET = stringPreferencesKey("app_wallpaper_preset")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val WALLPAPER_OPACITY = floatPreferencesKey("wallpaper_opacity")
        val AUTO_DETECT_PLACES_ENABLED = booleanPreferencesKey("auto_detect_places_enabled")
        val AUTO_DETECT_MIN_DWELL_MINUTES = intPreferencesKey("auto_detect_min_dwell_minutes")
        val PENDING_STAY_ANCHOR_JSON = stringPreferencesKey("pending_stay_anchor_json")
        val AUTO_SYNC_INTERVAL_MINUTES = intPreferencesKey("auto_sync_interval_minutes")
        val AUTO_SYNC_CALENDAR_TO_TODOS = booleanPreferencesKey("auto_sync_calendar_to_todos")
        val LAST_AUTO_SYNC_EPOCH_MS = longPreferencesKey("last_auto_sync_epoch_ms")
        val LAST_AUTO_SYNC_SUMMARY = stringPreferencesKey("last_auto_sync_summary")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_LOCKOUT_UNTIL_EPOCH_MS = longPreferencesKey("pin_lockout_until_epoch_ms")
        val HIDE_WIDGETS_WHEN_LOCKED = booleanPreferencesKey("hide_widgets_when_locked")
        val GENTLE_FEEDBACK_ENABLED = booleanPreferencesKey("gentle_feedback_enabled")
        val DASHBOARD_CARD_ORDER_CSV = stringPreferencesKey("dashboard_card_order_csv")
        val DASHBOARD_PINNED_CARDS_CSV = stringPreferencesKey("dashboard_pinned_cards_csv")
        val DASHBOARD_HIDDEN_CARDS_CSV = stringPreferencesKey("dashboard_hidden_cards_csv")
        val SEEN_FEATURE_HINTS_CSV = stringPreferencesKey("seen_feature_hints_csv")
        val HOME_SECTION_ORDER_CSV = stringPreferencesKey("home_section_order_csv")
        val HOME_HIDDEN_SECTIONS_CSV = stringPreferencesKey("home_hidden_sections_csv")
        val HOME_COMPACT_SECTIONS_CSV = stringPreferencesKey("home_compact_sections_csv")
        val HOME_QUICK_ACTIONS_CSV = stringPreferencesKey("home_quick_actions_csv")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val HYDRATION_REMINDER_ENABLED = booleanPreferencesKey("hydration_reminder_enabled")
        val HYDRATION_REMINDER_HOUR = intPreferencesKey("hydration_reminder_hour")
        val MOOD_REMINDER_ENABLED = booleanPreferencesKey("mood_reminder_enabled")
        val MOOD_REMINDER_HOUR = intPreferencesKey("mood_reminder_hour")
        val JOURNAL_REMINDER_ENABLED = booleanPreferencesKey("journal_reminder_enabled")
        val JOURNAL_REMINDER_HOUR = intPreferencesKey("journal_reminder_hour")
        val LANGUAGE_REMINDER_ENABLED = booleanPreferencesKey("language_reminder_enabled")
        val LANGUAGE_REMINDER_HOUR = intPreferencesKey("language_reminder_hour")
        val NUTRITION_REMINDER_ENABLED = booleanPreferencesKey("nutrition_reminder_enabled")
        val NUTRITION_REMINDER_HOUR = intPreferencesKey("nutrition_reminder_hour")
        val HIDE_NOTIFICATION_DETAILS_WHEN_LOCKED = booleanPreferencesKey("hide_notification_details_when_locked")
    }

    val preferencesFlow: Flow<BackupPreferences> = context.backupDataStore.data.map { prefs ->
        BackupPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            connectedEmail = prefs[Keys.CONNECTED_EMAIL]?.takeIf { it.isNotBlank() },
            connectedName = prefs[Keys.CONNECTED_NAME]?.takeIf { it.isNotBlank() },
            lastBackupEpochMs = prefs[Keys.LAST_BACKUP_EPOCH_MS] ?: 0L,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            savedLocationName = prefs[Keys.SAVED_LOCATION_NAME].orEmpty(),
            savedLatitude = prefs[Keys.SAVED_LATITUDE] ?: Double.NaN,
            savedLongitude = prefs[Keys.SAVED_LONGITUDE] ?: Double.NaN,
            lastHealthSyncEpochMs = prefs[Keys.LAST_HEALTH_SYNC_EPOCH_MS] ?: 0L,
            privacyLockEnabled = prefs[Keys.PRIVACY_LOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH].orEmpty(),
            pinSalt = prefs[Keys.PIN_SALT].orEmpty(),
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            hideInRecents = prefs[Keys.HIDE_IN_RECENTS] ?: true,
            autoLockDelaySeconds = prefs[Keys.AUTO_LOCK_DELAY_SEC] ?: 60L,
            journalShowWeatherStrip = prefs[Keys.JOURNAL_SHOW_WEATHER] ?: true,
            journalShowGuidedCheckIn = prefs[Keys.JOURNAL_SHOW_GUIDED] ?: true,
            journalShowReflectionTile = prefs[Keys.JOURNAL_SHOW_REFLECTION] ?: true,
            journalTileOrderCsv = prefs[Keys.JOURNAL_TILE_ORDER_CSV].orEmpty(),
            journalHiddenTilesCsv = prefs[Keys.JOURNAL_HIDDEN_TILES_CSV].orEmpty(),
            dashboardShowWeatherCard = prefs[Keys.DASHBOARD_SHOW_WEATHER] ?: true,
            dashboardShowLifeScore = prefs[Keys.DASHBOARD_SHOW_LIFE_SCORE] ?: true,
            dashboardShowActionableTips = prefs[Keys.DASHBOARD_SHOW_TIPS] ?: true,
            dashboardShowWeeklyDigest = prefs[Keys.DASHBOARD_SHOW_WEEKLY_DIGEST] ?: true,
            dashboardShowDailyPrompt = prefs[Keys.DASHBOARD_SHOW_PROMPT] ?: true,
            dashboardShowSpendingSection = prefs[Keys.DASHBOARD_SHOW_SPENDING] ?: true,
            dashboardDefaultPeriod = prefs[Keys.DASHBOARD_DEFAULT_PERIOD] ?: "WEEK",
            lifeScoreWeightsCsv = prefs[Keys.LIFE_SCORE_WEIGHTS_CSV].orEmpty(),
            medicineRemindersEnabled = prefs[Keys.MEDICINE_REMINDERS_ENABLED] ?: false,
            habitReminderEnabled = prefs[Keys.HABIT_REMINDER_ENABLED] ?: false,
            morningReminderHour = prefs[Keys.MORNING_REMINDER_HOUR] ?: 8,
            afternoonReminderHour = prefs[Keys.AFTERNOON_REMINDER_HOUR] ?: 13,
            eveningReminderHour = prefs[Keys.EVENING_REMINDER_HOUR] ?: 19,
            bedtimeReminderHour = prefs[Keys.BEDTIME_REMINDER_HOUR] ?: 21,
            habitReminderHour = prefs[Keys.HABIT_REMINDER_HOUR] ?: 20,
            showWelcomeSplash = prefs[Keys.SHOW_WELCOME_SPLASH] ?: true,
            customMoodsJson = prefs[Keys.CUSTOM_MOODS_JSON].orEmpty(),
            lifeScoreTemplatesJson = prefs[Keys.LIFE_SCORE_TEMPLATES_JSON].orEmpty(),
            activeLifeScoreTemplateId = prefs[Keys.ACTIVE_LIFE_SCORE_TEMPLATE_ID] ?: "tpl_balanced",
            tutorialCompleted = prefs[Keys.TUTORIAL_COMPLETED] ?: false,
            appThemeMode = prefs[Keys.APP_THEME_MODE] ?: "SYSTEM",
            appThemePreset = prefs[Keys.APP_THEME_PRESET] ?: "FOREST_SAGE",
            customThemeAccentHex = prefs[Keys.CUSTOM_THEME_ACCENT_HEX] ?: "#3A6B52",
            appFontStyle = prefs[Keys.APP_FONT_STYLE] ?: "EDITORIAL",
            appWallpaperPreset = prefs[Keys.APP_WALLPAPER_PRESET] ?: "NONE",
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH].orEmpty(),
            wallpaperOpacity = (prefs[Keys.WALLPAPER_OPACITY] ?: 0.28f).coerceIn(0.10f, 0.65f),
            autoDetectPlacesEnabled = prefs[Keys.AUTO_DETECT_PLACES_ENABLED] ?: false,
            autoDetectMinDwellMinutes = (prefs[Keys.AUTO_DETECT_MIN_DWELL_MINUTES] ?: 15).coerceIn(5, 60),
            pendingStayAnchorJson = prefs[Keys.PENDING_STAY_ANCHOR_JSON].orEmpty(),
            autoSyncIntervalMinutes = (prefs[Keys.AUTO_SYNC_INTERVAL_MINUTES] ?: 5).let { raw ->
                when (raw) {
                    0, 5, 15, 30 -> raw
                    else -> 5
                }
            },
            autoSyncCalendarToTodos = prefs[Keys.AUTO_SYNC_CALENDAR_TO_TODOS] ?: true,
            lastAutoSyncEpochMs = prefs[Keys.LAST_AUTO_SYNC_EPOCH_MS] ?: 0L,
            lastAutoSyncSummary = prefs[Keys.LAST_AUTO_SYNC_SUMMARY].orEmpty(),
            pinFailedAttempts = (prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0).coerceAtLeast(0),
            pinLockoutUntilEpochMs = (prefs[Keys.PIN_LOCKOUT_UNTIL_EPOCH_MS] ?: 0L).coerceAtLeast(0L),
            hideWidgetsWhenLocked = prefs[Keys.HIDE_WIDGETS_WHEN_LOCKED] ?: false,
            gentleFeedbackEnabled = prefs[Keys.GENTLE_FEEDBACK_ENABLED] ?: true,
            dashboardCardOrderCsv = prefs[Keys.DASHBOARD_CARD_ORDER_CSV].orEmpty(),
            dashboardPinnedCardsCsv = prefs[Keys.DASHBOARD_PINNED_CARDS_CSV].orEmpty(),
            dashboardHiddenCardsCsv = prefs[Keys.DASHBOARD_HIDDEN_CARDS_CSV].orEmpty(),
            seenFeatureHintsCsv = prefs[Keys.SEEN_FEATURE_HINTS_CSV].orEmpty(),
            homeSectionOrderCsv = prefs[Keys.HOME_SECTION_ORDER_CSV].orEmpty(),
            homeHiddenSectionsCsv = prefs[Keys.HOME_HIDDEN_SECTIONS_CSV].orEmpty(),
            homeCompactSectionsCsv = prefs[Keys.HOME_COMPACT_SECTIONS_CSV].orEmpty(),
            homeQuickActionsCsv = prefs[Keys.HOME_QUICK_ACTIONS_CSV].orEmpty(),
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietStartHour = (prefs[Keys.QUIET_START_HOUR] ?: 22).coerceIn(0, 23),
            quietEndHour = (prefs[Keys.QUIET_END_HOUR] ?: 7).coerceIn(0, 23),
            hydrationReminderEnabled = prefs[Keys.HYDRATION_REMINDER_ENABLED] ?: false,
            hydrationReminderHour = (prefs[Keys.HYDRATION_REMINDER_HOUR] ?: 11).coerceIn(6, 22),
            moodReminderEnabled = prefs[Keys.MOOD_REMINDER_ENABLED] ?: false,
            moodReminderHour = (prefs[Keys.MOOD_REMINDER_HOUR] ?: 18).coerceIn(7, 23),
            journalReminderEnabled = prefs[Keys.JOURNAL_REMINDER_ENABLED] ?: false,
            journalReminderHour = (prefs[Keys.JOURNAL_REMINDER_HOUR] ?: 21).coerceIn(7, 23),
            languageReminderEnabled = prefs[Keys.LANGUAGE_REMINDER_ENABLED] ?: false,
            languageReminderHour = (prefs[Keys.LANGUAGE_REMINDER_HOUR] ?: 9).coerceIn(6, 22),
            nutritionReminderEnabled = prefs[Keys.NUTRITION_REMINDER_ENABLED] ?: false,
            nutritionReminderHour = (prefs[Keys.NUTRITION_REMINDER_HOUR] ?: 13).coerceIn(6, 22),
            hideNotificationDetailsWhenLocked = prefs[Keys.HIDE_NOTIFICATION_DETAILS_WHEN_LOCKED] ?: true
        )
    }

    suspend fun markOnboardingCompleted() {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun setConnectedAccount(email: String, displayName: String?) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.CONNECTED_EMAIL] = email.trim()
            if (!displayName.isNullOrBlank()) {
                prefs[Keys.CONNECTED_NAME] = displayName.trim()
            } else {
                prefs.remove(Keys.CONNECTED_NAME)
            }
        }
    }

    suspend fun setLastBackupEpochMs(epochMs: Long) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_EPOCH_MS] = epochMs
        }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_ENABLED] = enabled
        }
    }

    suspend fun setSavedLocation(name: String, latitude: Double, longitude: Double) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.SAVED_LOCATION_NAME] = name.trim().take(80)
            prefs[Keys.SAVED_LATITUDE] = latitude
            prefs[Keys.SAVED_LONGITUDE] = longitude
        }
    }

    suspend fun setLastHealthSyncEpochMs(epochMs: Long) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.LAST_HEALTH_SYNC_EPOCH_MS] = epochMs
        }
    }

    suspend fun setPrivacyPin(pinHash: String, pinSalt: String, enableLock: Boolean = true) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = pinHash
            prefs[Keys.PIN_SALT] = pinSalt
            prefs[Keys.PRIVACY_LOCK_ENABLED] = enableLock
        }
    }

    suspend fun setPrivacyLockEnabled(enabled: Boolean) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.PRIVACY_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setHideInRecents(hide: Boolean) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.HIDE_IN_RECENTS] = hide
        }
    }

    suspend fun setAutoLockDelaySeconds(seconds: Long) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCK_DELAY_SEC] = seconds
        }
    }

    suspend fun clearPrivacyLock() {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.PRIVACY_LOCK_ENABLED] = false
            prefs[Keys.BIOMETRIC_ENABLED] = false
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
        }
    }

    suspend fun clearConnectedAccount() {
        context.backupDataStore.edit { prefs ->
            prefs.remove(Keys.CONNECTED_EMAIL)
            prefs.remove(Keys.CONNECTED_NAME)
            prefs.remove(Keys.LAST_BACKUP_EPOCH_MS)
        }
    }

    suspend fun setJournalShowWeatherStrip(show: Boolean) {
        context.backupDataStore.edit { it[Keys.JOURNAL_SHOW_WEATHER] = show }
    }

    suspend fun setJournalShowGuidedCheckIn(show: Boolean) {
        context.backupDataStore.edit { it[Keys.JOURNAL_SHOW_GUIDED] = show }
    }

    suspend fun setJournalShowReflectionTile(show: Boolean) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.JOURNAL_SHOW_REFLECTION] = show
            val currentHidden = prefs[Keys.JOURNAL_HIDDEN_TILES_CSV]
                .orEmpty()
                .split(",")
                .mapNotNull { JournalTileId.fromRaw(it) }
                .toMutableSet()
            if (show) currentHidden.remove(JournalTileId.REFLECTION) else currentHidden.add(JournalTileId.REFLECTION)
            prefs[Keys.JOURNAL_HIDDEN_TILES_CSV] = currentHidden.joinToString(",") { it.name }
        }
    }

    suspend fun setJournalTileOrder(order: List<JournalTileId>) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.JOURNAL_TILE_ORDER_CSV] = order.distinct().joinToString(",") { it.name }
        }
    }

    suspend fun setJournalTileVisible(tileId: JournalTileId, visible: Boolean) {
        context.backupDataStore.edit { prefs ->
            val currentHidden = prefs[Keys.JOURNAL_HIDDEN_TILES_CSV]
                .orEmpty()
                .split(",")
                .mapNotNull { JournalTileId.fromRaw(it) }
                .toMutableSet()
            if (visible) currentHidden.remove(tileId) else currentHidden.add(tileId)
            prefs[Keys.JOURNAL_HIDDEN_TILES_CSV] = currentHidden.joinToString(",") { it.name }
            if (tileId == JournalTileId.REFLECTION) {
                prefs[Keys.JOURNAL_SHOW_REFLECTION] = visible
            }
        }
    }

    suspend fun resetJournalTileCustomization() {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.JOURNAL_TILE_ORDER_CSV] = ""
            prefs[Keys.JOURNAL_HIDDEN_TILES_CSV] = ""
            prefs[Keys.JOURNAL_SHOW_REFLECTION] = true
        }
    }

    suspend fun setDashboardShowWeatherCard(show: Boolean) {
        context.backupDataStore.edit { it[Keys.DASHBOARD_SHOW_WEATHER] = show }
    }

    suspend fun setDashboardShowLifeScore(show: Boolean) {
        context.backupDataStore.edit { it[Keys.DASHBOARD_SHOW_LIFE_SCORE] = show }
    }

    suspend fun setLifeScoreWeights(weights: Map<ScoreMetricKey, Int>) {
        context.backupDataStore.edit {
            it[Keys.LIFE_SCORE_WEIGHTS_CSV] = ScoreMetricKey.encodeWeightsCsv(weights)
        }
    }

    suspend fun setDashboardShowActionableTips(show: Boolean) {
        context.backupDataStore.edit { it[Keys.DASHBOARD_SHOW_TIPS] = show }
    }

    suspend fun setDashboardShowWeeklyDigest(show: Boolean) {
        context.backupDataStore.edit { it[Keys.DASHBOARD_SHOW_WEEKLY_DIGEST] = show }
    }

    suspend fun setDashboardShowDailyPrompt(show: Boolean) {
        context.backupDataStore.edit { it[Keys.DASHBOARD_SHOW_PROMPT] = show }
    }

    suspend fun setDashboardShowSpendingSection(show: Boolean) {
        context.backupDataStore.edit { it[Keys.DASHBOARD_SHOW_SPENDING] = show }
    }

    suspend fun setDashboardDefaultPeriod(periodName: String) {
        context.backupDataStore.edit { it[Keys.DASHBOARD_DEFAULT_PERIOD] = periodName }
    }

    suspend fun setMedicineRemindersEnabled(enabled: Boolean) {
        context.backupDataStore.edit { it[Keys.MEDICINE_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setHabitReminderEnabled(enabled: Boolean) {
        context.backupDataStore.edit { it[Keys.HABIT_REMINDER_ENABLED] = enabled }
    }

    suspend fun setMedicineReminderHour(slot: MedicineTimeOfDay, hour24: Int) {
        context.backupDataStore.edit { prefs ->
            when (slot) {
                MedicineTimeOfDay.MORNING -> prefs[Keys.MORNING_REMINDER_HOUR] = hour24.coerceIn(5, 11)
                MedicineTimeOfDay.AFTERNOON -> prefs[Keys.AFTERNOON_REMINDER_HOUR] = hour24.coerceIn(11, 16)
                MedicineTimeOfDay.EVENING -> prefs[Keys.EVENING_REMINDER_HOUR] = hour24.coerceIn(16, 21)
                MedicineTimeOfDay.BEDTIME -> prefs[Keys.BEDTIME_REMINDER_HOUR] = hour24.coerceIn(19, 23)
            }
        }
    }

    suspend fun setHabitReminderHour(hour24: Int) {
        context.backupDataStore.edit { it[Keys.HABIT_REMINDER_HOUR] = hour24.coerceIn(7, 23) }
    }

    suspend fun setShowWelcomeSplash(show: Boolean) {
        context.backupDataStore.edit { it[Keys.SHOW_WELCOME_SPLASH] = show }
    }

    suspend fun setCustomMoods(moods: List<MoodOption>) {
        context.backupDataStore.edit {
            it[Keys.CUSTOM_MOODS_JSON] = MoodCatalog.encodeCustomMoods(moods)
        }
    }

    suspend fun setCustomLifeScoreTemplates(templates: List<LifeScoreTemplate>) {
        context.backupDataStore.edit {
            it[Keys.LIFE_SCORE_TEMPLATES_JSON] = LifeScoreTemplateCatalog.encodeCustomTemplates(templates)
        }
    }

    suspend fun setActiveLifeScoreTemplate(templateId: String, weights: Map<ScoreMetricKey, Int>) {
        context.backupDataStore.edit {
            it[Keys.ACTIVE_LIFE_SCORE_TEMPLATE_ID] = templateId
            it[Keys.LIFE_SCORE_WEIGHTS_CSV] = ScoreMetricKey.encodeWeightsCsv(weights)
        }
    }

    suspend fun setTutorialCompleted(completed: Boolean) {
        context.backupDataStore.edit {
            it[Keys.TUTORIAL_COMPLETED] = completed
        }
    }

    suspend fun setAppThemeMode(mode: String) {
        context.backupDataStore.edit {
            it[Keys.APP_THEME_MODE] = mode
        }
    }

    suspend fun setAppThemePreset(preset: String) {
        context.backupDataStore.edit {
            it[Keys.APP_THEME_PRESET] = preset
        }
    }

    suspend fun setCustomThemeAccentHex(hex: String) {
        context.backupDataStore.edit {
            it[Keys.CUSTOM_THEME_ACCENT_HEX] = hex.trim().take(12)
        }
    }

    suspend fun setAppFontStyle(styleName: String) {
        context.backupDataStore.edit {
            it[Keys.APP_FONT_STYLE] = styleName
        }
    }

    suspend fun setAppWallpaperPreset(presetName: String) {
        context.backupDataStore.edit {
            it[Keys.APP_WALLPAPER_PRESET] = presetName
        }
    }

    suspend fun setCustomWallpaperPath(path: String) {
        context.backupDataStore.edit {
            it[Keys.CUSTOM_WALLPAPER_PATH] = path.trim()
        }
    }

    suspend fun setWallpaperOpacity(opacity: Float) {
        context.backupDataStore.edit {
            it[Keys.WALLPAPER_OPACITY] = opacity.coerceIn(0.10f, 0.65f)
        }
    }

    suspend fun setAutoDetectPlacesEnabled(enabled: Boolean) {
        context.backupDataStore.edit {
            it[Keys.AUTO_DETECT_PLACES_ENABLED] = enabled
        }
    }

    suspend fun setAutoDetectMinDwellMinutes(minutes: Int) {
        context.backupDataStore.edit {
            it[Keys.AUTO_DETECT_MIN_DWELL_MINUTES] = minutes.coerceIn(5, 60)
        }
    }

    suspend fun setPendingStayAnchorJson(json: String) {
        context.backupDataStore.edit {
            it[Keys.PENDING_STAY_ANCHOR_JSON] = json
        }
    }

    suspend fun setAutoSyncIntervalMinutes(minutes: Int) {
        val sanitized = when (minutes) {
            0, 5, 15, 30 -> minutes
            else -> 5
        }
        context.backupDataStore.edit {
            it[Keys.AUTO_SYNC_INTERVAL_MINUTES] = sanitized
        }
    }

    suspend fun setAutoSyncCalendarToTodos(enabled: Boolean) {
        context.backupDataStore.edit {
            it[Keys.AUTO_SYNC_CALENDAR_TO_TODOS] = enabled
        }
    }

    suspend fun recordAutoSyncResult(epochMs: Long, summary: String) {
        context.backupDataStore.edit {
            it[Keys.LAST_AUTO_SYNC_EPOCH_MS] = epochMs
            it[Keys.LAST_AUTO_SYNC_SUMMARY] = summary.trim().take(120)
        }
    }

    suspend fun recordPinFailure(failedAttempts: Int, lockoutUntilEpochMs: Long) {
        context.backupDataStore.edit {
            it[Keys.PIN_FAILED_ATTEMPTS] = failedAttempts.coerceAtLeast(0)
            it[Keys.PIN_LOCKOUT_UNTIL_EPOCH_MS] = lockoutUntilEpochMs.coerceAtLeast(0L)
        }
    }

    suspend fun resetPinFailures() {
        context.backupDataStore.edit {
            it[Keys.PIN_FAILED_ATTEMPTS] = 0
            it[Keys.PIN_LOCKOUT_UNTIL_EPOCH_MS] = 0L
        }
    }

    suspend fun setHideWidgetsWhenLocked(hide: Boolean) {
        context.backupDataStore.edit {
            it[Keys.HIDE_WIDGETS_WHEN_LOCKED] = hide
        }
    }

    suspend fun setGentleFeedbackEnabled(enabled: Boolean) {
        context.backupDataStore.edit {
            it[Keys.GENTLE_FEEDBACK_ENABLED] = enabled
        }
    }

    suspend fun setDashboardCardOrder(order: List<DashboardCardId>) {
        context.backupDataStore.edit {
            it[Keys.DASHBOARD_CARD_ORDER_CSV] = order.distinct().joinToString(",") { c -> c.name }
        }
    }

    suspend fun toggleDashboardCardPinned(card: DashboardCardId) {
        context.backupDataStore.edit { prefs ->
            val current = prefs[Keys.DASHBOARD_PINNED_CARDS_CSV]
                .orEmpty().split(",").mapNotNull { DashboardCardId.fromRaw(it) }.toMutableSet()
            if (card in current) current.remove(card) else current.add(card)
            prefs[Keys.DASHBOARD_PINNED_CARDS_CSV] = current.joinToString(",") { it.name }
        }
    }

    suspend fun setDashboardCardVisible(card: DashboardCardId, visible: Boolean) {
        context.backupDataStore.edit { prefs ->
            val hidden = prefs[Keys.DASHBOARD_HIDDEN_CARDS_CSV]
                .orEmpty().split(",").mapNotNull { DashboardCardId.fromRaw(it) }.toMutableSet()
            if (visible) hidden.remove(card) else hidden.add(card)
            prefs[Keys.DASHBOARD_HIDDEN_CARDS_CSV] = hidden.joinToString(",") { it.name }
        }
    }

    suspend fun resetDashboardCardCustomization() {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.DASHBOARD_CARD_ORDER_CSV] = ""
            prefs[Keys.DASHBOARD_PINNED_CARDS_CSV] = ""
            prefs[Keys.DASHBOARD_HIDDEN_CARDS_CSV] = ""
        }
    }

    suspend fun markFeatureHintSeen(hintId: String) {
        val clean = hintId.trim()
        if (clean.isEmpty()) return
        context.backupDataStore.edit { prefs ->
            val existing = prefs[Keys.SEEN_FEATURE_HINTS_CSV]
                .orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
            existing.add(clean)
            prefs[Keys.SEEN_FEATURE_HINTS_CSV] = existing.joinToString(",")
        }
    }

    suspend fun setHomeSectionOrderCsv(csv: String) {
        context.backupDataStore.edit { it[Keys.HOME_SECTION_ORDER_CSV] = csv }
    }

    suspend fun setHomeHiddenSectionsCsv(csv: String) {
        context.backupDataStore.edit { it[Keys.HOME_HIDDEN_SECTIONS_CSV] = csv }
    }

    suspend fun setHomeCompactSectionsCsv(csv: String) {
        context.backupDataStore.edit { it[Keys.HOME_COMPACT_SECTIONS_CSV] = csv }
    }

    suspend fun setHomeQuickActionsCsv(csv: String) {
        context.backupDataStore.edit { it[Keys.HOME_QUICK_ACTIONS_CSV] = csv }
    }

    suspend fun setQuietHours(enabled: Boolean, startHour: Int, endHour: Int) {
        context.backupDataStore.edit {
            it[Keys.QUIET_HOURS_ENABLED] = enabled
            it[Keys.QUIET_START_HOUR] = startHour.coerceIn(0, 23)
            it[Keys.QUIET_END_HOUR] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun setHydrationReminder(enabled: Boolean, hour24: Int) {
        context.backupDataStore.edit {
            it[Keys.HYDRATION_REMINDER_ENABLED] = enabled
            it[Keys.HYDRATION_REMINDER_HOUR] = hour24.coerceIn(6, 22)
        }
    }

    suspend fun setMoodReminder(enabled: Boolean, hour24: Int) {
        context.backupDataStore.edit {
            it[Keys.MOOD_REMINDER_ENABLED] = enabled
            it[Keys.MOOD_REMINDER_HOUR] = hour24.coerceIn(7, 23)
        }
    }

    suspend fun setJournalReminder(enabled: Boolean, hour24: Int) {
        context.backupDataStore.edit {
            it[Keys.JOURNAL_REMINDER_ENABLED] = enabled
            it[Keys.JOURNAL_REMINDER_HOUR] = hour24.coerceIn(7, 23)
        }
    }

    suspend fun setLanguageReminder(enabled: Boolean, hour24: Int) {
        context.backupDataStore.edit {
            it[Keys.LANGUAGE_REMINDER_ENABLED] = enabled
            it[Keys.LANGUAGE_REMINDER_HOUR] = hour24.coerceIn(6, 22)
        }
    }

    suspend fun setNutritionReminder(enabled: Boolean, hour24: Int) {
        context.backupDataStore.edit {
            it[Keys.NUTRITION_REMINDER_ENABLED] = enabled
            it[Keys.NUTRITION_REMINDER_HOUR] = hour24.coerceIn(6, 22)
        }
    }

    suspend fun setHideNotificationDetailsWhenLocked(hide: Boolean) {
        context.backupDataStore.edit {
            it[Keys.HIDE_NOTIFICATION_DETAILS_WHEN_LOCKED] = hide
        }
    }
}
