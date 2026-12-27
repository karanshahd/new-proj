package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

object DayleafWidgetRefresher {
    const val EXTRA_OPEN_TAB = "com.example.dayleaf.EXTRA_OPEN_TAB"
    const val EXTRA_OPEN_DIARY = "com.example.dayleaf.EXTRA_OPEN_DIARY"
    const val TAB_JOURNAL = "journal"
    const val TAB_DASHBOARD = "dashboard"

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)

        val quickIds = manager.getAppWidgetIds(ComponentName(appContext, QuickLogWidgetProvider::class.java))
        if (quickIds.isNotEmpty()) {
            val intent = Intent(appContext, QuickLogWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, quickIds)
            }
            appContext.sendBroadcast(intent)
        }

        val dashIds = manager.getAppWidgetIds(ComponentName(appContext, DashboardWidgetProvider::class.java))
        if (dashIds.isNotEmpty()) {
            val intent = Intent(appContext, DashboardWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, dashIds)
            }
            appContext.sendBroadcast(intent)
        }
    }
}
