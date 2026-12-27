package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyEntry
import com.example.data.PeriodFlow
import com.example.data.TrackerCatalog
import com.example.data.environment.AstronomyCalculator
import com.example.data.environment.CitySearchResult
import com.example.data.environment.CycleStatusInfo
import com.example.data.health.HealthConnectAvailability
import com.example.data.health.HealthConnectStatus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.HealthConnectGuideMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkyWeatherContextCard(
    dateKey: String,
    entry: DailyEntry,
    savedLocationName: String,
    isLoadingWeather: Boolean,
    healthStatus: HealthConnectStatus,
    onRefreshWeather: () -> Unit,
    onOpenLocationPicker: () -> Unit,
    onSyncHealthToday: () -> Unit
) {
    val computedMoon = remember(dateKey) { AstronomyCalculator.moonPhaseForDate(dateKey) }
    val moonName = entry.moonPhaseName.ifBlank { computedMoon.name }
    val moonIllum = if (entry.moonIlluminationPercent >= 0) entry.moonIlluminationPercent else computedMoon.illuminationPercent
    val displayTime = entry.loggedTimeText.ifBlank { AstronomyCalculator.currentTimeFormatted() }
    val locationLabel = entry.locationName.ifBlank { savedLocationName }.ifBlank { "Set City / Location" }
    val hasWeather = entry.hasWeather

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sky_weather_context_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: Time + Location Pill + Refresh Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Local time",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = displayTime,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onOpenLocationPicker)
                            .testTag("set_weather_location_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Choose weather location",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = locationLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        if (savedLocationName.isBlank() && entry.locationName.isBlank()) {
                            onOpenLocationPicker()
                        } else {
                            onRefreshWeather()
                        }
                    },
                    enabled = !isLoadingWeather,
                    modifier = Modifier.testTag("refresh_weather_button")
                ) {
                    if (isLoadingWeather) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh weather and sky times",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Weather & Sky Overview Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Weather Tile
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenLocationPicker)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = weatherIconFor(entry.weatherCode, entry.weatherCondition),
                            contentDescription = entry.weatherCondition.ifBlank { "Weather" },
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasWeather) {
                                    "${entry.temperatureC.roundToInt()}°C"
                                } else {
                                    "Add Weather"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (hasWeather) {
                                    buildString {
                                        append(entry.weatherCondition)
                                        if (entry.humidityPercent >= 0) append(" • ${entry.humidityPercent}%")
                                    }
                                } else {
                                    "Tap to pick city"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Moon Phase Tile (Always available offline)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MoonPhaseGlyph(
                            phaseIndex = computedMoon.phaseIndex,
                            litColor = MaterialTheme.colorScheme.tertiary,
                            darkColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = moonName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$moonIllum% illuminated",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Sunrise, Sunset & Daylight Strip
            if (entry.sunriseTime.isNotBlank() || entry.sunsetTime.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WbTwilight,
                                contentDescription = "Sunrise",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Rise ${entry.sunriseTime.ifBlank { "—" }}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (entry.daylightMinutes > 0) {
                            Text(
                                text = "${entry.daylightMinutes / 60}h ${entry.daylightMinutes % 60}m light",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.NightsStay,
                                contentDescription = "Sunset",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Set ${entry.sunsetTime.ifBlank { "—" }}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Fitness Trackers 1-Tap Sync Row
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fitness Trackers",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val sourceLine = when {
                        entry.healthSyncSources.isNotEmpty() ->
                            "Synced from ${entry.healthSyncSources.joinToString(", ")}"
                        healthStatus.hasAnyPermission && healthStatus.installedTrackerApps.isNotEmpty() ->
                            "Ready (${healthStatus.grantedPermissions.size}/${healthStatus.requiredPermissionCount}): ${healthStatus.installedTrackerApps.joinToString(", ")}"
                        healthStatus.hasAnyPermission ->
                            "Health Connect allowed (${healthStatus.grantedPermissions.size}/${healthStatus.requiredPermissionCount}) • Tap to import"
                        else ->
                            "Tap Grant Access to connect via Android Health Connect"
                    }
                    Text(
                        text = sourceLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                FilledTonalButton(
                    onClick = onSyncHealthToday,
                    enabled = !healthStatus.isSyncing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("journal_sync_health_button")
                ) {
                    if (healthStatus.isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (healthStatus.hasAnyPermission) "Sync Day" else "Grant Access")
                }
            }
        }
    }
}

@Composable
fun MoonPhaseGlyph(
    phaseIndex: Int,
    litColor: Color,
    darkColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = darkColor, radius = radius, center = center)

        when (phaseIndex) {
            0 -> {
                // New moon: subtle ring
                drawCircle(
                    color = litColor.copy(alpha = 0.45f),
                    radius = radius,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )
            }
            4 -> {
                // Full moon
                drawCircle(color = litColor, radius = radius, center = center)
            }
            1, 2, 3 -> {
                // Waxing: right side illuminated
                val path = Path().apply {
                    addArc(
                        Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius),
                        -90f,
                        180f
                    )
                    close()
                }
                drawPath(path = path, color = litColor)
                if (phaseIndex == 1) {
                    drawOval(
                        color = darkColor,
                        topLeft = Offset(center.x - radius * 0.45f, center.y - radius),
                        size = androidx.compose.ui.geometry.Size(radius * 0.9f, radius * 2f)
                    )
                } else if (phaseIndex == 3) {
                    drawOval(
                        color = litColor,
                        topLeft = Offset(center.x - radius * 0.45f, center.y - radius),
                        size = androidx.compose.ui.geometry.Size(radius * 0.9f, radius * 2f)
                    )
                }
            }
            else -> {
                // Waning (5, 6, 7): left side illuminated
                val path = Path().apply {
                    addArc(
                        Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius),
                        90f,
                        180f
                    )
                    close()
                }
                drawPath(path = path, color = litColor)
                if (phaseIndex == 7) {
                    drawOval(
                        color = darkColor,
                        topLeft = Offset(center.x - radius * 0.45f, center.y - radius),
                        size = androidx.compose.ui.geometry.Size(radius * 0.9f, radius * 2f)
                    )
                } else if (phaseIndex == 5) {
                    drawOval(
                        color = litColor,
                        topLeft = Offset(center.x - radius * 0.45f, center.y - radius),
                        size = androidx.compose.ui.geometry.Size(radius * 0.9f, radius * 2f)
                    )
                }
            }
        }
    }
}

