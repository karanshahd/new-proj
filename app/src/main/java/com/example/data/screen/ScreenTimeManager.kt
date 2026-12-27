package com.example.data.screen

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.data.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

data class AppScreenUsage(
    val packageName: String,
    val appName: String,
    val minutes: Long
)

data class ScreenTimeSummary(
    val dateKey: String = "",
    val hasPermission: Boolean = false,
    val totalMinutes: Long = 0L,
    val topApps: List<AppScreenUsage> = emptyList(),
    val syncedAtMillis: Long = 0L
)

object ScreenTimeManager {

    private val excludedPackages = setOf(
        "android",
        "com.android.systemui",
        "com.android.launcher",
        "com.android.launcher3",
        "com.google.android.apps.nexuslauncher",
        "com.sec.android.app.launcher",
        "com.miui.home",
        "com.oneplus.launcher",
        "com.oppo.launcher",
        "com.huawei.android.launcher",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller"
    )

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    fun openUsageAccessSettings(context: Context): Boolean {
        val packageSpecific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val startedSpecific = runCatching {
            context.startActivity(packageSpecific)
            true
        }.getOrDefault(false)
        if (startedSpecific) return true

        val generic = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(generic)
            true
        }.getOrDefault(false)
    }

    suspend fun queryScreenTimeForDate(
        context: Context,
        dateKey: String
    ): ScreenTimeSummary = withContext(Dispatchers.IO) {
        if (!hasUsageAccess(context)) {
            return@withContext ScreenTimeSummary(
                dateKey = dateKey,
                hasPermission = false
            )
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext ScreenTimeSummary(dateKey = dateKey, hasPermission = true)

        val (startMs, endMs) = dayBoundsMillis(dateKey)
        if (endMs <= startMs) {
            return@withContext ScreenTimeSummary(dateKey = dateKey, hasPermission = true)
        }

        val perPackageMs = queryForegroundMillisFromEvents(usm, startMs, endMs)
            .ifEmpty { queryForegroundMillisFromDailyStats(usm, startMs, endMs) }

        val filtered = perPackageMs
            .filterKeys { pkg -> pkg.isNotBlank() && pkg !in excludedPackages }
            .filterValues { it >= 30_000L } // ignore <30s blips

        val totalMs = filtered.values.sum()
        val totalMinutes = (totalMs / 60_000.0).roundToLong().coerceIn(0L, 1440L)

        val pm = context.packageManager
        val topApps = filtered.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (pkg, ms) ->
                AppScreenUsage(
                    packageName = pkg,
                    appName = resolveAppLabel(pm, pkg),
                    minutes = (ms / 60_000.0).roundToLong().coerceAtLeast(1L)
                )
            }

        ScreenTimeSummary(
            dateKey = dateKey,
            hasPermission = true,
            totalMinutes = totalMinutes,
            topApps = topApps,
            syncedAtMillis = System.currentTimeMillis()
        )
    }

    private fun queryForegroundMillisFromEvents(
        usm: UsageStatsManager,
        startMs: Long,
        endMs: Long
    ): Map<String, Long> {
        val events = runCatching { usm.queryEvents(startMs, endMs) }.getOrNull() ?: return emptyMap()
        val event = UsageEvents.Event()
        val activeStartByPkg = mutableMapOf<String, Long>()
        val totalsByPkg = mutableMapOf<String, Long>()
        var lastForegroundPkg: String? = null

        val resumeTypes = buildSet {
            add(UsageEvents.Event.MOVE_TO_FOREGROUND)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(UsageEvents.Event.ACTIVITY_RESUMED)
            }
        }
        val pauseTypes = buildSet {
            add(UsageEvents.Event.MOVE_TO_BACKGROUND)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(UsageEvents.Event.ACTIVITY_PAUSED)
                add(UsageEvents.Event.ACTIVITY_STOPPED)
            }
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val ts = event.timeStamp.coerceIn(startMs, endMs)
            when (event.eventType) {
                in resumeTypes -> {
                    activeStartByPkg[pkg] = ts
                    lastForegroundPkg = pkg
                }
                in pauseTypes -> {
                    val started = activeStartByPkg.remove(pkg)
                    if (started != null && ts > started) {
                        val delta = (ts - started).coerceAtMost(6L * 60L * 60L * 1000L)
                        totalsByPkg[pkg] = (totalsByPkg[pkg] ?: 0L) + delta
                    }
                    if (lastForegroundPkg == pkg) lastForegroundPkg = null
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    // Close any open foreground session when screen turns off
                    activeStartByPkg.forEach { (openPkg, started) ->
                        if (ts > started) {
                            val delta = (ts - started).coerceAtMost(4L * 60L * 60L * 1000L)
                            totalsByPkg[openPkg] = (totalsByPkg[openPkg] ?: 0L) + delta
                        }
                    }
                    activeStartByPkg.clear()
                    lastForegroundPkg = null
                }
            }
        }

        // Credit currently active app up to endMs (e.g., user just opened Dayleaf)
        activeStartByPkg.forEach { (openPkg, started) ->
            if (endMs > started) {
                val delta = (endMs - started).coerceAtMost(2L * 60L * 60L * 1000L)
                totalsByPkg[openPkg] = (totalsByPkg[openPkg] ?: 0L) + delta
            }
        }

        return totalsByPkg
    }

    private fun queryForegroundMillisFromDailyStats(
        usm: UsageStatsManager,
        startMs: Long,
        endMs: Long
    ): Map<String, Long> {
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, endMs)
        }.getOrNull().orEmpty()

        val totals = mutableMapOf<String, Long>()
        stats.forEach { stat ->
            val fg = stat.totalTimeInForeground
            if (fg > 0L && stat.lastTimeUsed in startMs..endMs + 3_600_000L) {
                totals[stat.packageName] = (totals[stat.packageName] ?: 0L) + fg
            }
        }
        return totals
    }

    private fun dayBoundsMillis(dateKey: String): Pair<Long, Long> {
        val parts = dateKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: 1

        val startCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = startCal.timeInMillis
            add(Calendar.DAY_OF_YEAR, 1)
            add(Calendar.MILLISECOND, -1)
        }
        val now = System.currentTimeMillis()
        val effectiveEnd = if (dateKey == DateUtils.todayKey()) {
            minOf(endCal.timeInMillis, now)
        } else {
            endCal.timeInMillis
        }
        return startCal.timeInMillis to effectiveEnd
    }

    private fun resolveAppLabel(pm: PackageManager, packageName: String): String {
        val resolved = runCatching {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info)?.toString()?.trim()
        }.getOrNull()
        if (!resolved.isNullOrBlank()) return resolved
        return packageName.substringAfterLast('.')
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }
}
