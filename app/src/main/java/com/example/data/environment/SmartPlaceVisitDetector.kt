package com.example.data.environment

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.data.DateUtils
import com.example.data.PlaceCategory
import com.example.data.VisitedPlaceItem
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Persisted foreground anchor representing where the user appears to be staying right now.
 * Stored across sessions in DataStore so dwell duration accumulates naturally when the user
 * opens Dayleaf at a place and opens it again later — without ever requiring background location.
 */
data class SmartDwellAnchor(
    val latitude: Double,
    val longitude: Double,
    val firstSeenMs: Long,
    val lastSeenMs: Long,
    val placeName: String,
    val areaLabel: String,
    val loggedPlaceId: String = "",
    val loggedDateKey: String = ""
) {
    fun toJson(): String = JSONObject().apply {
        put("lat", latitude)
        put("lon", longitude)
        put("firstSeenMs", firstSeenMs)
        put("lastSeenMs", lastSeenMs)
        put("placeName", placeName)
        put("areaLabel", areaLabel)
        put("loggedPlaceId", loggedPlaceId)
        put("loggedDateKey", loggedDateKey)
    }.toString()

    companion object {
        fun fromJson(raw: String): SmartDwellAnchor? {
            if (raw.isBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val lat = obj.optDouble("lat", Double.NaN)
                val lon = obj.optDouble("lon", Double.NaN)
                val first = obj.optLong("firstSeenMs", 0L)
                val last = obj.optLong("lastSeenMs", first)
                if (lat.isNaN() || lon.isNaN() || first <= 0L) return null
                SmartDwellAnchor(
                    latitude = lat,
                    longitude = lon,
                    firstSeenMs = first,
                    lastSeenMs = last,
                    placeName = obj.optString("placeName", ""),
                    areaLabel = obj.optString("areaLabel", ""),
                    loggedPlaceId = obj.optString("loggedPlaceId", ""),
                    loggedDateKey = obj.optString("loggedDateKey", "")
                )
            }.getOrNull()
        }
    }
}

data class LocationFixSample(
    val latitude: Double,
    val longitude: Double,
    val speedMps: Float,
    val hasSpeed: Boolean,
    val accuracyMeters: Float,
    val timestampMs: Long,
    val placeName: String,
    val areaLabel: String
)

sealed class SmartVisitOutcome {
    data object PermissionMissing : SmartVisitOutcome()
    data object NoFixAvailable : SmartVisitOutcome()
    data class InTransitIgnored(
        val speedKmh: Int,
        val areaLabel: String
    ) : SmartVisitOutcome()

    data class MonitoringStay(
        val updatedAnchor: SmartDwellAnchor,
        val elapsedMinutes: Int,
        val thresholdMinutes: Int
    ) : SmartVisitOutcome()

    data class ConfirmedNewVisit(
        val updatedAnchor: SmartDwellAnchor,
        val visitItem: VisitedPlaceItem,
        val matchedKnownSpot: Boolean
    ) : SmartVisitOutcome()

    data class UpdatedExistingVisit(
        val updatedAnchor: SmartDwellAnchor,
        val visitId: String,
        val newDurationMinutes: Int,
        val placeName: String
    ) : SmartVisitOutcome()
}

/**
 * Play-Policy compliant Smart Stay / Dwell Detector.
 * Uses ONLY foreground coarse location (`ACCESS_COARSE_LOCATION`).
 * Filters out driving, trains, buses, and brief passing stops by checking both instantaneous speed
 * and sustained dwell within a stationary radius before auto-logging a real visited place.
 */