@Composable
fun weatherIconFor(code: Int, condition: String): ImageVector = when {
    code in 95..99 || condition.contains("storm", ignoreCase = true) -> Icons.Rounded.Thunderstorm
    code in 71..77 || code in 85..86 || condition.contains("snow", ignoreCase = true) -> Icons.Rounded.AcUnit
    code in 51..67 || code in 80..82 || condition.contains("rain", ignoreCase = true) ||
        condition.contains("drizzle", ignoreCase = true) -> Icons.Rounded.WaterDrop
    code == 3 || code in 45..48 || condition.contains("overcast", ignoreCase = true) ||
        condition.contains("fog", ignoreCase = true) -> Icons.Rounded.Cloud
    code == 2 || condition.contains("partly", ignoreCase = true) -> Icons.Rounded.CloudQueue
    else -> Icons.Rounded.WbSunny
}

@Composable
fun WeatherLocationDialog(
    currentLocationName: String,
    isSearching: Boolean,
    cityResults: List<CitySearchResult>,
    onSearchQuery: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onUseDeviceLocation: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf(currentLocationName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Weather & Sky Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Used to fetch local weather, sunrise, sunset, and daylight for your journal pages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        onUseDeviceLocation()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("use_device_location_button")
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Use My Approximate Location")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it.take(60)
                            if (query.trim().length >= 3) onSearchQuery(query)
                        },
                        label = { Text("Or search city") },
                        placeholder = { Text("e.g. Bengaluru, Mumbai, London") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("city_search_input")
                    )
                    IconButton(
                        onClick = { onSearchQuery(query) },
                        modifier = Modifier.testTag("city_search_submit")
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "Search city")
                        }
                    }
                }

                if (cityResults.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        cityResults.take(5).forEach { city ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        onSelectCity(city)
                                        onDismiss()
                                    }
                                    .testTag("city_result_${city.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(city.name, style = MaterialTheme.typography.titleSmall)
                                        val sub = listOf(city.adminArea, city.country).filter { it.isNotBlank() }.joinToString(", ")
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthConnectSettingsCard(
    healthStatus: HealthConnectStatus,
    lastSyncEpochMs: Long,
    onConnectOrRequestPermissions: () -> Unit,
    onSyncRecentDays: () -> Unit,
    onOpenHealthSettings: () -> Unit,
    onInstallHealthConnect: () -> Unit,
    onOpenTrackerApp: (String) -> Unit = {}
) {
    val supportedApps = listOf("Samsung Health", "Fitbit", "Strava", "Google Fit")

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("health_connect_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fitness Trackers & Health Connect",
                        style = MaterialTheme.typography.titleLarge
                    )
                    val subtitle = when {
                        healthStatus.availability == HealthConnectAvailability.UNAVAILABLE ->
                            "Not supported on this Android version"
                        healthStatus.availability == HealthConnectAvailability.UPDATE_OR_INSTALL_REQUIRED ->
                            "Health Connect app update or install required"
                        healthStatus.hasAnyPermission -> {
                            val syncLabel = formatHealthSyncTime(lastSyncEpochMs)
                            "Step 1 done (${healthStatus.grantedPermissions.size}/${healthStatus.requiredPermissionCount} permissions) • $syncLabel"
                        }
                        else -> "Permissions not granted yet • Tap below to allow"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2-step explanation so users understand Android Health Connect bridge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "How tracker sync works on Android (2 steps)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (healthStatus.hasAllPermissions) {
                            "1. Dayleaf → Health Connect: All ${healthStatus.requiredPermissionCount} permissions granted."
                        } else if (healthStatus.hasAnyPermission) {
                            "1. Dayleaf → Health Connect: ${healthStatus.grantedPermissions.size}/${healthStatus.requiredPermissionCount} permissions granted."
                        } else {
                            "1. Allow Dayleaf to read Steps, Sleep, Workouts, Heart Rate & Cycles from Android Health Connect."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (healthStatus.hasAnyPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "2. Turn on Health Connect sync inside Samsung Health, Fitbit, Strava, or Google Fit so they write data into Health Connect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Supported Tracker Badges (tap an installed app to open it directly)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                supportedApps.forEach { appName ->
                    val detected = appName in healthStatus.installedTrackerApps
                    Surface(
                        shape = CircleShape,
                        color = if (detected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (detected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = if (detected) {
                            Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onOpenTrackerApp(appName) }
                                .testTag("open_tracker_${appName.lowercase().replace(" ", "_")}")
                        } else {
                            Modifier
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (detected) 10.dp else 6.dp)
                        ) {
                            Icon(
                                imageVector = if (detected) Icons.Rounded.CheckCircle else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (detected) "Open $appName" else appName,
                                tint = if (detected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (detected) "$appName • Open" else appName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (detected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            when (healthStatus.availability) {
                HealthConnectAvailability.UNAVAILABLE -> {
                    Text(
                        text = "Android Health Connect requires Android 8.0+ with Health Connect support. You can still log steps, sleep, workouts, and cycles manually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HealthConnectAvailability.UPDATE_OR_INSTALL_REQUIRED -> {
                    Button(
                        onClick = onInstallHealthConnect,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("install_health_connect_button")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Install / Update Health Connect")
                    }
                }

                HealthConnectAvailability.AVAILABLE -> {
                    if (!healthStatus.hasAnyPermission) {
                        Button(
                            onClick = onConnectOrRequestPermissions,
                            enabled = !healthStatus.isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("connect_health_connect_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Grant Health Connect Permissions")
                        }
                        OutlinedButton(
                            onClick = onOpenHealthSettings,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_health_settings_button")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Health Connect Settings")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSyncRecentDays,
                                enabled = !healthStatus.isSyncing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sync_14d_health_button")
                            ) {
                                if (healthStatus.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sync Last 14 Days")
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenHealthSettings,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_health_settings_button")
                            ) {
                                Text("Health Connect")
                            }
                        }

                        if (!healthStatus.hasAllPermissions) {
                            FilledTonalButton(
                                onClick = onConnectOrRequestPermissions,
                                enabled = !healthStatus.isSyncing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("grant_missing_health_permissions_button")
                            ) {
                                Text("Grant Remaining Permissions (${healthStatus.grantedPermissions.size}/${healthStatus.requiredPermissionCount})")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthConnectGuideDialog(
    mode: HealthConnectGuideMode,
    healthStatus: HealthConnectStatus,
    onRequestPermissions: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onOpenTrackerApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (mode == HealthConnectGuideMode.NONE) return

    val isPermissionsNeeded = mode == HealthConnectGuideMode.PERMISSIONS_NEEDED

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isPermissionsNeeded) {
                    "Allow Health Connect Permissions"
                } else {
                    "Link Your Fitness Apps to Health Connect"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isPermissionsNeeded) {
                    Text(
                        text = "Dayleaf doesn't have permission to read Android Health Connect yet. Tap 'Allow in Health Connect' to grant access to Steps, Sleep, Workouts, Heart Rate, and Cycles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "If Android doesn't show the popup (after earlier dismissals), use 'Open Health Connect Permissions' below and switch Dayleaf ON.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            onRequestPermissions()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialog_request_health_permissions")
                    ) {
                        Text("Allow in Health Connect")
                    }
                    FilledTonalButton(
                        onClick = {
                            onDismiss()
                            onOpenAppPermissions()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialog_open_app_health_permissions")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Health Connect Permissions")
                    }
                } else {
                    Text(
                        text = "Dayleaf is allowed to read Health Connect (${healthStatus.grantedPermissions.size}/${healthStatus.requiredPermissionCount} permissions), but Health Connect currently has no records to import.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Android apps don't ask Samsung Health, Fitbit, or Strava directly. Instead, those apps sync into Android Health Connect first:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "• Samsung Health: Menu → Settings → Health Connect → Allow all",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Fitbit: Profile → Health Connect → Turn on sync",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Strava: Settings → Manage Apps → Health Connect",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Google Fit: Profile → Settings → Sync Fit with Health Connect",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (healthStatus.installedTrackerApps.isNotEmpty()) {
                        Text(
                            text = "Installed on this device (tap to open):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            healthStatus.installedTrackerApps.forEach { appName ->
                                FilledTonalButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenTrackerApp(appName)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Open $appName")
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onOpenHealthConnectSettings()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialog_open_health_connect_settings")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Health Connect App")
                    }

                    if (!healthStatus.hasAllPermissions) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onRequestPermissions()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Grant Remaining Permissions (${healthStatus.grantedPermissions.size}/${healthStatus.requiredPermissionCount})")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun formatHealthSyncTime(epochMs: Long): String {
    if (epochMs <= 0L) return "Not synced yet"
    val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    return "Synced ${fmt.format(Date(epochMs))}"
}
