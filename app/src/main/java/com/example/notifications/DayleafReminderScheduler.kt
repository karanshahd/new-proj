package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.MedicineItem
import com.example.data.MedicineTimeOfDay
import com.example.data.local.BackupPreferences
import com.example.widget.DayleafWidgetRefresher
import java.util.Calendar
import java.util.UUID

object DayleafReminderScheduler {
    const val CHANNEL_MEDICINE = "dayleaf_medicine_reminders"
    const val CHANNEL_HABITS = "dayleaf_habit_reminders"
    const val CHANNEL_HYDRATION = "dayleaf_hydration_reminders"
    const val CHANNEL_MOOD = "dayleaf_mood_reminders"
    const val CHANNEL_JOURNAL = "dayleaf_journal_reminders"
    const val CHANNEL_LANGUAGES = "dayleaf_language_reminders"
    const val CHANNEL_NUTRITION = "dayleaf_nutrition_reminders"

    const val ACTION_MEDICINE_REMINDER = "com.example.dayleaf.ACTION_MEDICINE_REMINDER"
    const val ACTION_HABIT_REMINDER = "com.example.dayleaf.ACTION_HABIT_REMINDER"
    const val ACTION_HYDRATION_REMINDER = "com.example.dayleaf.ACTION_HYDRATION_REMINDER"
    const val ACTION_MOOD_REMINDER = "com.example.dayleaf.ACTION_MOOD_REMINDER"
    const val ACTION_JOURNAL_REMINDER = "com.example.dayleaf.ACTION_JOURNAL_REMINDER"
    const val ACTION_LANGUAGE_REMINDER = "com.example.dayleaf.ACTION_LANGUAGE_REMINDER"
    const val ACTION_NUTRITION_REMINDER = "com.example.dayleaf.ACTION_NUTRITION_REMINDER"

    const val ACTION_MARK_MEDICINES_TAKEN = "com.example.dayleaf.ACTION_MARK_MEDICINES_TAKEN"
    const val ACTION_COMPLETE_HABITS = "com.example.dayleaf.ACTION_COMPLETE_HABITS"
    const val ACTION_SNOOZE_HABIT = "com.example.dayleaf.ACTION_SNOOZE_HABIT"
    const val ACTION_SKIP_HABIT = "com.example.dayleaf.ACTION_SKIP_HABIT"
    const val ACTION_ADD_WATER = "com.example.dayleaf.ACTION_ADD_WATER"
    const val ACTION_LOG_MOOD = "com.example.dayleaf.ACTION_LOG_MOOD"

    const val EXTRA_TIME_SLOT = "extra_time_slot"
    const val EXTRA_MEDICINE_IDS = "extra_medicine_ids"
    const val EXTRA_HABIT_IDS = "extra_habit_ids"
    const val EXTRA_DATE_KEY = "extra_date_key"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_ACTION_TOKEN = "extra_action_token"
    const val EXTRA_WATER_GLASSES = "extra_water_glasses"
    const val EXTRA_MOOD_SCORE = "extra_mood_score"
    const val EXTRA_MOOD_EMOJI = "extra_mood_emoji"
    const val EXTRA_MOOD_LABEL = "extra_mood_label"

    const val EXTRA_DEEP_LINK = "extra_dayleaf_deep_link"
    const val DEEP_LINK_JOURNAL_WRITE = "journal_write"
    const val DEEP_LINK_JOURNAL_VOICE = "journal_voice"
    const val DEEP_LINK_HYDRATION_CUSTOM = "hydration_custom"
    const val DEEP_LINK_LANGUAGES_LESSON = "languages_lesson"
    const val DEEP_LINK_LANGUAGES_REVIEW = "languages_review"
    const val DEEP_LINK_NUTRITION_LOG = "nutrition_log"

    private const val REQ_CODE_BASE_MED = 4100
    private const val REQ_CODE_HABIT = 4200
    private const val REQ_CODE_HYDRATION = 4210
    private const val REQ_CODE_MOOD = 4220
    private const val REQ_CODE_JOURNAL = 4230
    private const val REQ_CODE_LANGUAGE = 4240
    private const val REQ_CODE_NUTRITION = 4250
    private const val REQ_CODE_MARK_TAKEN_BASE = 4300
    private const val REQ_CODE_ACTION_BASE = 4500

