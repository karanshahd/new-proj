package com.example.data.sync

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.example.data.DailyEntry
import com.example.data.DailyTodoItem
import com.example.data.DateUtils
import com.example.data.PeriodFlow
import com.example.data.calendar.CalendarEventItem
import com.example.data.calendar.DeviceCalendarManager
import com.example.data.health.HealthConnectManager
import com.example.data.health.HealthDaySnapshot
import com.example.data.local.BackupPreferencesStore
import com.example.data.local.DayleafDatabase
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.screen.ScreenTimeManager
import com.example.data.screen.ScreenTimeSummary
import com.example.widget.DayleafWidgetRefresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

data class AutoSyncRunResult(
    val dateKey: String,
    val updatedEntry: DailyEntry?,
    val entryChanged: Boolean,
    val screenTimeSummary: ScreenTimeSummary,
    val calendarEvents: List<CalendarEventItem>,
    val hasCalendarPermission: Boolean,
    val healthSnapshot: HealthDaySnapshot?,
    val syncedLabels: List<String>,
    val summaryText: String
)

object DayleafAutoSyncEngine {

    private const val TAG = "DayleafAutoSync"
    private val syncMutex = Mutex()

    fun mergeHealthSnapshotIntoEntry(entry: DailyEntry, snap: HealthDaySnapshot): DailyEntry {
        val mergedSources = (entry.healthSyncSources + snap.sources).distinct().take(8)
        return entry.copy(
            stepsCount = if (snap.stepsCount > 0L) maxOf(entry.stepsCount, snap.stepsCount) else entry.stepsCount,
            // Preserve manually typed sleep, resting heart rate, and period flow if already logged
            sleepHours = if (snap.sleepHours > 0.0 && entry.sleepHours <= 0.0) snap.sleepHours else entry.sleepHours,
            exerciseMinutes = if (snap.exerciseMinutes > 0L) maxOf(entry.exerciseMinutes, snap.exerciseMinutes) else entry.exerciseMinutes,
            exerciseType = if (snap.exerciseType.isNotBlank() && entry.exerciseType.isBlank()) snap.exerciseType else entry.exerciseType,
            restingHeartRate = if (snap.restingHeartRate > 0L && entry.restingHeartRate <= 0L) snap.restingHeartRate else entry.restingHeartRate,
            periodFlow = if (snap.periodFlow != PeriodFlow.NONE && entry.periodFlow == PeriodFlow.NONE.name) {
                snap.periodFlow.name
            } else {
                entry.periodFlow
            },
            healthSyncSources = mergedSources
        )
    }

    suspend fun runSyncForToday(
        context: Context,
        isBackground: Boolean,
        autoImportCalendarTodos: Boolean
    ): AutoSyncRunResult = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val todayKey = DateUtils.todayKey()
            val dao = DayleafDatabase.getInstance(appContext).dayleafDao()
            val prefsStore = BackupPreferencesStore(appContext)
            val originalEntry = dao.getEntryByDateKeyOnce(todayKey)?.toDomain()
                ?: DailyEntry.blankFor(todayKey)
            var workingEntry = originalEntry
            val syncedLabels = mutableListOf<String>()
            val nowMs = System.currentTimeMillis()

            // 1. Phone Screen Time (UsageStatsManager)
            val screenTimeSummary = runCatching {
                ScreenTimeManager.queryScreenTimeForDate(appContext, todayKey)
            }.getOrElse {
                ScreenTimeSummary(dateKey = todayKey, hasPermission = false)
            }
            if (screenTimeSummary.hasPermission) {
                syncedLabels.add("Screen Time")
                if (screenTimeSummary.totalMinutes > 0L) {
                    val liveMinutes = maxOf(workingEntry.screenTimeMinutes, screenTimeSummary.totalMinutes)
                    if (liveMinutes != workingEntry.screenTimeMinutes) {
                        workingEntry = workingEntry.copy(screenTimeMinutes = liveMinutes)
                    }
                }
            }

            // 2. Health Connect (Steps, Sleep, Exercise, Resting HR, Cycle)
            var healthSnapshot: HealthDaySnapshot? = null
            runCatching {
                val healthManager = HealthConnectManager(appContext)
                val snapRes = healthManager.readDaySnapshot(
                    dateKey = todayKey,
                    requireBackgroundPermission = isBackground
                )
                snapRes.onSuccess { snap ->
                    healthSnapshot = snap
                    syncedLabels.add("Health")
                    if (snap.hasAnyData()) {
                        workingEntry = mergeHealthSnapshotIntoEntry(workingEntry, snap)
                        prefsStore.setLastHealthSyncEpochMs(nowMs)
                    }
                }
            }.onFailure { err ->
                Log.d(TAG, "Health Connect auto-sync skipped: ${err.message}")
            }

