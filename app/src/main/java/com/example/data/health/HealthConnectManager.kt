package com.example.data.health

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.result.contract.ActivityResultContract
import androidx.annotation.RequiresApi
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.MenstruationFlowRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.data.DateUtils
import com.example.data.PeriodFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

class HealthConnectPermissionsRequiredException :
    SecurityException("Health Connect permissions are required before syncing.")

class HealthConnectBackgroundPermissionRequiredException :
    SecurityException("Health Connect background read permission is required to sync while closed.")

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_OR_INSTALL_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectStatus(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val grantedPermissions: Set<String> = emptySet(),
    val requiredPermissionCount: Int = 7,
    val installedTrackerApps: List<String> = emptyList(),
    val isSyncing: Boolean = false,
    val lastSyncedSources: List<String> = emptyList(),
    val backgroundReadSupported: Boolean = false
) {
    val grantedDataPermissionsCount: Int
        get() = grantedPermissions.count { it != HealthConnectManager.BACKGROUND_READ_PERMISSION }

    val hasAnyPermission: Boolean
        get() = grantedDataPermissionsCount > 0

    val hasAllPermissions: Boolean
        get() = requiredPermissionCount > 0 && grantedDataPermissionsCount >= requiredPermissionCount

    val hasBackgroundPermission: Boolean
        get() = HealthConnectManager.BACKGROUND_READ_PERMISSION in grantedPermissions
}

data class HealthDaySnapshot(
    val dateKey: String,
    val stepsCount: Long = 0L,
    val sleepHours: Double = 0.0,
    val exerciseMinutes: Long = 0L,
    val exerciseType: String = "",
    val restingHeartRate: Long = 0L,
    val periodFlow: PeriodFlow = PeriodFlow.NONE,
    val sources: List<String> = emptyList()
) {
    fun hasAnyData(): Boolean =
        stepsCount > 0L || sleepHours > 0.0 || exerciseMinutes > 0L ||
            restingHeartRate > 0L || periodFlow != PeriodFlow.NONE
}

class HealthConnectManager(private val context: Context) {