    private const val NOTIF_ID_BASE_MED = 7100
    private const val NOTIF_ID_HABIT = 7200
    private const val NOTIF_ID_HYDRATION = 7210
    private const val NOTIF_ID_MOOD = 7220
    private const val NOTIF_ID_JOURNAL = 7230
    private const val NOTIF_ID_LANGUAGE = 7240
    private const val NOTIF_ID_NUTRITION = 7250
    private const val NOTIF_ID_TEST = 7999

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val channels = listOf(
            NotificationChannel(CHANNEL_MEDICINE, "Medicine Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Scheduled medicine & supplement reminders with one-tap Mark Taken."
            },
            NotificationChannel(CHANNEL_HABITS, "Habit Check-In Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Actionable daily reminders to complete, snooze, or skip habits."
            },
            NotificationChannel(CHANNEL_HYDRATION, "Hydration Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Gentle hydration nudges with quick +250 ml and +500 ml actions."
            },
            NotificationChannel(CHANNEL_MOOD, "Mood Check-In Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Quick mood check-ins directly from your notification shade."
            },
            NotificationChannel(CHANNEL_JOURNAL, "Journal Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Evening prompts to write an entry or record a voice note."
            },
            NotificationChannel(CHANNEL_LANGUAGES, "Daily Languages Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Daily practice reminders to start a lesson or review vocabulary."
            },
            NotificationChannel(CHANNEL_NUTRITION, "Nutrition Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Gentle reminders to log meals in your Nutrition Journal."
            }
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun isWithinQuietHours(prefs: BackupPreferences, nowHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Boolean {
        if (!prefs.quietHoursEnabled) return false
        val start = prefs.quietStartHour.coerceIn(0, 23)
        val end = prefs.quietEndHour.coerceIn(0, 23)
        if (start == end) return false
        return if (start < end) {
            nowHour in start until end
        } else {
            nowHour >= start || nowHour < end
        }
    }

    fun syncAll(context: Context, prefs: BackupPreferences) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return

        MedicineTimeOfDay.entries.forEach { slot ->
            val pending = medicinePendingIntent(context, slot)
            if (prefs.medicineRemindersEnabled) {
                scheduleInexactWakeup(alarmManager, nextTriggerMillis(prefs.reminderHourFor(slot), 0), pending)
            } else {
                alarmManager.cancel(pending)
            }
        }

        scheduleOrCancel(alarmManager, prefs.habitReminderEnabled, prefs.habitReminderHour, 30, habitPendingIntent(context))
        scheduleOrCancel(alarmManager, prefs.hydrationReminderEnabled, prefs.hydrationReminderHour, 0, simpleReminderIntent(context, ACTION_HYDRATION_REMINDER, REQ_CODE_HYDRATION))
        scheduleOrCancel(alarmManager, prefs.moodReminderEnabled, prefs.moodReminderHour, 0, simpleReminderIntent(context, ACTION_MOOD_REMINDER, REQ_CODE_MOOD))
        scheduleOrCancel(alarmManager, prefs.journalReminderEnabled, prefs.journalReminderHour, 0, simpleReminderIntent(context, ACTION_JOURNAL_REMINDER, REQ_CODE_JOURNAL))
        scheduleOrCancel(alarmManager, prefs.languageReminderEnabled, prefs.languageReminderHour, 0, simpleReminderIntent(context, ACTION_LANGUAGE_REMINDER, REQ_CODE_LANGUAGE))
        scheduleOrCancel(alarmManager, prefs.nutritionReminderEnabled, prefs.nutritionReminderHour, 0, simpleReminderIntent(context, ACTION_NUTRITION_REMINDER, REQ_CODE_NUTRITION))
    }

    private fun scheduleOrCancel(
        alarmManager: AlarmManager,
        enabled: Boolean,
        hour24: Int,
        minute: Int,
        pendingIntent: PendingIntent
    ) {
        if (enabled) {
            scheduleInexactWakeup(alarmManager, nextTriggerMillis(hour24.coerceIn(0, 23), minute), pendingIntent)
        } else {
            alarmManager.cancel(pendingIntent)
        }
    }

    fun scheduleTomorrowMedicineSlot(context: Context, slot: MedicineTimeOfDay, hour24: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        scheduleInexactWakeup(alarmManager, tomorrowAt(hour24.coerceIn(5, 23), 0), medicinePendingIntent(context, slot))
    }

    fun scheduleTomorrowHabitReminder(context: Context, hour24: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        scheduleInexactWakeup(alarmManager, tomorrowAt(hour24.coerceIn(7, 23), 30), habitPendingIntent(context))
    }

    fun scheduleSnoozedHabitReminder(context: Context, delayMinutes: Int = 30) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = System.currentTimeMillis() + delayMinutes.coerceIn(5, 120) * 60_000L
        scheduleInexactWakeup(alarmManager, triggerAt, habitPendingIntent(context))
    }