class SmartPlaceVisitDetector(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun captureLocationFix(): LocationFixSample? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) return@withContext null
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        var loc: Location? = withTimeoutOrNull(5000L) {
            suspendCancellableCoroutine { cont ->
                cont.invokeOnCancellation { cts.cancel() }
                fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
        }
        if (loc == null) {
            loc = withTimeoutOrNull(3000L) {
                suspendCancellableCoroutine { cont ->
                    fusedClient.lastLocation
                        .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                }
            }
        }
        if (loc == null) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            loc = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        }
        val found = loc ?: return@withContext null
        val (placeName, areaLabel) = reverseGeocodeSpot(found.latitude, found.longitude)
        LocationFixSample(
            latitude = found.latitude,
            longitude = found.longitude,
            speedMps = if (found.hasSpeed()) found.speed else 0f,
            hasSpeed = found.hasSpeed(),
            accuracyMeters = if (found.hasAccuracy()) found.accuracy else 150f,
            timestampMs = System.currentTimeMillis(),
            placeName = placeName,
            areaLabel = areaLabel
        )
    }

    /**
     * Evaluates a newly captured location fix against the previous dwell anchor & known places.
     * - Ignores fixes when moving faster than ~9 km/h (in transit / travelling).
     * - Resets the anchor if the user moved outside the stationary radius (> 350m).
     * - Confirms and auto-adds a visit once dwell reaches [minDwellMinutes].
     * - Updates duration in-place if the user stays longer at the same confirmed spot today.
     */
    fun evaluateFix(
        fix: LocationFixSample,
        previousAnchor: SmartDwellAnchor?,
        todayLoggedPlaces: List<VisitedPlaceItem>,
        historicalPlaces: List<VisitedPlaceItem>,
        minDwellMinutes: Int,
        todayDateKey: String = DateUtils.todayKey()
    ): SmartVisitOutcome {
        val thresholdMins = minDwellMinutes.coerceIn(5, 60)

        // 1. Direct speed check — clearly travelling (car, bus, train, cycling)
        if (fix.hasSpeed && fix.speedMps > MAX_STATIONARY_SPEED_MPS) {
            return SmartVisitOutcome.InTransitIgnored(
                speedKmh = (fix.speedMps * 3.6f).roundToInt(),
                areaLabel = fix.areaLabel.ifBlank { fix.placeName }
            )
        }

        // Dynamic stationary radius accounts for coarse cell/Wi-Fi accuracy (350m..650m)
        val stationaryRadiusMeters = fix.accuracyMeters.coerceIn(350f, 650f).toDouble()

        val prev = previousAnchor
        if (prev != null) {
            val distMeters = distanceMeters(prev.latitude, prev.longitude, fix.latitude, fix.longitude)
            val elapsedMs = (fix.timestampMs - prev.firstSeenMs).coerceAtLeast(0L)
            val sinceLastMs = (fix.timestampMs - prev.lastSeenMs).coerceAtLeast(1L)
            val impliedSpeedMps = distMeters / (sinceLastMs / 1000.0)

            // If user moved significantly AND was travelling at transit speed, ignore as transit
            if (distMeters > stationaryRadiusMeters && impliedSpeedMps > MAX_TRANSIT_IMPLIED_SPEED_MPS && sinceLastMs < 20 * 60_000L) {
                return SmartVisitOutcome.InTransitIgnored(
                    speedKmh = (impliedSpeedMps * 3.6).roundToInt().coerceAtLeast(10),
                    areaLabel = fix.areaLabel.ifBlank { fix.placeName }
                )
            }

            // If still within the same stationary spot (and not stale > 6 hours gap)
            val sameDayOrRecent = sinceLastMs <= MAX_CONTINUOUS_GAP_MS
            if (distMeters <= stationaryRadiusMeters && sameDayOrRecent) {
                val elapsedMinutes = (elapsedMs / 60_000L).toInt().coerceAtLeast(0)
                val bestName = prev.placeName.ifBlank { fix.placeName }
                val bestArea = prev.areaLabel.ifBlank { fix.areaLabel }

                // Already logged this exact stay today -> update duration cleanly instead of duplicating
                if (prev.loggedDateKey == todayDateKey && prev.loggedPlaceId.isNotBlank()) {
                    val existing = todayLoggedPlaces.firstOrNull { it.id == prev.loggedPlaceId }
                    if (existing != null) {
                        val updatedDuration = elapsedMinutes.coerceIn(thresholdMins, 960)
                        val updatedAnchor = prev.copy(
                            lastSeenMs = fix.timestampMs,
                            placeName = bestName,
                            areaLabel = bestArea
                        )
                        return SmartVisitOutcome.UpdatedExistingVisit(
                            updatedAnchor = updatedAnchor,
                            visitId = existing.id,
                            newDurationMinutes = updatedDuration,
                            placeName = existing.name
                        )
                    }
                }

                // Reached confirmed dwell threshold -> auto-log this place!
                if (elapsedMinutes >= thresholdMins) {
                    // Check if user already logged a place within stationary radius today (avoid duplicate)
                    val nearbyToday = todayLoggedPlaces.firstOrNull { p ->
                        p.hasCoordinates &&
                            distanceMeters(p.latitude, p.longitude, fix.latitude, fix.longitude) <= stationaryRadiusMeters
                    }
                    if (nearbyToday != null) {
                        val updatedDuration = maxOf(nearbyToday.durationMinutes, elapsedMinutes).coerceAtMost(960)
                        val updatedAnchor = prev.copy(
                            lastSeenMs = fix.timestampMs,
                            loggedPlaceId = nearbyToday.id,
                            loggedDateKey = todayDateKey
                        )
                        return SmartVisitOutcome.UpdatedExistingVisit(
                            updatedAnchor = updatedAnchor,
                            visitId = nearbyToday.id,
                            newDurationMinutes = updatedDuration,
                            placeName = nearbyToday.name
                        )
                    }

                    // Match a known saved spot from past days (e.g. Home, Office, favorite cafe)
                    val knownMatch = findNearestKnownPlace(
                        lat = fix.latitude,
                        lon = fix.longitude,
                        radiusMeters = stationaryRadiusMeters,
                        historicalPlaces = historicalPlaces
                    )

                    val resolvedName = knownMatch?.name?.takeIf { it.isNotBlank() }
                        ?: bestName.ifBlank { bestArea.ifBlank { "Visited Spot" } }
                    val resolvedCategory = knownMatch?.resolvedCategory
                        ?: inferCategoryFromName(resolvedName, bestArea)
                    val resolvedArea = knownMatch?.areaLabel?.takeIf { it.isNotBlank() }
                        ?: bestArea

                    val newId = UUID.randomUUID().toString()
                    val arrivedFormatted = formatEpochTime(prev.firstSeenMs)
                    val visit = VisitedPlaceItem(
                        id = newId,
                        name = resolvedName.take(70),
                        category = resolvedCategory.name,
                        areaLabel = resolvedArea.take(70),
                        latitude = fix.latitude,
                        longitude = fix.longitude,
                        arrivedTimeText = arrivedFormatted,
                        durationMinutes = elapsedMinutes.coerceIn(thresholdMins, 960),
                        note = "Auto-detected visit",
                        createdAtMillis = prev.firstSeenMs
                    )
                    val confirmedAnchor = prev.copy(
                        lastSeenMs = fix.timestampMs,
                        placeName = resolvedName,
                        areaLabel = resolvedArea,
                        loggedPlaceId = newId,
                        loggedDateKey = todayDateKey
                    )
                    return SmartVisitOutcome.ConfirmedNewVisit(
                        updatedAnchor = confirmedAnchor,
                        visitItem = visit,
                        matchedKnownSpot = knownMatch != null
                    )
                }

                // Still accumulating dwell time — keep monitoring without adding yet
                val monitoringAnchor = prev.copy(
                    lastSeenMs = fix.timestampMs,
                    placeName = bestName,
                    areaLabel = bestArea
                )
                return SmartVisitOutcome.MonitoringStay(
                    updatedAnchor = monitoringAnchor,
                    elapsedMinutes = elapsedMinutes,
                    thresholdMinutes = thresholdMins
                )
            }
        }

        // Start a brand-new candidate stay anchor at this spot (not logged until dwell threshold passes)
        val knownSpot = findNearestKnownPlace(
            lat = fix.latitude,
            lon = fix.longitude,
            radiusMeters = stationaryRadiusMeters,
            historicalPlaces = historicalPlaces
        )
        val newAnchor = SmartDwellAnchor(
            latitude = fix.latitude,
            longitude = fix.longitude,
            firstSeenMs = fix.timestampMs,
            lastSeenMs = fix.timestampMs,
            placeName = knownSpot?.name?.ifBlank { fix.placeName } ?: fix.placeName,
            areaLabel = knownSpot?.areaLabel?.ifBlank { fix.areaLabel } ?: fix.areaLabel
        )
        return SmartVisitOutcome.MonitoringStay(
            updatedAnchor = newAnchor,
            elapsedMinutes = 0,
            thresholdMinutes = thresholdMins
        )
    }

    private fun findNearestKnownPlace(
        lat: Double,
        lon: Double,
        radiusMeters: Double,
        historicalPlaces: List<VisitedPlaceItem>
    ): VisitedPlaceItem? {
        return historicalPlaces
            .filter { it.hasCoordinates && it.name.isNotBlank() }
            .map { place -> place to distanceMeters(lat, lon, place.latitude, place.longitude) }
            .filter { (_, dist) -> dist <= radiusMeters }
            .minByOrNull { (_, dist) -> dist }
            ?.first
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeSpot(lat: Double, lon: Double): Pair<String, String> {
        val fallbackCoords = "%.3f, %.3f".format(Locale.US, lat, lon)
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                ?: return fallbackCoords to ""
            val feature = addr.featureName?.trim()?.takeIf {
                it.length >= 3 && !it.all { ch -> ch.isDigit() || ch == '-' || ch == '/' }
            }
            val subLocality = addr.subLocality?.trim()?.takeIf { it.isNotBlank() }
            val thoroughfare = addr.thoroughfare?.trim()?.takeIf { it.isNotBlank() }
            val locality = addr.locality?.trim()?.takeIf { it.isNotBlank() }
            val admin = addr.adminArea?.trim()?.takeIf { it.isNotBlank() }

            val spotName = feature ?: subLocality ?: thoroughfare ?: locality ?: fallbackCoords
            val area = listOfNotNull(subLocality, locality, admin)
                .distinct()
                .filterNot { it.equals(spotName, ignoreCase = true) }
                .take(2)
                .joinToString(", ")
                .ifBlank { locality ?: admin.orEmpty() }
            spotName to area
        }.getOrDefault(fallbackCoords to "")
    }

    companion object {
        private const val MAX_STATIONARY_SPEED_MPS = 2.5f // ~9 km/h
        private const val MAX_TRANSIT_IMPLIED_SPEED_MPS = 2.8 // ~10 km/h
        private const val MAX_CONTINUOUS_GAP_MS = 6L * 60L * 60L * 1000L // 6 hours

        fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c
        }

        fun inferCategoryFromName(name: String, area: String): PlaceCategory {
            val lower = "$name $area".lowercase(Locale.US)
            return when {
                listOf("coffee", "cafe", "bakery", "restaurant", "bistro", "kitchen", "bar", "diner", "grill", "pizza").any { it in lower } ->
                    PlaceCategory.CAFE
                listOf("gym", "fitness", "yoga", "pilates", "crossfit", "club", "stadium", "court", "pool").any { it in lower } ->
                    PlaceCategory.GYM
                listOf("park", "garden", "lake", "trail", "beach", "forest", "hill", "botanical").any { it in lower } ->
                    PlaceCategory.OUTDOORS
                listOf("mall", "market", "plaza", "store", "shop", "supermarket", "mart", "boutique").any { it in lower } ->
                    PlaceCategory.SHOPPING
                listOf("office", "tech park", "tower", "campus", "cowork", "studio", "hq", "business").any { it in lower } ->
                    PlaceCategory.WORK
                listOf("hospital", "clinic", "pharmacy", "dental", "medical", "bank", "post").any { it in lower } ->
                    PlaceCategory.ERRANDS
                listOf("airport", "station", "terminal", "hotel", "resort").any { it in lower } ->
                    PlaceCategory.TRAVEL
                listOf("home", "apartment", "residency", "villa", "house").any { it in lower } ->
                    PlaceCategory.HOME
                else -> PlaceCategory.OTHER
            }
        }

        private fun formatEpochTime(epochMs: Long): String {
            return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(epochMs))
        }
    }
}
