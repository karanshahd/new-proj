package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AutoVisitStatus
import com.example.data.BankAlertParser
import com.example.data.ComputerScreenCategory
import com.example.data.DailyEntry
import com.example.data.FinanceAccount
import com.example.data.FinanceAccountType
import com.example.data.FinanceOverviewSummary
import com.example.data.ParsedBankAlert
import com.example.data.PlaceCategory
import com.example.data.PlacesAnalyticsSummary
import com.example.data.VisitedPlaceItem
import com.example.ui.theme.JetBrainsMonoFontFamily

// =========================================================================
// 1. PLACES VISITED SHEET & DASHBOARD PLACES ANALYTICS
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlacesVisitedSheetContent(
    places: List<VisitedPlaceItem>,
    isDetectingLocation: Boolean,
    autoDetectEnabled: Boolean = false,
    autoDetectMinDwellMinutes: Int = 15,
    autoVisitStatus: AutoVisitStatus = AutoVisitStatus(),
    onToggleAutoDetectPlaces: (Boolean) -> Unit = {},
    onSetAutoDetectMinDwell: (Int) -> Unit = {},
    onScanAutoVisitNow: () -> Unit = {},
    onCheckInCurrentLocation: (PlaceCategory, String, Int) -> Unit,
    onAddManualPlace: (name: String, category: PlaceCategory, area: String, durationMinutes: Int, note: String) -> Unit,
    onRemovePlace: (String) -> Unit
) {
    var placeName by remember { mutableStateOf("") }
    var areaInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(PlaceCategory.CAFE) }
    var durationMinutes by remember { mutableIntStateOf(45) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Smart Auto-Detect Visits Card (Filters out transit / driving)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (autoDetectEnabled) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.50f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (autoDetectEnabled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auto_detect_places_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Add Real Visits",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Only logs places where you stay put for $autoDetectMinDwellMinutes+ min — ignores driving & transit.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoDetectEnabled,
                        onCheckedChange = onToggleAutoDetectPlaces,
                        modifier = Modifier.testTag("toggle_auto_detect_places")
                    )
                }

                if (autoDetectEnabled) {
                    Text(
                        text = "Minimum stay before auto-adding",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(10, 15, 20, 30).forEach { mins ->
                            FilterChip(
                                selected = autoDetectMinDwellMinutes == mins,
                                onClick = { onSetAutoDetectMinDwell(mins) },
                                label = { Text("${mins}m stay") },
                                modifier = Modifier.testTag("dwell_chip_${mins}m")
                            )
                        }
                    }

                    if (autoVisitStatus.statusHeadline.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (autoVisitStatus.isInTransit) Icons.Rounded.DirectionsCar else Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = if (autoVisitStatus.isInTransit) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = autoVisitStatus.statusHeadline,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (autoVisitStatus.statusDetail.isNotBlank()) {
                                        Text(
                                            text = autoVisitStatus.statusDetail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onScanAutoVisitNow,
                        enabled = !autoVisitStatus.isScanning,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("scan_auto_visit_now_button")
                    ) {
                        if (autoVisitStatus.isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking current stay…")
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check Stay Status Now")
                        }
                    }
                }
            }
        }

        // 1-Tap Foreground GPS Check-In Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quick Location Check-In",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Uses device location only when you tap — never tracked in the background.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = {
                        onCheckInCurrentLocation(selectedCategory, placeName.trim(), durationMinutes)
                        placeName = ""
                    },
                    enabled = !isDetectingLocation,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("places_gps_checkin_button")
                ) {
                    if (isDetectingLocation) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Detecting current area…")
                    } else {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check In Here (${selectedCategory.emoji} ${selectedCategory.label})")
                    }
                }
            }
        }

        // Category selector
        Text(
            text = "Place Type",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PlaceCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text("${cat.emoji} ${cat.label}", style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("place_cat_${cat.name.lowercase()}")
                )
            }
        }

        // Manual entry fields
        OutlinedTextField(
            value = placeName,
            onValueChange = { placeName = it.take(80) },
            label = { Text("Place name") },
            placeholder = { Text("e.g., Third Wave Coffee, Office, Cubbon Park") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("place_name_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = areaInput,
                onValueChange = { areaInput = it.take(60) },
                label = { Text("Area / City (optional)") },
                placeholder = { Text("Indiranagar") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it.take(100) },
                label = { Text("Note (optional)") },
                placeholder = { Text("Met Sarah") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        // Time spent chips
        Text(
            text = "Time spent: ${formatDurationMinutes(durationMinutes.toLong())}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(15 to "15m", 30 to "30m", 45 to "45m", 60 to "1h", 120 to "2h", 240 to "4h", 480 to "8h").forEach { (mins, label) ->
                FilterChip(
                    selected = durationMinutes == mins,
                    onClick = { durationMinutes = mins },
                    label = { Text(label) }
                )
            }
        }

        FilledTonalButton(
            onClick = {
                val clean = placeName.trim()
                if (clean.isNotEmpty()) {
                    onAddManualPlace(clean, selectedCategory, areaInput.trim(), durationMinutes, noteInput.trim())
                    placeName = ""
                    areaInput = ""
                    noteInput = ""
                }
            },
            enabled = placeName.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_manual_place_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Log Visited Place")
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Logged places timeline for today
        Text(
            text = "Places visited today (${places.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        if (places.isEmpty()) {
            Text(
                text = "No places logged yet for this day. Check in with GPS or type a spot above to unlock Places Analytics on your Dashboard.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                places.forEach { place ->
                    val cat = place.resolvedCategory
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = cat.emoji, fontSize = 18.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = place.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (place.note.contains("Auto-detected", ignoreCase = true)) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "AUTO",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                val meta = buildString {
                                    append(cat.label)
                                    if (place.areaLabel.isNotBlank()) append(" • ${place.areaLabel}")
                                    if (place.arrivedTimeText.isNotBlank()) append(" • ${place.arrivedTimeText}")
                                    if (place.durationMinutes > 0) append(" • ${formatDurationMinutes(place.durationMinutes.toLong())}")
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (place.note.isNotBlank()) {
                                    Text(
                                        text = place.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onRemovePlace(place.id) },
                                modifier = Modifier.testTag("remove_place_${place.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove ${place.name}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardPlacesAnalyticsCard(
    summary: PlacesAnalyticsSummary,
    periodLabel: String,
    onLogPlaceToday: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_places_analytics_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Places & Movement Analytics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (summary.hasData) {
                                "$periodLabel • ${summary.totalVisits} check-in${if (summary.totalVisits == 1) "" else "s"} across ${summary.daysWithPlaces}d"
                            } else {
                                "Track where you spend your time each day"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = onLogPlaceToday) {
                    Text("Check In")
                }
            }

            if (!summary.hasData) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No places logged in this timeframe yet. Open the Places Visited tile in Journal to check in via GPS or log favorite cafes, offices, gyms, and parks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                // 3 stat pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlaceStatPill(
                        label = "UNIQUE SPOTS",
                        value = "${summary.uniquePlacesCount}",
                        modifier = Modifier.weight(1f)
                    )
                    PlaceStatPill(
                        label = "TOTAL VISITS",
                        value = "${summary.totalVisits}",
                        modifier = Modifier.weight(1f)
                    )
                    PlaceStatPill(
                        label = "TIME TRACKED",
                        value = formatDurationMinutes(summary.totalMinutesTracked.toLong()),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Top visited spots
                if (summary.topPlaces.isNotEmpty()) {
                    Text(
                        text = "MOST VISITED SPOTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        summary.topPlaces.take(4).forEach { spot ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(text = spot.category.emoji, fontSize = 16.sp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = spot.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(spot.category.label)
                                                    if (spot.areaLabel.isNotBlank()) append(" • ${spot.areaLabel}")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${spot.visitCount}×",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (spot.totalMinutes > 0) {
                                            Text(
                                                text = formatDurationMinutes(spot.totalMinutes.toLong()),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Category breakdown bars
                if (summary.categoryBreakdown.isNotEmpty()) {
                    Text(
                        text = "WHERE YOUR TIME GOES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        summary.categoryBreakdown.take(4).forEach { catStat ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${catStat.category.emoji} ${catStat.category.label}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = "${catStat.visitCount} visit${if (catStat.visitCount == 1) "" else "s"} • ${formatDurationMinutes(catStat.totalMinutes.toLong())}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { catStat.shareFraction.coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

// =========================================================================
// 2. BANK ACCOUNTS, CREDIT CARDS & SMART BANK ALERT PASTE PARSER
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceAccountsSection(
    accounts: List<FinanceAccount>,
    overview: FinanceOverviewSummary,
    currencySymbol: String,
    onSaveAccount: (FinanceAccount) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onApplyParsedAlert: (ParsedBankAlert, String?) -> Unit
) {
    var editingAccount by remember { mutableStateOf<FinanceAccount?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showPasteAlertDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("finance_accounts_section")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Banks, Credit Cards & Wallets",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (overview.hasAccounts) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "BANK & CASH",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = formatCurrency(overview.totalBankAndCash, currencySymbol),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (overview.totalCreditLimit > 0.0) {
                                    "CARD DUE (${overview.creditUtilizationPercent}%)"
                                } else {
                                    "CREDIT CARD DUE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = formatCurrency(overview.totalCreditCardDue, currencySymbol),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Individual accounts list
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        val type = acc.resolvedType
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = type.emoji, fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(acc.name)
                                            if (acc.lastFourDigits.isNotBlank()) append(" ••${acc.lastFourDigits}")
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = buildString {
                                        append(acc.institution.ifBlank { type.label })
                                        if (acc.isLiability && acc.creditLimit > 0.0) {
                                            append(" • Limit ${formatCurrency(acc.creditLimit, currencySymbol)} (${acc.creditUtilizationPercent}%)")
                                        }
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = formatCurrency(acc.balance, currencySymbol),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (acc.isLiability && acc.balance > 0.0) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                IconButton(
                                    onClick = { editingAccount = acc },
                                    modifier = Modifier.testTag("edit_account_${acc.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit ${acc.name}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteAccount(acc.id) },
                                    modifier = Modifier.testTag("delete_account_${acc.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete ${acc.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Track your bank balances, credit card dues & limits, and net worth privately on-device — or paste any bank/card alert to log spending and update balances in 1 tap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_finance_account_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Bank / Card", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showPasteAlertDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("paste_bank_alert_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Paste Alert", maxLines = 1)
                }
            }
        }
    }

    if (showAddDialog || editingAccount != null) {
        FinanceAccountEditorDialog(
            initial = editingAccount,
            currencySymbol = currencySymbol,
            onDismiss = {
                showAddDialog = false
                editingAccount = null
            },
            onSave = { account ->
                onSaveAccount(account)
                showAddDialog = false
                editingAccount = null
            }
        )
    }

    if (showPasteAlertDialog) {
        BankAlertPasteDialog(
            accounts = accounts,
            currencySymbol = currencySymbol,
            onDismiss = { showPasteAlertDialog = false },
            onApply = { parsed, accountId ->
                onApplyParsedAlert(parsed, accountId)
                showPasteAlertDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceAccountEditorDialog(
    initial: FinanceAccount?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (FinanceAccount) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var institution by remember { mutableStateOf(initial?.institution.orEmpty()) }
    var selectedType by remember { mutableStateOf(initial?.resolvedType ?: FinanceAccountType.BANK) }
    var balanceText by remember {
        mutableStateOf(
            if (initial != null && initial.balance != 0.0) initial.balance.toBigDecimal().stripTrailingZeros().toPlainString() else ""
        )
    }
    var creditLimitText by remember {
        mutableStateOf(
            if (initial != null && initial.creditLimit > 0.0) initial.creditLimit.toBigDecimal().stripTrailingZeros().toPlainString() else ""
        )
    }
    var lastFour by remember { mutableStateOf(initial?.lastFourDigits.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Bank / Card Account" else "Edit Account") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FinanceAccountType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text("${t.emoji} ${t.shortLabel}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Account / Card name") },
                    placeholder = { Text(if (selectedType == FinanceAccountType.CREDIT_CARD) "HDFC Millennia Card" else "HDFC Savings") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = institution,
                    onValueChange = { institution = it.take(60) },
                    label = { Text("Bank / Issuer (optional)") },
                    placeholder = { Text("HDFC, ICICI, Chase, Amex…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { raw -> balanceText = raw.filter { it.isDigit() || it == '.' || it == '-' }.take(12) },
                    label = {
                        Text(
                            if (selectedType == FinanceAccountType.CREDIT_CARD) {
                                "Current card balance due ($currencySymbol)"
                            } else {
                                "Current balance ($currencySymbol)"
                            }
                        )
                    },
                    placeholder = { Text("25000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (selectedType == FinanceAccountType.CREDIT_CARD) {
                    OutlinedTextField(
                        value = creditLimitText,
                        onValueChange = { raw -> creditLimitText = raw.filter { it.isDigit() || it == '.' }.take(12) },
                        label = { Text("Credit limit ($currencySymbol, optional)") },
                        placeholder = { Text("150000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = lastFour,
                    onValueChange = { raw -> lastFour = raw.filter { it.isDigit() }.take(4) },
                    label = { Text("Last 4 digits (optional, for alert matching)") },
                    placeholder = { Text("4821") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isNotEmpty()) {
                        onSave(
                            (initial ?: FinanceAccount()).copy(
                                name = cleanName,
                                institution = institution.trim(),
                                type = selectedType.name,
                                balance = balanceText.toDoubleOrNull() ?: 0.0,
                                creditLimit = if (selectedType == FinanceAccountType.CREDIT_CARD) {
                                    creditLimitText.toDoubleOrNull() ?: 0.0
                                } else 0.0,
                                lastFourDigits = lastFour
                            )
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BankAlertPasteDialog(
    accounts: List<FinanceAccount>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onApply: (ParsedBankAlert, String?) -> Unit
) {
    var rawAlertText by remember { mutableStateOf("") }
    val parsed = remember(rawAlertText) { BankAlertParser.parse(rawAlertText) }

    val autoMatchedAccountId = remember(parsed?.lastFourDigits, accounts) {
        val last4 = parsed?.lastFourDigits
        if (!last4.isNullOrBlank()) {
            accounts.firstOrNull { it.lastFourDigits == last4 }?.id
        } else null
    }
    var selectedAccountId by remember(autoMatchedAccountId) { mutableStateOf(autoMatchedAccountId ?: accounts.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Smart Bank / Card Alert Parser") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Paste any bank, credit card, or UPI transaction alert below. Dayleaf extracts the spend, merchant, and updated balance locally with zero SMS permissions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawAlertText,
                    onValueChange = { rawAlertText = it.take(600) },
                    label = { Text("Paste alert text") },
                    placeholder = { Text("e.g., INR 450.00 spent on Card XX4821 at SWIGGY. Avl Bal: INR 32,450.00") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_alert_paste_input")
                )

                if (parsed != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (parsed.isCredit) "DETECTED CREDIT" else "DETECTED EXPENSE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${formatCurrency(parsed.amount, currencySymbol)} • ${parsed.merchant}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    append("Category: ${parsed.guessedCategory.label}")
                                    if (parsed.lastFourDigits != null) append(" • Card/A/c ••${parsed.lastFourDigits}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (parsed.availableBalance != null) {
                                Text(
                                    text = "Updated balance detected: ${formatCurrency(parsed.availableBalance, currencySymbol)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (accounts.isNotEmpty()) {
                        Text(
                            text = "Link to account / card:",
                            style = MaterialTheme.typography.labelMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            accounts.forEach { acc ->
                                FilterChip(
                                    selected = selectedAccountId == acc.id,
                                    onClick = { selectedAccountId = if (selectedAccountId == acc.id) null else acc.id },
                                    label = { Text("${acc.resolvedType.emoji} ${acc.name}") }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsed != null) onApply(parsed, selectedAccountId)
                },
                enabled = parsed != null,
                modifier = Modifier.testTag("apply_parsed_bank_alert_button")
            ) {
                Text(if (parsed?.isCredit == true) "Update Balance" else "Log & Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun DashboardFinanceOverviewCard(
    overview: FinanceOverviewSummary,
    accounts: List<FinanceAccount>,
    currencySymbol: String,
    onManageAccounts: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_finance_overview_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Bank & Credit Card Balances",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (overview.hasAccounts) {
                                "${overview.accountCount} account${if (overview.accountCount == 1) "" else "s"} tracked privately"
                            } else {
                                "Track banks, credit cards & net worth"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = onManageAccounts) {
                    Text(if (overview.hasAccounts) "Manage" else "Add")
                }
            }

            if (!overview.hasAccounts) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Add your bank accounts, credit cards, or UPI wallets in Spending & Banks to see live balances, card utilization, and net worth right here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                // Net Worth banner
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "NET LIQUID & SAVINGS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = formatCurrency(overview.netWorth, currencySymbol),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (overview.totalInvestments > 0.0) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "INVESTMENTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatCurrency(overview.totalInvestments, currencySymbol),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }

                // Bank vs Credit Card Due row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "🏦 Bank & Cash",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatCurrency(overview.totalBankAndCash, currencySymbol),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "💳 Credit Due",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatCurrency(overview.totalCreditCardDue, currencySymbol),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (overview.totalCreditCardDue > 0.0) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Credit utilization bar when credit limit exists
                if (overview.totalCreditLimit > 0.0) {
                    val utilFrac = (overview.creditUtilizationPercent / 100f).coerceIn(0f, 1f)
                    val highUtil = overview.creditUtilizationPercent > 30
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Credit Card Utilization",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${overview.creditUtilizationPercent}% of ${formatCurrency(overview.totalCreditLimit, currencySymbol)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (highUtil) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { utilFrac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (highUtil) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    }
                }

                // Top 3 accounts preview
                accounts.take(3).forEach { acc ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${acc.resolvedType.emoji} ${acc.name}${if (acc.lastFourDigits.isNotBlank()) " ••${acc.lastFourDigits}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatCurrency(acc.balance, currencySymbol),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (acc.isLiability && acc.balance > 0.0) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. COMPUTER / LAPTOP SCREEN TIME SECTION (ALONGSIDE PHONE STATS)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComputerScreenTimeSection(
    draft: DailyEntry,
    onUpdateComputerMinutes: (Long) -> Unit,
    onSelectComputerCategory: (String) -> Unit
) {
    val totalMins = draft.totalScreenTimeMinutes
    val phoneShare = if (totalMins > 0L) draft.screenTimeMinutes.toFloat() / totalMins.toFloat() else 0f

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Combined Phone + PC Summary Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("combined_screen_time_summary")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TOTAL DIGITAL SCREEN TIME",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatDurationMinutes(totalMins),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Phone: ${formatDurationMinutes(draft.screenTimeMinutes)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LaptopMac,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "PC/Laptop: ${formatDurationMinutes(draft.computerScreenTimeMinutes)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (totalMins > 0L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    ) {
                        if (phoneShare > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(phoneShare.coerceIn(0f, 1f))
                                    .height(7.dp)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
        }

        // Computer / Laptop Stepper
        MetricStepperRow(
            label = "Computer / Laptop screen time",
            valueText = formatDurationMinutes(draft.computerScreenTimeMinutes),
            supportingText = draft.computerScreenCategory.ifBlank { "Log work, coding, study, or leisure PC time" },
            onDecrement = { onUpdateComputerMinutes((draft.computerScreenTimeMinutes - 15L).coerceAtLeast(0L)) },
            onIncrement = { onUpdateComputerMinutes((draft.computerScreenTimeMinutes + 15L).coerceAtMost(1440L)) },
            canDecrement = draft.computerScreenTimeMinutes > 0L,
            testTagPrefix = "sheet_pc_screen"
        )

        // Quick PC duration chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(60L to "1h", 120L to "2h", 180L to "3h", 240L to "4h", 360L to "6h", 480L to "8h").forEach { (mins, label) ->
                AssistChip(
                    onClick = { onUpdateComputerMinutes(mins) },
                    label = { Text("PC $label") },
                    modifier = Modifier.testTag("pc_screen_preset_${mins}")
                )
            }
        }

        // Primary Computer Activity chips
        Text(
            text = "Primary PC / Laptop Activity",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ComputerScreenCategory.entries.forEach { cat ->
                val selected = draft.computerScreenCategory.equals(cat.label, ignoreCase = true) ||
                    draft.computerScreenCategory.equals(cat.name, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = {
                        onSelectComputerCategory(if (selected) "" else cat.label)
                    },
                    label = { Text("${cat.emoji} ${cat.label}") },
                    modifier = Modifier.testTag("pc_cat_${cat.name.lowercase()}")
                )
            }
        }
    }
}
