package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.ExpenseItem
import com.example.data.SpendingCategory
import com.example.data.TrackerCatalog
import com.example.data.local.BackupPreferencesStore
import com.example.data.local.DayleafDatabase
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class QuickLogWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_LOG_MOOD || action == ACTION_ADD_WATER || action == ACTION_ADD_SPEND_100) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val prefs = BackupPreferencesStore(context).preferencesFlow.first()
                    if (prefs.privacyLockEnabled && prefs.hasPinConfigured && prefs.hideWidgetsWhenLocked) {
                        val openIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        runCatching { context.startActivity(openIntent) }
                        return@launch
                    }
                    val dao = DayleafDatabase.getInstance(context).dayleafDao()
                    val todayKey = DateUtils.todayKey()
                    val existing = dao.getEntryByDateKeyOnce(todayKey)?.toDomain()
                        ?: DailyEntry(
                            dateKey = todayKey,
                            promptQuestion = DateUtils.dailyPromptFor(todayKey)
                        )
                    val now = System.currentTimeMillis()
                    val updated = when (action) {
                        ACTION_LOG_MOOD -> {
                            val score = intent.getLongExtra(EXTRA_MOOD_SCORE, 3L).coerceIn(1L, 5L)
                            existing.copy(moodScore = score, updatedAtMillis = now)
                        }
                        ACTION_ADD_WATER -> {
                            existing.copy(
                                waterGlasses = (existing.waterGlasses + 1L).coerceAtMost(30L),
                                updatedAtMillis = now
                            )
                        }
                        ACTION_ADD_SPEND_100 -> {
                            val expense = ExpenseItem(
                                id = UUID.randomUUID().toString(),
                                amount = 100.0,
                                category = SpendingCategory.FOOD.name,
                                note = "Quick widget spend",
                                createdAtMillis = now
                            )
                            val updatedExpenses = existing.expenses + expense
                            existing.copy(
                                expenses = updatedExpenses,
                                spendingAmount = updatedExpenses.sumOf { it.amount },
                                updatedAtMillis = now
                            )
                        }
                        else -> existing
                    }
                    dao.upsertEntry(updated.toEntity())

                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(ComponentName(context, QuickLogWidgetProvider::class.java))
                    updateWidgets(context, manager, ids)
                    DayleafWidgetRefresher.refreshAll(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private suspend fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = BackupPreferencesStore(context).preferencesFlow.first()
        val hideDetails = prefs.privacyLockEnabled && prefs.hasPinConfigured && prefs.hideWidgetsWhenLocked

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DayleafWidgetRefresher.EXTRA_OPEN_TAB, DayleafWidgetRefresher.TAB_JOURNAL)
        }
        val openAppPending = PendingIntent.getActivity(
            context,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (hideDetails) {
            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_quick_log)
                views.setTextViewText(R.id.widget_quick_subtitle, context.getString(R.string.widget_locked_subtitle))
                views.setTextViewText(R.id.widget_btn_add_water, "Locked • Tap to unlock")
                views.setTextViewText(R.id.widget_btn_add_spend, "Private")
                views.setOnClickPendingIntent(R.id.widget_quick_title, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_quick_subtitle, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_btn_open_diary, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_btn_add_water, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_btn_add_spend, openAppPending)
                listOf(
                    R.id.widget_mood_1,
                    R.id.widget_mood_2,
                    R.id.widget_mood_3,
                    R.id.widget_mood_4,
                    R.id.widget_mood_5
                ).forEach { id ->
                    views.setTextViewText(id, "•")
                    views.setOnClickPendingIntent(id, openAppPending)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
            return
        }

        val dao = DayleafDatabase.getInstance(context).dayleafDao()
        val todayKey = DateUtils.todayKey()
        val entry = dao.getEntryByDateKeyOnce(todayKey)?.toDomain()
        val profile = dao.getProfileOnce()?.toDomain()
        val currency = profile?.currencySymbol?.ifBlank { "₹" } ?: "₹"
        val waterGoal = profile?.waterGoalGlasses ?: 8L

        val waterCount = entry?.waterGlasses ?: 0L
        val spendTotal = entry?.totalSpending ?: 0.0
        val moodScore = entry?.moodScore ?: 0L
        val moodName = TrackerCatalog.moodLabels.firstOrNull { it.first == moodScore }?.second

        val subtitle = if (moodName != null) {
            "${DateUtils.formatShortDate(todayKey)} • Mood: $moodName"
        } else {
            "${DateUtils.formatShortDate(todayKey)} • Tap to log"
        }

        val openDiaryIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DayleafWidgetRefresher.EXTRA_OPEN_TAB, DayleafWidgetRefresher.TAB_JOURNAL)
            putExtra(DayleafWidgetRefresher.EXTRA_OPEN_DIARY, true)
        }
        val openDiaryPending = PendingIntent.getActivity(
            context,
            101,
            openDiaryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val waterPending = PendingIntent.getBroadcast(
            context,
            201,
            Intent(context, QuickLogWidgetProvider::class.java).apply { action = ACTION_ADD_WATER },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val spendPending = PendingIntent.getBroadcast(
            context,
            202,
            Intent(context, QuickLogWidgetProvider::class.java).apply { action = ACTION_ADD_SPEND_100 },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_quick_log)
            views.setTextViewText(R.id.widget_quick_subtitle, subtitle)
            views.setTextViewText(R.id.widget_btn_add_water, "+1 Water ($waterCount/$waterGoal)")
            views.setTextViewText(R.id.widget_btn_add_spend, "+${currency}100 (${currency}${"%,.0f".format(spendTotal)})")

            views.setOnClickPendingIntent(R.id.widget_quick_title, openAppPending)
            views.setOnClickPendingIntent(R.id.widget_quick_subtitle, openAppPending)
            views.setOnClickPendingIntent(R.id.widget_btn_open_diary, openDiaryPending)
            views.setOnClickPendingIntent(R.id.widget_btn_add_water, waterPending)
            views.setOnClickPendingIntent(R.id.widget_btn_add_spend, spendPending)

            val moodIds = listOf(
                1L to R.id.widget_mood_1,
                2L to R.id.widget_mood_2,
                3L to R.id.widget_mood_3,
                4L to R.id.widget_mood_4,
                5L to R.id.widget_mood_5
            )
            moodIds.forEach { (score, viewId) ->
                val label = if (moodScore == score) "★$score" else "$score"
                views.setTextViewText(viewId, label)
                val moodIntent = Intent(context, QuickLogWidgetProvider::class.java).apply {
                    action = ACTION_LOG_MOOD
                    putExtra(EXTRA_MOOD_SCORE, score)
                }
                val moodPending = PendingIntent.getBroadcast(
                    context,
                    300 + score.toInt(),
                    moodIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(viewId, moodPending)
            }

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val ACTION_LOG_MOOD = "com.example.dayleaf.widget.ACTION_LOG_MOOD"
        const val ACTION_ADD_WATER = "com.example.dayleaf.widget.ACTION_ADD_WATER"
        const val ACTION_ADD_SPEND_100 = "com.example.dayleaf.widget.ACTION_ADD_SPEND_100"
        const val EXTRA_MOOD_SCORE = "extra_mood_score"
    }
}
