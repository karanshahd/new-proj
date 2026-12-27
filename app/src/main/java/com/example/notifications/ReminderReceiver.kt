package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.MedicineScheduleHelper
import com.example.data.MedicineTimeOfDay
import com.example.data.local.BackupPreferencesStore
import com.example.data.local.DayleafDatabase
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.sync.DayleafBackgroundSyncScheduler
import com.example.widget.DayleafWidgetRefresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    DayleafReminderScheduler.ACTION_MEDICINE_REMINDER -> {
                        val slot = MedicineTimeOfDay.fromRaw(
                            intent.getStringExtra(DayleafReminderScheduler.EXTRA_TIME_SLOT).orEmpty()
                        )
                        handleMedicineReminder(appContext, slot)
                    }

                    DayleafReminderScheduler.ACTION_HABIT_REMINDER -> handleHabitReminder(appContext)
                    DayleafReminderScheduler.ACTION_HYDRATION_REMINDER -> handleHydrationReminder(appContext)
                    DayleafReminderScheduler.ACTION_MOOD_REMINDER -> handleMoodReminder(appContext)
                    DayleafReminderScheduler.ACTION_JOURNAL_REMINDER -> handleJournalReminder(appContext)
                    DayleafReminderScheduler.ACTION_LANGUAGE_REMINDER -> handleLanguageReminder(appContext)
                    DayleafReminderScheduler.ACTION_NUTRITION_REMINDER -> handleNutritionReminder(appContext)

                    DayleafReminderScheduler.ACTION_MARK_MEDICINES_TAKEN -> {
                        val token = intent.getStringExtra(DayleafReminderScheduler.EXTRA_ACTION_TOKEN)
                        val notifId = intent.getIntExtra(DayleafReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
                        cancelNotification(appContext, notifId)
                        if (claimActionToken(appContext, token)) {
                            val medIds = intent.getStringArrayListExtra(DayleafReminderScheduler.EXTRA_MEDICINE_IDS)
                                ?.filter { it.isNotBlank() }.orEmpty()
                            val dateKey = intent.getStringExtra(DayleafReminderScheduler.EXTRA_DATE_KEY)
                                ?.takeIf { it.isNotBlank() } ?: DateUtils.todayKey()
                            handleMarkMedicinesTaken(appContext, medIds, dateKey)
                        }
                    }

                    DayleafReminderScheduler.ACTION_COMPLETE_HABITS -> {
                        val token = intent.getStringExtra(DayleafReminderScheduler.EXTRA_ACTION_TOKEN)
                        val notifId = intent.getIntExtra(DayleafReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
                        cancelNotification(appContext, notifId)
                        if (claimActionToken(appContext, token)) {
                            val habitIds = intent.getStringArrayListExtra(DayleafReminderScheduler.EXTRA_HABIT_IDS)
                                ?.filter { it.isNotBlank() }.orEmpty()
                            val dateKey = intent.getStringExtra(DayleafReminderScheduler.EXTRA_DATE_KEY)
                                ?.takeIf { it.isNotBlank() } ?: DateUtils.todayKey()
                            handleCompleteHabits(appContext, habitIds, dateKey)
                        }
                    }

                    DayleafReminderScheduler.ACTION_SNOOZE_HABIT -> {
                        val notifId = intent.getIntExtra(DayleafReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
                        cancelNotification(appContext, notifId)
                        DayleafReminderScheduler.scheduleSnoozedHabitReminder(appContext, delayMinutes = 30)
                    }

                    DayleafReminderScheduler.ACTION_SKIP_HABIT -> {
                        val notifId = intent.getIntExtra(DayleafReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
                        cancelNotification(appContext, notifId)
                    }

                    DayleafReminderScheduler.ACTION_ADD_WATER -> {
                        val token = intent.getStringExtra(DayleafReminderScheduler.EXTRA_ACTION_TOKEN)
                        val notifId = intent.getIntExtra(DayleafReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
                        cancelNotification(appContext, notifId)
                        if (claimActionToken(appContext, token)) {
                            val glasses = intent.getIntExtra(DayleafReminderScheduler.EXTRA_WATER_GLASSES, 1).coerceIn(1, 8)
                            val dateKey = intent.getStringExtra(DayleafReminderScheduler.EXTRA_DATE_KEY)
                                ?.takeIf { it.isNotBlank() } ?: DateUtils.todayKey()
                            handleAddWater(appContext, glasses, dateKey)
                        }
                    }

                    DayleafReminderScheduler.ACTION_LOG_MOOD -> {
                        val token = intent.getStringExtra(DayleafReminderScheduler.EXTRA_ACTION_TOKEN)
                        val notifId = intent.getIntExtra(DayleafReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
                        cancelNotification(appContext, notifId)
                        if (claimActionToken(appContext, token)) {
                            val score = intent.getIntExtra(DayleafReminderScheduler.EXTRA_MOOD_SCORE, 4).coerceIn(1, 5)
                            val emoji = intent.getStringExtra(DayleafReminderScheduler.EXTRA_MOOD_EMOJI).orEmpty()
                            val label = intent.getStringExtra(DayleafReminderScheduler.EXTRA_MOOD_LABEL).orEmpty()
                            val dateKey = intent.getStringExtra(DayleafReminderScheduler.EXTRA_DATE_KEY)
                                ?.takeIf { it.isNotBlank() } ?: DateUtils.todayKey()
                            handleLogMood(appContext, score, emoji, label, dateKey)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun cancelNotification(context: Context, notificationId: Int) {
        if (notificationId >= 0) {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }

    /**
     * Prevents duplicate database writes if Android delivers an action intent twice or user double-taps.
     */
    private suspend fun claimActionToken(context: Context, token: String?): Boolean {
        if (token.isNullOrBlank()) return true
        val dao = DayleafDatabase.getInstance(context).dayleafDao()
        val raw = dao.getLifeModuleJsonOnce(DEDUP_MODULE_KEY)
        val tokens = mutableListOf<String>()
        if (!raw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { tokens += it }
                }
            }
        }
        if (token in tokens) return false
        tokens += token
        val trimmed = tokens.takeLast(60)
        dao.upsertLifeModuleJson(DEDUP_MODULE_KEY, JSONArray(trimmed).toString())
        return true
    }

    private suspend fun handleMedicineReminder(context: Context, slot: MedicineTimeOfDay) {
        val prefs = BackupPreferencesStore(context).preferencesFlow.first()
        if (!prefs.medicineRemindersEnabled) return

        val todayKey = DateUtils.todayKey()
        val dao = DayleafDatabase.getInstance(context).dayleafDao()
        val entry = dao.getEntryByDateKeyOnce(todayKey)?.toDomain()
        val takenIds = entry?.takenMedicineIds.orEmpty().toSet()

        val dueUntaken = dao.getAllMedicinesOnce()
            .map { it.toDomain() }
            .filter { med ->
                med.active &&
                    MedicineTimeOfDay.fromRaw(med.timeOfDay) == slot &&
                    MedicineScheduleHelper.isDueOnDate(med, todayKey) &&
                    med.id !in takenIds
            }

        if (dueUntaken.isNotEmpty() && !DayleafReminderScheduler.isWithinQuietHours(prefs)) {
            DayleafReminderScheduler.postMedicineNotification(
                context = context,
                slot = slot,
                dueMedicines = dueUntaken,
                dateKey = todayKey,
                hideSensitiveOnLockScreen = prefs.hideNotificationDetailsWhenLocked && prefs.privacyLockEnabled
            )
        }

        DayleafReminderScheduler.scheduleTomorrowMedicineSlot(
            context = context,
            slot = slot,
            hour24 = prefs.reminderHourFor(slot)
        )
    }

    private suspend fun handleHabitReminder(context: Context) {
        val prefs = BackupPreferencesStore(context).preferencesFlow.first()
        if (!prefs.habitReminderEnabled) return

        val todayKey = DateUtils.todayKey()
        val dao = DayleafDatabase.getInstance(context).dayleafDao()
        val entry = dao.getEntryByDateKeyOnce(todayKey)?.toDomain()
        val completedIds = entry?.completedHabitIds.orEmpty().toSet()

        val remaining = dao.getAllHabitsOnce()
            .map { it.toDomain() }
            .filter { it.active && it.id !in completedIds }

        if (remaining.isNotEmpty() && !DayleafReminderScheduler.isWithinQuietHours(prefs)) {
            DayleafReminderScheduler.postHabitNotification(
                context = context,
                remainingCount = remaining.size,
                sampleNames = remaining.map { it.name },
                remainingIds = remaining.map { it.id },
                dateKey = todayKey,
                hideSensitiveOnLockScreen = prefs.hideNotificationDetailsWhenLocked && prefs.privacyLockEnabled
            )
        }

        DayleafReminderScheduler.scheduleTomorrowHabitReminder(context, prefs.habitReminderHour)
    }

    private suspend fun handleHydrationReminder(context: Context) {
        val prefs = BackupPreferencesStore(context).preferencesFlow.first()
        if (!prefs.hydrationReminderEnabled) return
        val todayKey = DateUtils.todayKey()
        val dao = DayleafDatabase.getInstance(context).dayleafDao()
        val profile = dao.getProfileOnce()?.toDomain()
        val entry = dao.getEntryByDateKeyOnce(todayKey)?.toDomain()
        val goal = profile?.waterGoalGlasses ?: 8
        val current = entry?.waterGlasses ?: 0

        if (current < goal && !DayleafReminderScheduler.isWithinQuietHours(prefs)) {
            DayleafReminderScheduler.postHydrationNotification(
                context = context,
                dateKey = todayKey,
                currentGlasses = current.toInt(),
                goalGlasses = goal.toInt(),
                hideSensitiveOnLockScreen = prefs.hideNotificationDetailsWhenLocked && prefs.privacyLockEnabled
            )
        }
        DayleafReminderScheduler.scheduleTomorrowSimpleReminder(
            context,
            DayleafReminderScheduler.ACTION_HYDRATION_REMINDER,
            prefs.hydrationReminderHour
        )
    }

    private suspend fun handleMoodReminder(context: Context) {
        val prefs = BackupPreferencesStore(context).preferencesFlow.first()
        if (!prefs.moodReminderEnabled) return
        val todayKey = DateUtils.todayKey()
        if (!DayleafReminderScheduler.isWithinQuietHours(prefs)) {
            DayleafReminderScheduler.postMoodNotification(
                context = context,
                dateKey = todayKey,
                hideSensitiveOnLockScreen = prefs.hideNotificationDetailsWhenLocked && prefs.privacyLockEnabled
            )
        }
        DayleafReminderScheduler.scheduleTomorrowSimpleReminder(
            context,
            DayleafReminderScheduler.ACTION_MOOD_REMINDER,
            prefs.moodReminderHour
        )
    }

    private suspend fun handleJournalReminder(context: Context) {
        val prefs = BackupPreferencesStore(context).preferencesFlow.first()
        if (!prefs.journalReminderEnabled) return
        if (!DayleafReminderScheduler.isWithinQuietHours(prefs)) {
            DayleafReminderScheduler.postJournalNotification(
                context = context,
                hideSensitiveOnLockScreen = prefs.hideNotificationDetailsWhenLocked && prefs.privacyLockEnabled
            )
        }
        DayleafReminderScheduler.scheduleTomorrowSimpleReminder(
            context,
            DayleafReminderScheduler.ACTION_JOURNAL_REMINDER,
            prefs.journalReminderHour
        )
    }

    private suspend fun handleLanguageReminder(context: Context) {
        val prefs = BackupPreferencesStore(context).preferencesFlow.first()
        if (!prefs.languageReminderEnabled) return
        if (!DayleafReminderScheduler.isWithinQuietHours(prefs)) {
            DayleafReminderScheduler.postLanguageNotification(
                context = context,
                hideSensitiveOnLockScreen = prefs.hideNotificationDetailsWhenLocked && prefs.privacyLockEnabled
            )
        }
        DayleafReminderScheduler.scheduleTomorrowSimpleReminder(
            context,
            DayleafReminderScheduler.ACTION_LANGUAGE_REMINDER,
            prefs.languageReminderHour
        )
    }

    private suspend fun handleNutritionReminder(context: Context) {
        val prefs = BackupPreferencesStore(context).preferencesFlow.first()
        if (!prefs.nutritionReminderEnabled) return
        if (!DayleafReminderScheduler.isWithinQuietHours(prefs)) {
            DayleafReminderScheduler.postNutritionNotification(
                context = context,
                hideSensitiveOnLockScreen = prefs.hideNotificationDetailsWhenLocked && prefs.privacyLockEnabled
            )
        }
        DayleafReminderScheduler.scheduleTomorrowSimpleReminder(
            context,
            DayleafReminderScheduler.ACTION_NUTRITION_REMINDER,
            prefs.nutritionReminderHour
        )
    }

    private suspend fun handleMarkMedicinesTaken(
        context: Context,
        medicineIds: List<String>,
        dateKey: String
    ) {
        if (medicineIds.isEmpty()) return
        val dao = DayleafDatabase.getInstance(context).dayleafDao()
        val existing = dao.getEntryByDateKeyOnce(dateKey)?.toDomain() ?: DailyEntry.blankFor(dateKey)
        val mergedTaken = (existing.takenMedicineIds + medicineIds).distinct()
        dao.upsertEntry(existing.copy(takenMedicineIds = mergedTaken, updatedAtMillis = System.currentTimeMillis()).toEntity())
        DayleafWidgetRefresher.refreshAll(context)
    }

    private suspend fun handleCompleteHabits(
        context: Context,
        habitIds: List<String>,
        dateKey: String
    ) {
        if (habitIds.isEmpty()) return
        val dao = DayleafDatabase.getInstance(context).dayleafDao()
        val existing = dao.getEntryByDateKeyOnce(dateKey)?.toDomain() ?: DailyEntry.blankFor(dateKey)
        val merged = (existing.completedHabitIds + habitIds).distinct()
        dao.upsertEntry(existing.copy(completedHabitIds = merged, updatedAtMillis = System.currentTimeMillis()).toEntity())
        DayleafWidgetRefresher.refreshAll(context)
    }

    private suspend fun handleAddWater(context: Context, glassesToAdd: Int, dateKey: String) {
        val dao = DayleafDatabase.getInstance(context).dayleafDao()
        val existing = dao.getEntryByDateKeyOnce(dateKey)?.toDomain() ?: DailyEntry.blankFor(dateKey)
        val updated = existing.copy(
            waterGlasses = (existing.waterGlasses + glassesToAdd.toLong()).coerceAtMost(32L),
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertEntry(updated.toEntity())
        DayleafWidgetRefresher.refreshAll(context)
    }

    private suspend fun handleLogMood(
        context: Context,
        score: Int,
        emoji: String,
        label: String,
        dateKey: String
    ) {
        val dao = DayleafDatabase.getInstance(context).dayleafDao()
        val existing = dao.getEntryByDateKeyOnce(dateKey)?.toDomain() ?: DailyEntry.blankFor(dateKey)
        val updated = existing.copy(
            moodScore = score.toLong(),
            moodEmoji = emoji,
            moodLabel = label,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertEntry(updated.toEntity())
        DayleafWidgetRefresher.refreshAll(context)
    }

    companion object {
        private const val DEDUP_MODULE_KEY = "notif_action_dedup"
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = BackupPreferencesStore(appContext).preferencesFlow.first()
                DayleafReminderScheduler.syncAll(appContext, prefs)
                DayleafBackgroundSyncScheduler.syncSchedule(appContext, prefs.autoSyncIntervalMinutes)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