            // 3. Device Calendar (CalendarContract.Instances -> optional auto-import to today's To-Dos)
            val hasCalendarPermission = DeviceCalendarManager.hasPermission(appContext)
            val calendarEvents = if (hasCalendarPermission) {
                runCatching {
                    DeviceCalendarManager.loadEventsForDate(appContext, todayKey)
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            if (hasCalendarPermission) {
                syncedLabels.add("Calendar")
                if (autoImportCalendarTodos && calendarEvents.isNotEmpty()) {
                    val existingIds = workingEntry.dailyTodos
                        .mapNotNull { it.sourceCalendarEventId.takeIf { id -> id.isNotBlank() } }
                        .toSet()
                    val newItems = calendarEvents
                        .filter { it.id !in existingIds }
                        .map { ev ->
                            DailyTodoItem(
                                id = UUID.randomUUID().toString(),
                                title = ev.title,
                                timeLabel = ev.timeLabel,
                                completed = false,
                                sourceCalendarEventId = ev.id
                            )
                        }
                    if (newItems.isNotEmpty()) {
                        workingEntry = workingEntry.copy(
                            dailyTodos = workingEntry.dailyTodos + newItems
                        )
                    }
                }
            }

            val entryChanged = workingEntry != originalEntry
            val finalEntry = if (entryChanged) {
                val stamped = workingEntry.copy(updatedAtMillis = nowMs)
                dao.upsertEntry(stamped.toEntity())
                DayleafWidgetRefresher.refreshAll(appContext)
                stamped
            } else {
                originalEntry
            }

            val modeTag = if (isBackground) "Background" else "Live"
            val summaryText = if (syncedLabels.isEmpty()) {
                "No integrations connected yet"
            } else {
                "${syncedLabels.joinToString(" • ")} ($modeTag)"
            }
            if (syncedLabels.isNotEmpty()) {
                prefsStore.recordAutoSyncResult(nowMs, summaryText)
            }

            AutoSyncRunResult(
                dateKey = todayKey,
                updatedEntry = if (entryChanged) finalEntry else null,
                entryChanged = entryChanged,
                screenTimeSummary = screenTimeSummary,
                calendarEvents = calendarEvents,
                hasCalendarPermission = hasCalendarPermission,
                healthSnapshot = healthSnapshot,
                syncedLabels = syncedLabels,
                summaryText = summaryText
            )
        }
    }
}

object DayleafBackgroundSyncScheduler {

    private const val TAG = "DayleafBgSyncSched"
    const val JOB_ID = 9401

    /**
     * Android's JobScheduler enforces a 15-minute minimum period for periodic background jobs.
     * When the user selects 5 minutes, Dayleaf refreshes live every 5 minutes while open
     * and refreshes every 15 minutes in the background when closed.
     */
    fun effectiveBackgroundMinutes(requestedMinutes: Int): Int {
        if (requestedMinutes <= 0) return 0
        return maxOf(15, requestedMinutes)
    }

    fun syncSchedule(context: Context, intervalMinutes: Int) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        val bgMinutes = effectiveBackgroundMinutes(intervalMinutes)
        if (bgMinutes <= 0) {
            scheduler.cancel(JOB_ID)
            return
        }

        val periodMs = bgMinutes * 60_000L
        val existing = scheduler.getPendingJob(JOB_ID)
        if (existing != null && existing.intervalMillis == periodMs) {
            return
        }

        val component = ComponentName(context.applicationContext, DayleafBackgroundSyncService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID, component)
            .setPeriodic(periodMs)
            .setPersisted(true)
            .setRequiresCharging(false)
            .setRequiresDeviceIdle(false)
            .build()

        val result = runCatching { scheduler.schedule(jobInfo) }.getOrDefault(JobScheduler.RESULT_FAILURE)
        if (result != JobScheduler.RESULT_SUCCESS) {
            Log.w(TAG, "Failed to schedule Dayleaf background auto-sync job")
        }
    }

    fun isScheduled(context: Context): Boolean {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return false
        return scheduler.getPendingJob(JOB_ID) != null
    }
}

class DayleafBackgroundSyncService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        if (params == null) return false
        val appContext = applicationContext
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            try {
                val prefs = BackupPreferencesStore(appContext).preferencesFlow.first()
                if (prefs.autoSyncIntervalMinutes > 0) {
                    DayleafAutoSyncEngine.runSyncForToday(
                        context = appContext,
                        isBackground = true,
                        autoImportCalendarTodos = prefs.autoSyncCalendarToTodos
                    )
                }
            } catch (t: Throwable) {
                Log.w("DayleafBgSyncService", "Background sync encountered error: ${t.message}")
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = null
        return true
    }
}