    fun scheduleTomorrowSimpleReminder(context: Context, action: String, hour24: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val reqCode = when (action) {
            ACTION_HYDRATION_REMINDER -> REQ_CODE_HYDRATION
            ACTION_MOOD_REMINDER -> REQ_CODE_MOOD
            ACTION_JOURNAL_REMINDER -> REQ_CODE_JOURNAL
            ACTION_LANGUAGE_REMINDER -> REQ_CODE_LANGUAGE
            ACTION_NUTRITION_REMINDER -> REQ_CODE_NUTRITION
            else -> return
        }
        scheduleInexactWakeup(alarmManager, tomorrowAt(hour24.coerceIn(5, 23), 0), simpleReminderIntent(context, action, reqCode))
    }

    fun postMedicineNotification(
        context: Context,
        slot: MedicineTimeOfDay,
        dueMedicines: List<MedicineItem>,
        dateKey: String,
        isTest: Boolean = false,
        hideSensitiveOnLockScreen: Boolean = false
    ): Boolean {
        if (dueMedicines.isEmpty() || !hasNotificationPermission(context)) return false
        ensureChannels(context)

        val notifId = if (isTest) NOTIF_ID_TEST else NOTIF_ID_BASE_MED + slot.ordinal
        val title = if (isTest) "Dayleaf Medicine Check (${slot.label})" else "${slot.label} medicines due"
        val names = dueMedicines.joinToString(", ") { med ->
            if (med.dosage.isNotBlank()) "${med.name} (${med.dosage})" else med.name
        }
        val body = if (dueMedicines.size == 1) "Time for $names." else "${dueMedicines.size} due now: $names"
        val token = "med_${dateKey}_${slot.name}_${UUID.randomUUID().toString().take(8)}"

        val markTakenIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MARK_MEDICINES_TAKEN
            putStringArrayListExtra(EXTRA_MEDICINE_IDS, ArrayList(dueMedicines.map { it.id }))
            putExtra(EXTRA_DATE_KEY, dateKey)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
            putExtra(EXTRA_ACTION_TOKEN, token)
        }
        val markTakenPending = PendingIntent.getBroadcast(
            context,
            REQ_CODE_MARK_TAKEN_BASE + slot.ordinal + if (isTest) 50 else 0,
            markTakenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = baseBuilder(
            context = context,
            channelId = CHANNEL_MEDICINE,
            title = title,
            body = body,
            openIntent = openAppPendingIntent(context, notifId, DayleafWidgetRefresher.TAB_JOURNAL, null),
            hideSensitiveOnLockScreen = hideSensitiveOnLockScreen,
            priority = NotificationCompat.PRIORITY_HIGH
        ).addAction(
            android.R.drawable.ic_menu_save,
            if (dueMedicines.size == 1) "Mark Taken" else "Mark All Taken",
            markTakenPending
        )

        return notifySafely(context, notifId, builder)
    }

