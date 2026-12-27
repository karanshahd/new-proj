package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.DateUtils
import com.example.data.GoalScheduleEngine
import com.example.data.GoalTrackingType
import com.example.data.local.BackupPreferencesStore
import com.example.data.local.DayleafDatabase
import com.example.data.local.toDomain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Dashboard Snapshot Home Screen Widget.
 * Always displays live daily stats on the home screen (even when Privacy Lock is active),
 * while opening the app navigates cleanly to the Dashboard tab.
 */
class DashboardWidgetProvider : AppWidgetProvider() {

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

    private suspend fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = BackupPreferencesStore(context).preferencesFlow.first()
        val hideDetails = prefs.privacyLockEnabled && prefs.hasPinConfigured && prefs.hideWidgetsWhenLocked

        val openDashIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DayleafWidgetRefresher.EXTRA_OPEN_TAB, DayleafWidgetRefresher.TAB_DASHBOARD)
        }
        val openDashPending = PendingIntent.getActivity(
            context,
            400,
            openDashIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (hideDetails) {
            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_dashboard)
                views.setTextViewText(R.id.widget_dash_date, context.getString(R.string.widget_locked_label))
                views.setTextViewText(R.id.widget_dash_streak, "Private")
                views.setTextViewText(R.id.widget_dash_mood, "•••")
                views.setTextViewText(R.id.widget_dash_sleep, "•••")
                views.setTextViewText(R.id.widget_dash_water, "•••")
                views.setTextViewText(R.id.widget_dash_steps, "•••")
                views.setTextViewText(R.id.widget_dash_spend, "•••")
                views.setTextViewText(R.id.widget_dash_goals, "•••")
                views.setOnClickPendingIntent(R.id.widget_dashboard_root, openDashPending)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
            return
        }

        val dao = DayleafDatabase.getInstance(context).dayleafDao()
        val todayKey = DateUtils.todayKey()
        val allEntries = dao.getAllEntriesOnce().map { it.toDomain() }
        val byDate = allEntries.associateBy { it.dateKey }
        val todayEntry = byDate[todayKey]
        val profile = dao.getProfileOnce()?.toDomain()
        val activeGoals = dao.getAllGoalsOnce().map { it.toDomain() }.filter { it.active }

        val currency = profile?.currencySymbol?.ifBlank { "₹" } ?: "₹"
        val waterGoal = profile?.waterGoalGlasses ?: 8L

        // Compute active streak
        var streak = 0
        var cursor = if (todayEntry?.hasAnyContent() == true) todayKey else DateUtils.shiftDateKey(todayKey, -1)
        while (byDate[cursor]?.hasAnyContent() == true) {
            streak++
            cursor = DateUtils.shiftDateKey(cursor, -1)
        }

        // Compute today's scheduled goals completion
        val dueGoals = activeGoals.filter { GoalScheduleEngine.isGoalActiveOnDate(it, todayKey) }
        val completedGoals = dueGoals.count { goal ->
            val v = todayEntry?.goalProgress?.get(goal.id) ?: 0.0
            if (GoalTrackingType.fromRaw(goal.trackingType) == GoalTrackingType.CHECKBOX) v >= 1.0
            else v >= goal.targetValue.coerceAtLeast(1.0)
        }

        val moodText = if ((todayEntry?.moodScore ?: 0L) > 0L) "${todayEntry!!.moodScore}/5" else "—"
        val sleepText = if ((todayEntry?.sleepHours ?: 0.0) > 0.0) "${"%.1f".format(todayEntry!!.sleepHours)}h" else "—"
        val waterText = "${todayEntry?.waterGlasses ?: 0L}/$waterGoal"
        val stepsVal = todayEntry?.stepsCount ?: 0L
        val stepsText = when {
            stepsVal <= 0L -> "—"
            stepsVal >= 1000L -> "${"%.1f".format(stepsVal / 1000.0)}k"
            else -> "$stepsVal"
        }
        val spendText = "$currency${"%,.0f".format(todayEntry?.totalSpending ?: 0.0)}"
        val goalsText = if (dueGoals.isEmpty()) "—" else "$completedGoals/${dueGoals.size}"

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_dashboard)
            views.setTextViewText(R.id.widget_dash_date, DateUtils.formatShortDate(todayKey))
            views.setTextViewText(R.id.widget_dash_streak, "${streak}d streak")
            views.setTextViewText(R.id.widget_dash_mood, moodText)
            views.setTextViewText(R.id.widget_dash_sleep, sleepText)
            views.setTextViewText(R.id.widget_dash_water, waterText)
            views.setTextViewText(R.id.widget_dash_steps, stepsText)
            views.setTextViewText(R.id.widget_dash_spend, spendText)
            views.setTextViewText(R.id.widget_dash_goals, goalsText)
            views.setOnClickPendingIntent(R.id.widget_dashboard_root, openDashPending)

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