    val requiredPermissions: Set<String>
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            buildPermissionsSet()
        } else {
            emptySet()
        }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPermissionsSet(): Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(MenstruationPeriodRecord::class),
        HealthPermission.getReadPermission(MenstruationFlowRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class)
    )

    suspend fun isBackgroundReadSupported(): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@withContext false
        if (getAvailability() != HealthConnectAvailability.AVAILABLE) return@withContext false
        runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            client.features.getFeatureStatus(
                HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND
            ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        }.getOrDefault(false)
    }

    suspend fun requiredPermissionsForRequest(includeBackground: Boolean = true): Set<String> {
        val base = requiredPermissions
        if (!includeBackground || base.isEmpty()) return base
        return if (isBackgroundReadSupported()) {
            base + BACKGROUND_READ_PERMISSION
        } else {
            base
        }
    }

    fun createPermissionContract(): ActivityResultContract<Set<String>, Set<String>>? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { PermissionController.createRequestPermissionResultContract() }.getOrNull()
        } else {
            null
        }
    }

    fun getAvailability(): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return HealthConnectAvailability.UNAVAILABLE
        return runCatching {
            val status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HealthConnectClient.getSdkStatus(context)
            } else {
                HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)
            }
            when (status) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                    HealthConnectAvailability.UPDATE_OR_INSTALL_REQUIRED
                else -> HealthConnectAvailability.UNAVAILABLE
            }
        }.getOrDefault(HealthConnectAvailability.UNAVAILABLE)
    }

    fun detectInstalledTrackerApps(): List<String> {
        val pm = context.packageManager
        return TRACKER_PACKAGES.mapNotNull { (pkg, label) ->
            val installed = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            }.getOrDefault(false)
            if (installed) label else null
        }
    }

    fun openTrackerApp(activityContext: Context, appName: String): Boolean {
        val pkg = TRACKER_PACKAGES.firstOrNull { (_, label) -> label.equals(appName, ignoreCase = true) }?.first
            ?: return false
        val launchIntent = activityContext.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        return runCatching {
            activityContext.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    suspend fun getGrantedPermissions(): Set<String> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@withContext emptySet()
        if (getAvailability() != HealthConnectAvailability.AVAILABLE) return@withContext emptySet()
        runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            client.permissionController.getGrantedPermissions()
        }.getOrElse { err ->
            Log.w(TAG, "Unable to read granted Health Connect permissions: ${err.message}")
            emptySet()
        }
    }

    fun openAppHealthPermissions(activityContext: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val manageAppIntent = Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS").apply {
                putExtra(Intent.EXTRA_PACKAGE_NAME, activityContext.packageName)
            }
            val launched = runCatching {
                activityContext.startActivity(manageAppIntent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return openHealthConnectSettings(activityContext)
    }

    fun openHealthConnectSettings(activityContext: Context): Boolean {
        val intents = listOf(
            Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS),
            Intent("android.health.connect.action.HEALTH_HOME_SETTINGS"),
            Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS")
        )
        for (intent in intents) {
            val launched = runCatching {
                activityContext.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    fun openHealthConnectInstallPage(activityContext: Context) {
        val uri = Uri.parse(
            "market://details?id=$PROVIDER_PACKAGE_NAME&url=healthconnect%3A%2F%2Fonboarding"
        )
        val fallbackUri = Uri.parse(
            "https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE_NAME"
        )
        runCatching {
            activityContext.startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.android.vending")
                putExtra("overlay", true)
            })
        }.onFailure {
            runCatching { activityContext.startActivity(Intent(Intent.ACTION_VIEW, fallbackUri)) }
        }
    }

    suspend fun readDaySnapshot(
        dateKey: String,
        requireBackgroundPermission: Boolean = false
    ): Result<HealthDaySnapshot> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return@withContext Result.failure(IllegalStateException("Health Connect requires Android 8.0 or higher."))
        }
        if (getAvailability() != HealthConnectAvailability.AVAILABLE) {
            return@withContext Result.failure(IllegalStateException("Health Connect is not available on this device."))
        }
        runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            val dataGranted = granted - BACKGROUND_READ_PERMISSION
            if (dataGranted.isEmpty()) {
                throw HealthConnectPermissionsRequiredException()
            }
            if (requireBackgroundPermission && BACKGROUND_READ_PERMISSION !in granted) {
                throw HealthConnectBackgroundPermissionRequiredException()
            }
            readDayInternal(client, dateKey, granted)
        }
    }

    suspend fun readRecentDays(days: Int = 14): Result<List<HealthDaySnapshot>> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return@withContext Result.failure(IllegalStateException("Health Connect requires Android 8.0 or higher."))
        }
        if (getAvailability() != HealthConnectAvailability.AVAILABLE) {
            return@withContext Result.failure(IllegalStateException("Health Connect is not available on this device."))
        }
        runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (granted.isEmpty()) {
                throw HealthConnectPermissionsRequiredException()
            }
            val today = DateUtils.todayKey()
            val keys = DateUtils.lastNDaysKeys(days.coerceIn(1, 30), today)
            keys.map { dk -> readDayInternal(client, dk, granted) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readDayInternal(
        client: HealthConnectClient,
        dateKey: String,
        granted: Set<String>
    ): HealthDaySnapshot {
        val zone = ZoneId.systemDefault()
        val localDate = LocalDate.parse(dateKey)
        val dayStart = localDate.atStartOfDay(zone).toInstant()
        val dayEnd = localDate.plusDays(1).atStartOfDay(zone).toInstant()
        val sources = linkedSetOf<String>()

        // 1. Steps (aggregated to avoid double counting across Samsung Health / Fitbit / Strava)
        var totalSteps = 0L
        if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
            runCatching {
                val agg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                    )
                )
                totalSteps = agg[StepsRecord.COUNT_TOTAL] ?: 0L
                agg.dataOrigins.forEach { origin ->
                    sources.add(friendlyAppName(origin.packageName))
                }
            }
        }

        // 2. Sleep (sessions ending on this day: window from previous evening 18:00 to today 20:00)
        var sleepHours = 0.0
        if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
            val sleepWindowStart = localDate.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
            val sleepWindowEnd = localDate.atTime(20, 0).atZone(zone).toInstant()
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(sleepWindowStart, sleepWindowEnd)
                    )
                )
                val relevant = resp.records.filter { rec ->
                    val endDate = rec.endTime.atZone(zone).toLocalDate()
                    endDate == localDate
                }
                if (relevant.isNotEmpty()) {
                    val totalMin = relevant.sumOf { rec ->
                        ((rec.endTime.epochSecond - rec.startTime.epochSecond) / 60L).coerceAtLeast(0L)
                    }
                    sleepHours = ((totalMin / 60.0) * 2.0).roundToInt() / 2.0
                    relevant.forEach { sources.add(friendlyAppName(it.metadata.dataOrigin.packageName)) }
                }
            }
        }

        // 3. Exercise workouts (Strava, Samsung Health, Fitbit workouts)
        var exerciseMinutes = 0L
        var exerciseType = ""
        if (HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = ExerciseSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                    )
                )
                if (resp.records.isNotEmpty()) {
                    var longestMin = 0L
                    resp.records.forEach { rec ->
                        val mins = ((rec.endTime.epochSecond - rec.startTime.epochSecond) / 60L).coerceAtLeast(1L)
                        exerciseMinutes += mins
                        if (mins >= longestMin) {
                            longestMin = mins
                            exerciseType = mapExerciseType(rec.exerciseType)
                        }
                        sources.add(friendlyAppName(rec.metadata.dataOrigin.packageName))
                    }
                }
            }
        }

        // 4. Resting Heart Rate (or average Heart Rate fallback)
        var restingHr = 0L
        if (HealthPermission.getReadPermission(RestingHeartRateRecord::class) in granted) {
            runCatching {
                val agg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(RestingHeartRateRecord.BPM_AVG),
                        timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                    )
                )
                restingHr = agg[RestingHeartRateRecord.BPM_AVG] ?: 0L
                agg.dataOrigins.forEach { sources.add(friendlyAppName(it.packageName)) }
            }
        }
        if (restingHr == 0L && HealthPermission.getReadPermission(HeartRateRecord::class) in granted) {
            runCatching {
                val agg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(HeartRateRecord.BPM_MIN),
                        timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                    )
                )
                restingHr = agg[HeartRateRecord.BPM_MIN] ?: 0L
            }
        }

        // 5. Menstruation / Period Cycles (Samsung Health, Fitbit, Clue, Flo via Health Connect)
        var periodFlow = PeriodFlow.NONE
        if (HealthPermission.getReadPermission(MenstruationFlowRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = MenstruationFlowRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                    )
                )
                val latestFlow = resp.records.lastOrNull()
                if (latestFlow != null) {
                    periodFlow = when (latestFlow.flow) {
                        MenstruationFlowRecord.FLOW_HEAVY -> PeriodFlow.HEAVY
                        MenstruationFlowRecord.FLOW_MEDIUM -> PeriodFlow.MEDIUM
                        MenstruationFlowRecord.FLOW_LIGHT -> PeriodFlow.LIGHT
                        else -> PeriodFlow.LIGHT
                    }
                    sources.add(friendlyAppName(latestFlow.metadata.dataOrigin.packageName))
                }
            }
        }
        if (periodFlow == PeriodFlow.NONE && HealthPermission.getReadPermission(MenstruationPeriodRecord::class) in granted) {
            runCatching {
                val periodLookback = dayStart.minusSeconds(14L * 86400L)
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = MenstruationPeriodRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(periodLookback, dayEnd)
                    )
                )
                val covering = resp.records.firstOrNull { rec ->
                    !rec.startTime.isAfter(dayEnd) && !rec.endTime.isBefore(dayStart)
                }
                if (covering != null) {
                    periodFlow = PeriodFlow.MEDIUM
                    sources.add(friendlyAppName(covering.metadata.dataOrigin.packageName))
                }
            }
        }

        return HealthDaySnapshot(
            dateKey = dateKey,
            stepsCount = totalSteps.coerceIn(0L, 200000L),
            sleepHours = sleepHours.coerceIn(0.0, 24.0),
            exerciseMinutes = exerciseMinutes.coerceIn(0L, 600L),
            exerciseType = exerciseType,
            restingHeartRate = restingHr.coerceIn(0L, 240L),
            periodFlow = periodFlow,
            sources = sources.filter { it.isNotBlank() }.toList()
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun mapExerciseType(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "Run"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Walk"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA,
        ExerciseSessionRecord.EXERCISE_TYPE_PILATES -> "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING,
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS -> "Strength"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Swim"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING,
        ExerciseSessionRecord.EXERCISE_TYPE_BOOT_CAMP -> "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING -> "Stretch"
        else -> "Walk"
    }

    private fun friendlyAppName(packageName: String): String = when {
        packageName.contains("shealth", ignoreCase = true) -> "Samsung Health"
        packageName.contains("fitbit", ignoreCase = true) -> "Fitbit"
        packageName.contains("strava", ignoreCase = true) -> "Strava"
        packageName.contains("fitness", ignoreCase = true) -> "Google Fit"
        packageName.contains("garmin", ignoreCase = true) -> "Garmin"
        packageName.contains("oura", ignoreCase = true) -> "Oura"
        packageName.contains("clue", ignoreCase = true) -> "Clue"
        packageName.contains("flo", ignoreCase = true) -> "Flo"
        else -> "Health Connect"
    }

    companion object {
        private const val TAG = "HealthConnectMgr"
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"
        const val BACKGROUND_READ_PERMISSION = HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND
        private val TRACKER_PACKAGES = listOf(
            "com.sec.android.app.shealth" to "Samsung Health",
            "com.fitbit.FitbitMobile" to "Fitbit",
            "com.strava" to "Strava",
            "com.google.android.apps.fitness" to "Google Fit"
        )
    }
}
