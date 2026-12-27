package com.example.data.environment

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class CitySearchResult(
    val name: String,
    val adminArea: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayName: String
        get() = listOf(name, adminArea, country)
            .filter { it.isNotBlank() }
            .distinct()
            .take(2)
            .joinToString(", ")
}

data class DayEnvironmentContext(
    val dateKey: String,
    val loggedTimeText: String,
    val locationName: String,
    val weatherCondition: String,
    val weatherCode: Int,
    val temperatureC: Double,
    val humidityPercent: Int,
    val precipitationChancePercent: Int = -1,
    val sunriseTime: String,
    val sunsetTime: String,
    val daylightMinutes: Int,
    val moonPhaseName: String,
    val moonIlluminationPercent: Int,
    val isLiveWeather: Boolean
)

class EnvironmentContextService(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun detectCoarseLocation(): Result<CitySearchResult> = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) {
            return@withContext Result.failure(IllegalStateException("Location permission not granted."))
        }
        runCatching {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            var loc = withTimeoutOrNull(4000L) {
                suspendCancellableCoroutine { cont ->
                    fusedClient.lastLocation
                        .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                }
            }
            if (loc == null) {
                val cts = CancellationTokenSource()
                loc = withTimeoutOrNull(6000L) {
                    suspendCancellableCoroutine { cont ->
                        cont.invokeOnCancellation { cts.cancel() }
                        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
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
            val found = loc ?: error("Could not determine device location yet. You can search for your city manually.")
            val cityName = reverseGeocodeCity(found.latitude, found.longitude)
                ?: "%.2f, %.2f".format(Locale.US, found.latitude, found.longitude)
            CitySearchResult(
                name = cityName,
                adminArea = "",
                country = "",
                latitude = found.latitude,
                longitude = found.longitude
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeCity(lat: Double, lon: Double): String? {
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val results = geocoder.getFromLocation(lat, lon, 1)
            val addr = results?.firstOrNull() ?: return null
            val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea
            val country = addr.countryName
            listOfNotNull(city, country).filter { it.isNotBlank() }.take(2).joinToString(", ").ifBlank { null }
        }.getOrNull()
    }

    suspend fun searchCities(query: String): Result<List<CitySearchResult>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())
        runCatching {
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=${Uri.encode(clean)}&count=6&language=en&format=json"
            val request = Request.Builder().url(url).get().build()
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("City search failed (${response.code}).")
                val json = JSONObject(body)
                val arr = json.optJSONArray("results") ?: return@use emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("name", "").trim()
                        if (name.isEmpty()) continue
                        add(
                            CitySearchResult(
                                name = name,
                                adminArea = obj.optString("admin1", "").trim(),
                                country = obj.optString("country", "").trim(),
                                latitude = obj.optDouble("latitude", 0.0),
                                longitude = obj.optDouble("longitude", 0.0)
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * Fetches real weather + sunrise/sunset from Open-Meteo (free, no key) and combines with exact Moon Phase + local time.
     * Falls back cleanly to offline astronomical calculations if network is unavailable.
     */
    suspend fun fetchEnvironmentForDate(
        dateKey: String,
        locationName: String,
        latitude: Double,
        longitude: Double,
        isToday: Boolean
    ): DayEnvironmentContext = withContext(Dispatchers.IO) {
        val moon = AstronomyCalculator.moonPhaseForDate(dateKey)
        val nowTime = AstronomyCalculator.currentTimeFormatted()
        val offlineSun = AstronomyCalculator.sunriseSunsetFor(dateKey, latitude, longitude)

        if (latitude.isNaN() || longitude.isNaN()) {
            return@withContext DayEnvironmentContext(
                dateKey = dateKey,
                loggedTimeText = nowTime,
                locationName = locationName,
                weatherCondition = "",
                weatherCode = -1,
                temperatureC = -999.0,
                humidityPercent = -1,
                precipitationChancePercent = -1,
                sunriseTime = "",
                sunsetTime = "",
                daylightMinutes = 0,
                moonPhaseName = moon.name,
                moonIlluminationPercent = moon.illuminationPercent,
                isLiveWeather = false
            )
        }

        val liveResult = runCatching {
            val url = if (isToday) {
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=${"%.4f".format(Locale.US, latitude)}" +
                    "&longitude=${"%.4f".format(Locale.US, longitude)}" +
                    "&current=temperature_2m,relative_humidity_2m,weather_code,precipitation_probability" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset,daylight_duration" +
                    "&timezone=auto&forecast_days=1"
            } else {
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=${"%.4f".format(Locale.US, latitude)}" +
                    "&longitude=${"%.4f".format(Locale.US, longitude)}" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset,daylight_duration" +
                    "&timezone=auto&start_date=$dateKey&end_date=$dateKey"
            }
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("Weather HTTP ${resp.code}")
                val root = JSONObject(body)
                val current = root.optJSONObject("current")
                val daily = root.optJSONObject("daily")

                val currentCode = current?.optInt("weather_code", -1) ?: -1
                val dailyCode = daily?.optJSONArray("weather_code")?.optInt(0, -1) ?: -1
                val wmoCode = if (currentCode >= 0) currentCode else dailyCode

                val tempC = when {
                    current != null && current.has("temperature_2m") -> current.optDouble("temperature_2m", -999.0)
                    daily != null -> {
                        val tMax = daily.optJSONArray("temperature_2m_max")?.optDouble(0, -999.0) ?: -999.0
                        val tMin = daily.optJSONArray("temperature_2m_min")?.optDouble(0, -999.0) ?: -999.0
                        if (tMax > -100 && tMin > -100) (tMax + tMin) / 2.0 else tMax
                    }
                    else -> -999.0
                }

                val humidity = current?.optInt("relative_humidity_2m", -1) ?: -1
                val dailyRainProb = daily?.optJSONArray("precipitation_probability_max")?.optInt(0, -1) ?: -1
                val currentRainProb = if (current != null && current.has("precipitation_probability")) {
                    current.optInt("precipitation_probability", -1)
                } else -1
                val rainProb = when {
                    dailyRainProb >= 0 -> dailyRainProb.coerceIn(0, 100)
                    currentRainProb >= 0 -> currentRainProb.coerceIn(0, 100)
                    else -> -1
                }
                val sunriseIso = daily?.optJSONArray("sunrise")?.optString(0, "").orEmpty()
                val sunsetIso = daily?.optJSONArray("sunset")?.optString(0, "").orEmpty()
                val daylightSec = daily?.optJSONArray("daylight_duration")?.optDouble(0, 0.0) ?: 0.0

                val sunriseFormatted = if (sunriseIso.isNotBlank()) {
                    AstronomyCalculator.formatIsoLocalTime(sunriseIso)
                } else {
                    offlineSun?.sunriseTime.orEmpty()
                }
                val sunsetFormatted = if (sunsetIso.isNotBlank()) {
                    AstronomyCalculator.formatIsoLocalTime(sunsetIso)
                } else {
                    offlineSun?.sunsetTime.orEmpty()
                }
                val daylightMins = when {
                    daylightSec > 0.0 -> (daylightSec / 60.0).roundToInt()
                    sunriseIso.isNotBlank() && sunsetIso.isNotBlank() ->
                        AstronomyCalculator.minutesBetweenIsoTimes(sunriseIso, sunsetIso)
                    else -> offlineSun?.daylightMinutes ?: 0
                }

                DayEnvironmentContext(
                    dateKey = dateKey,
                    loggedTimeText = nowTime,
                    locationName = locationName,
                    weatherCondition = wmoCodeToCondition(wmoCode),
                    weatherCode = wmoCode,
                    temperatureC = tempC,
                    humidityPercent = humidity,
                    precipitationChancePercent = rainProb,
                    sunriseTime = sunriseFormatted,
                    sunsetTime = sunsetFormatted,
                    daylightMinutes = daylightMins,
                    moonPhaseName = moon.name,
                    moonIlluminationPercent = moon.illuminationPercent,
                    isLiveWeather = true
                )
            }
        }

        liveResult.getOrElse { err ->
            Log.w(TAG, "Weather fetch fallback to offline astronomy: ${err.message}")
            DayEnvironmentContext(
                dateKey = dateKey,
                loggedTimeText = nowTime,
                locationName = locationName,
                weatherCondition = "",
                weatherCode = -1,
                temperatureC = -999.0,
                humidityPercent = -1,
                precipitationChancePercent = -1,
                sunriseTime = offlineSun?.sunriseTime.orEmpty(),
                sunsetTime = offlineSun?.sunsetTime.orEmpty(),
                daylightMinutes = offlineSun?.daylightMinutes ?: 0,
                moonPhaseName = moon.name,
                moonIlluminationPercent = moon.illuminationPercent,
                isLiveWeather = false
            )
        }
    }

    companion object {
        private const val TAG = "EnvironmentContextSvc"

        fun wmoCodeToCondition(code: Int): String = when (code) {
            0 -> "Clear Sky"
            1 -> "Mainly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55 -> "Drizzle"
            56, 57 -> "Freezing Drizzle"
            61, 63 -> "Rain"
            65 -> "Heavy Rain"
            66, 67 -> "Freezing Rain"
            71, 73, 75, 77 -> "Snow"
            80, 81, 82 -> "Rain Showers"
            85, 86 -> "Snow Showers"
            95 -> "Thunderstorm"
            96, 99 -> "Severe Storm"
            else -> ""
        }

        fun isRainyOrStormy(code: Int, condition: String): Boolean =
            code in 51..67 || code in 80..82 || code in 95..99 ||
                condition.contains("rain", ignoreCase = true) ||
                condition.contains("storm", ignoreCase = true) ||
                condition.contains("drizzle", ignoreCase = true)

        fun isSunnyOrClear(code: Int, condition: String): Boolean =
            code in 0..2 || condition.contains("clear", ignoreCase = true) || condition.contains("sun", ignoreCase = true)
    }
}