    fun postHabitNotification(
        context: Context,
        remainingCount: Int,
        sampleNames: List<String>,
        remainingIds: List<String> = emptyList(),
        dateKey: String = "",
        hideSensitiveOnLockScreen: Boolean = false
    ): Boolean {
        if (remainingCount <= 0 || !hasNotificationPermission(context)) return false
        ensureChannels(context)

        val preview = sampleNames.take(3).joinToString(" · ")
        val body = if (preview.isNotBlank()) "$remainingCount habits left today: $preview"
        else "$remainingCount habits left to check off today."
        val token = "hab_${dateKey}_${UUID.randomUUID().toString().take(8)}"

        val builder = baseBuilder(
            context = context,
            channelId = CHANNEL_HABITS,
            title = "Habit check-in",
            body = body,
            openIntent = openAppPendingIntent(context, NOTIF_ID_HABIT, DayleafWidgetRefresher.TAB_JOURNAL, null),
            hideSensitiveOnLockScreen = hideSensitiveOnLockScreen
        )

        if (remainingIds.isNotEmpty()) {
            val completeIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_COMPLETE_HABITS
                putStringArrayListExtra(EXTRA_HABIT_IDS, ArrayList(remainingIds.take(1)))
                putExtra(EXTRA_DATE_KEY, dateKey)
                putExtra(EXTRA_NOTIFICATION_ID, NOTIF_ID_HABIT)
                putExtra(EXTRA_ACTION_TOKEN, "${token}_done")
            }
            val completePending = PendingIntent.getBroadcast(
                context, REQ_CODE_ACTION_BASE + 1, completeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_menu_save, "Mark Complete", completePending)
        }

        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE_HABIT
            putExtra(EXTRA_NOTIFICATION_ID, NOTIF_ID_HABIT)
            putExtra(EXTRA_ACTION_TOKEN, "${token}_snooze")
        }
        val snoozePending = PendingIntent.getBroadcast(
            context, REQ_CODE_ACTION_BASE + 2, snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(android.R.drawable.ic_menu_recent_history, "Snooze 30m", snoozePending)

        val skipIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SKIP_HABIT
            putExtra(EXTRA_NOTIFICATION_ID, NOTIF_ID_HABIT)
            putExtra(EXTRA_ACTION_TOKEN, "${token}_skip")
        }
        val skipPending = PendingIntent.getBroadcast(
            context, REQ_CODE_ACTION_BASE + 3, skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Skip", skipPending)

        return notifySafely(context, NOTIF_ID_HABIT, builder)
    }

    fun postHydrationNotification(
        context: Context,
        dateKey: String,
        currentGlasses: Int,
        goalGlasses: Int,
        hideSensitiveOnLockScreen: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val token = "hyd_${dateKey}_${UUID.randomUUID().toString().take(8)}"

        val add250 = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_ADD_WATER
            putExtra(EXTRA_WATER_GLASSES, 1)
            putExtra(EXTRA_DATE_KEY, dateKey)
            putExtra(EXTRA_NOTIFICATION_ID, NOTIF_ID_HYDRATION)
            putExtra(EXTRA_ACTION_TOKEN, "${token}_250")
        }
        val add500 = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_ADD_WATER
            putExtra(EXTRA_WATER_GLASSES, 2)
            putExtra(EXTRA_DATE_KEY, dateKey)
            putExtra(EXTRA_NOTIFICATION_ID, NOTIF_ID_HYDRATION)
            putExtra(EXTRA_ACTION_TOKEN, "${token}_500")
        }
        val builder = baseBuilder(
            context = context,
            channelId = CHANNEL_HYDRATION,
            title = "Hydration check-in",
            body = "You've logged ${currentGlasses * 250} ml of your ${goalGlasses * 250} ml goal today.",
            openIntent = openAppPendingIntent(context, NOTIF_ID_HYDRATION, DayleafWidgetRefresher.TAB_JOURNAL, DEEP_LINK_HYDRATION_CUSTOM),
            hideSensitiveOnLockScreen = hideSensitiveOnLockScreen
        )
            .addAction(0, "+250 ml", PendingIntent.getBroadcast(context, REQ_CODE_ACTION_BASE + 10, add250, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .addAction(0, "+500 ml", PendingIntent.getBroadcast(context, REQ_CODE_ACTION_BASE + 11, add500, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .addAction(0, "Custom", openAppPendingIntent(context, REQ_CODE_ACTION_BASE + 12, DayleafWidgetRefresher.TAB_JOURNAL, DEEP_LINK_HYDRATION_CUSTOM))

        return notifySafely(context, NOTIF_ID_HYDRATION, builder)
    }

    fun postMoodNotification(
        context: Context,
        dateKey: String,
        hideSensitiveOnLockScreen: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val token = "mood_${dateKey}_${UUID.randomUUID().toString().take(8)}"

        fun moodAction(reqOffset: Int, score: Int, emoji: String, label: String): PendingIntent {
            val i = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_LOG_MOOD
                putExtra(EXTRA_DATE_KEY, dateKey)
                putExtra(EXTRA_MOOD_SCORE, score)
                putExtra(EXTRA_MOOD_EMOJI, emoji)
                putExtra(EXTRA_MOOD_LABEL, label)
                putExtra(EXTRA_NOTIFICATION_ID, NOTIF_ID_MOOD)
                putExtra(EXTRA_ACTION_TOKEN, "${token}_$label")
            }
            return PendingIntent.getBroadcast(
                context, REQ_CODE_ACTION_BASE + reqOffset, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val builder = baseBuilder(
            context = context,
            channelId = CHANNEL_MOOD,
            title = "How are you feeling?",
            body = "Tap a quick mood below to record today's check-in.",
            openIntent = openAppPendingIntent(context, NOTIF_ID_MOOD, DayleafWidgetRefresher.TAB_JOURNAL, null),
            hideSensitiveOnLockScreen = hideSensitiveOnLockScreen
        )
            .addAction(0, "😊 Happy", moodAction(20, 5, "😊", "Happy"))
            .addAction(0, "😌 Calm", moodAction(21, 4, "😌", "Calm"))
            .addAction(0, "😔 Low", moodAction(22, 2, "😔", "Sad"))

        return notifySafely(context, NOTIF_ID_MOOD, builder)
    }

    fun postJournalNotification(
        context: Context,
        hideSensitiveOnLockScreen: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val builder = baseBuilder(
            context = context,
            channelId = CHANNEL_JOURNAL,
            title = "Evening reflection",
            body = "Capture one highlight or thought from your day before winding down.",
            openIntent = openAppPendingIntent(context, NOTIF_ID_JOURNAL, DayleafWidgetRefresher.TAB_JOURNAL, DEEP_LINK_JOURNAL_WRITE),
            hideSensitiveOnLockScreen = hideSensitiveOnLockScreen
        )
            .addAction(0, "Write Entry", openAppPendingIntent(context, REQ_CODE_ACTION_BASE + 30, DayleafWidgetRefresher.TAB_JOURNAL, DEEP_LINK_JOURNAL_WRITE))
            .addAction(0, "Voice Note", openAppPendingIntent(context, REQ_CODE_ACTION_BASE + 31, DayleafWidgetRefresher.TAB_JOURNAL, DEEP_LINK_JOURNAL_VOICE))
        return notifySafely(context, NOTIF_ID_JOURNAL, builder)
    }

    fun postLanguageNotification(
        context: Context,
        hideSensitiveOnLockScreen: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val builder = baseBuilder(
            context = context,
            channelId = CHANNEL_LANGUAGES,
            title = "Daily Languages practice",
            body = "Ready for a 5-minute word review or conversational lesson?",
            openIntent = openAppPendingIntent(context, NOTIF_ID_LANGUAGE, DayleafWidgetRefresher.TAB_JOURNAL, DEEP_LINK_LANGUAGES_LESSON),
            hideSensitiveOnLockScreen = hideSensitiveOnLockScreen
        )
            .addAction(0, "Start Lesson", openAppPendingIntent(context, REQ_CODE_ACTION_BASE + 40, DayleafWidgetRefresher.TAB_JOURNAL, DEEP_LINK_LANGUAGES_LESSON))
            .addAction(0, "Review Words", openAppPendingIntent(context, REQ_CODE_ACTION_BASE + 41, DayleafWidgetRefresher.TAB_JOURNAL, DEEP_LINK_LANGUAGES_REVIEW))
        return notifySafely(context, NOTIF_ID_LANGUAGE, builder)
    }

    fun postNutritionNotification(
        context: Context,
        hideSensitiveOnLockScreen: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val builder = baseBuilder(
            context = context,
            channelId = CHANNEL_NUTRITION,
            title = "Nutrition check-in",
            body = "Take a moment to log your meal or add a quick photo.",
            openIntent = openAppPendingIntent(context, NOTIF_ID_NUTRITION, DayleafWidgetRefresher.TAB_JOURNAL, DEEP_LINK_NUTRITION_LOG),
            hideSensitiveOnLockScreen = hideSensitiveOnLockScreen
        )
            .addAction(0, "Log Meal", openAppPendingIntent(context, REQ_CODE_ACTION_BASE + 50, DayleafWidgetRefresher.TAB_JOURNAL, DEEP_LINK_NUTRITION_LOG))
        return notifySafely(context, NOTIF_ID_NUTRITION, builder)
    }

    private fun baseBuilder(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        openIntent: PendingIntent,
        hideSensitiveOnLockScreen: Boolean,
        priority: Int = NotificationCompat.PRIORITY_DEFAULT
    ): NotificationCompat.Builder {
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openIntent)

        if (hideSensitiveOnLockScreen) {
            val publicVersion = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Dayleaf")
                .setContentText("You have a personal reminder")
                .build()
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion)
        }
        return builder
    }

    private fun notifySafely(context: Context, notifId: Int, builder: NotificationCompat.Builder): Boolean {
        return try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun openAppPendingIntent(
        context: Context,
        reqCode: Int,
        tabName: String,
        deepLink: String?
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DayleafWidgetRefresher.EXTRA_OPEN_TAB, tabName)
            if (deepLink != null) putExtra(EXTRA_DEEP_LINK, deepLink)
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun formatHourLabel(hour24: Int): String {
        val h = hour24.coerceIn(0, 23)
        val suffix = if (h < 12) "AM" else "PM"
        val display = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "$display:00 $suffix"
    }

    private fun medicinePendingIntent(context: Context, slot: MedicineTimeOfDay): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MEDICINE_REMINDER
            putExtra(EXTRA_TIME_SLOT, slot.name)
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_CODE_BASE_MED + slot.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun habitPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_HABIT_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_CODE_HABIT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun simpleReminderIntent(context: Context, actionName: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = actionName
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun tomorrowAt(hour24: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun nextTriggerMillis(hour24: Int, minute: Int): Long {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now + 15_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    private fun scheduleInexactWakeup(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }
}
