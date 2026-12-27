package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.PeriodFlow
import com.example.data.TrackerCatalog
import com.example.data.environment.AstronomyCalculator
import com.example.data.environment.CycleCalendarDayType
import com.example.data.environment.CycleStatusInfo
import com.example.ui.theme.JetBrainsMonoFontFamily

private val CycleLoggedRose = Color(0xFFD81B60)
private val CyclePredictedRose = Color(0xFFE91E63)
private val CycleOvulationViolet = Color(0xFF7B1FA2)
private val CycleFertileTeal = Color(0xFF00897B)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CycleTrackingSection(
    entry: DailyEntry,
    cycleStatus: CycleStatusInfo?,
    allEntries: List<DailyEntry> = emptyList(),
    onSetPeriodFlow: (PeriodFlow) -> Unit,
    onToggleSymptom: (String) -> Unit,
    onJumpToDate: (String) -> Unit = {}
) {
    val selectedFlow = PeriodFlow.fromRaw(entry.periodFlow)
    val cyclePalette = activityPaletteFor("cycle")
    val mergedEntries = remember(allEntries, entry) {
        allEntries.filterNot { it.dateKey == entry.dateKey } + entry
    }
    val todayKey = remember { DateUtils.todayKey() }
    val (initialYear, initialMonth) = remember(entry.dateKey) { DateUtils.yearMonthOf(entry.dateKey) }
    var displayYear by remember(entry.dateKey) { mutableIntStateOf(initialYear) }
    var displayMonth by remember(entry.dateKey) { mutableIntStateOf(initialMonth) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cycle_tracking_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Cycle Phase & Key Predictions Summary Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cyclePalette.container,
            border = BorderStroke(1.dp, cyclePalette.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cycle_predictions_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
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
                        CyclePhaseRingIcon(
                            phase = cycleStatus?.phase ?: "Cycle",
                            modifier = Modifier.size(36.dp)
                        )
                        Column {
                            Text(
                                text = if (cycleStatus != null) {
                                    "Cycle Day ${cycleStatus.cycleDay} • ${cycleStatus.phase}"
                                } else {
                                    "Cycle & Ovulation Tracker"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (cycleStatus != null) {
                                    "${cycleStatus.effectiveCycleLength}-day cycle • ${cycleStatus.periodLengthDays}-day period"
                                } else {
                                    "Log your period flow to predict next cycle & ovulation"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (cycleStatus?.isInFertileWindow == true) {
                        Surface(
                            shape = CircleShape,
                            color = CycleFertileTeal.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Fertile",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CycleFertileTeal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (cycleStatus != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CycleForecastMiniCard(
                            label = "Next Period",
                            dateText = DateUtils.formatDayMonth(cycleStatus.nextPeriodStartKey),
                            subText = when {
                                cycleStatus.daysUntilNextPeriod > 0 -> "In ${cycleStatus.daysUntilNextPeriod}d"
                                cycleStatus.daysUntilNextPeriod == 0 -> "Expected today"
                                else -> "${-cycleStatus.daysUntilNextPeriod}d late"
                            },
                            accent = CycleLoggedRose,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cycle_next_period_card")
                        )
                        CycleForecastMiniCard(
                            label = "Ovulation",
                            dateText = DateUtils.formatDayMonth(cycleStatus.ovulationDateKey),
                            subText = when {
                                cycleStatus.daysUntilOvulation > 0 -> "In ${cycleStatus.daysUntilOvulation}d"
                                cycleStatus.daysUntilOvulation == 0 -> "Estimated today"
                                else -> "${-cycleStatus.daysUntilOvulation}d ago"
                            },
                            accent = CycleOvulationViolet,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cycle_ovulation_card")
                        )
                        CycleForecastMiniCard(
                            label = "Fertile",
                            dateText = DateUtils.formatDayMonth(cycleStatus.fertileWindowStartKey),
                            subText = "to ${DateUtils.formatDayMonth(cycleStatus.fertileWindowEndKey)}",
                            accent = CycleFertileTeal,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cycle_fertile_window_card")
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tap any flow level below for ${DateUtils.formatShortDate(entry.dateKey)} — or tap a past date on the calendar — to automatically calculate your next period, ovulation date, and fertile window.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // 2. Log Flow & Symptoms for Selected Date
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = CycleLoggedRose,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Flow on ${DateUtils.formatShortDate(entry.dateKey)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = selectedFlow.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedFlow == PeriodFlow.NONE) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            CycleLoggedRose
                        }
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PeriodFlow.entries.forEach { flow ->
                        FilterChip(
                            selected = selectedFlow == flow,
                            onClick = { onSetPeriodFlow(flow) },
                            label = { Text(flow.shortLabel) },
                            modifier = Modifier.testTag("period_flow_${flow.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = "Symptoms & body cues",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TrackerCatalog.cycleSymptoms.forEach { symptom ->
                        val active = symptom in entry.cycleSymptoms
                        FilterChip(
                            selected = active,
                            onClick = { onToggleSymptom(symptom) },
                            label = { Text(symptom, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("cycle_symptom_${symptom.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }
        }

        // 3. Interactive Monthly Cycle Calendar
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cycle_monthly_calendar")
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = CycleLoggedRose,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = DateUtils.formatMonthYear(displayYear, displayMonth),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (displayMonth == 0) {
                                    displayMonth = 11
                                    displayYear -= 1
                                } else {
                                    displayMonth -= 1
                                }
                            },
                            modifier = Modifier.testTag("cycle_calendar_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous month"
                            )
                        }
                        IconButton(
                            onClick = {
                                if (displayMonth == 11) {
                                    displayMonth = 0
                                    displayYear += 1
                                } else {
                                    displayMonth += 1
                                }
                            },
                            modifier = Modifier.testTag("cycle_calendar_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next month"
                            )
                        }
                    }
                }

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { dow ->
                        Text(
                            text = dow,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val cells = remember(displayYear, displayMonth) {
                    DateUtils.buildMonthCells(displayYear, displayMonth)
                }
                val weeks = remember(cells) { cells.chunked(7) }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    weeks.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEach { cellDate ->
                                if (cellDate == null) {
                                    Spacer(modifier = Modifier.weight(1f))
                                } else {
                                    val dayType = AstronomyCalculator.classifyDateForCycleCalendar(
                                        dateKey = cellDate,
                                        allEntries = mergedEntries,
                                        status = cycleStatus
                                    )
                                    val isSelected = cellDate == entry.dateKey
                                    val isToday = cellDate == todayKey
                                    val canTap = cellDate <= todayKey

                                    val bgColor = when (dayType) {
                                        CycleCalendarDayType.LOGGED_PERIOD -> CycleLoggedRose
                                        CycleCalendarDayType.PREDICTED_PERIOD -> CyclePredictedRose.copy(alpha = 0.16f)
                                        CycleCalendarDayType.OVULATION -> CycleOvulationViolet.copy(alpha = 0.22f)
                                        CycleCalendarDayType.FERTILE_WINDOW -> CycleFertileTeal.copy(alpha = 0.16f)
                                        CycleCalendarDayType.NONE -> Color.Transparent
                                    }
                                    val textColor = when (dayType) {
                                        CycleCalendarDayType.LOGGED_PERIOD -> Color.White
                                        CycleCalendarDayType.PREDICTED_PERIOD -> CycleLoggedRose
                                        CycleCalendarDayType.OVULATION -> CycleOvulationViolet
                                        CycleCalendarDayType.FERTILE_WINDOW -> CycleFertileTeal
                                        CycleCalendarDayType.NONE -> if (canTap) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                        }
                                    }
                                    val borderColor = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        dayType == CycleCalendarDayType.OVULATION -> CycleOvulationViolet
                                        dayType == CycleCalendarDayType.PREDICTED_PERIOD -> CyclePredictedRose.copy(alpha = 0.55f)
                                        isToday -> MaterialTheme.colorScheme.outline
                                        else -> Color.Transparent
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(bgColor)
                                            .then(
                                                if (borderColor != Color.Transparent) {
                                                    Modifier.border(
                                                        width = if (isSelected) 2.dp else 1.2.dp,
                                                        color = borderColor,
                                                        shape = CircleShape
                                                    )
                                                } else Modifier
                                            )
                                            .then(
                                                if (canTap) {
                                                    Modifier.clickable { onJumpToDate(cellDate) }
                                                } else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = DateUtils.dayNumberOf(cellDate),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = if (isSelected || dayType != CycleCalendarDayType.NONE) {
                                                        FontWeight.Bold
                                                    } else FontWeight.Medium
                                                ),
                                                color = textColor
                                            )
                                            if (dayType == CycleCalendarDayType.OVULATION) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(CycleOvulationViolet)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Legend Row
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CycleLegendDot(color = CycleLoggedRose, label = "Logged")
                    CycleLegendDot(color = CyclePredictedRose.copy(alpha = 0.35f), borderColor = CyclePredictedRose, label = "Predicted")
                    CycleLegendDot(color = CycleOvulationViolet, label = "Ovulation")
                    CycleLegendDot(color = CycleFertileTeal, label = "Fertile")
                }

                Text(
                    text = "Tap any past or present day on the calendar to log period flow for that date.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 4. Upcoming Predicted Cycles & Past History Dates
        if (cycleStatus != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cycle_dates_schedule")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventRepeat,
                            contentDescription = null,
                            tint = CyclePredictedRose,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Upcoming Predicted Cycles",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    val ovulationOffset = (cycleStatus.effectiveCycleLength - 14)
                        .coerceIn(10, (cycleStatus.effectiveCycleLength - 8).coerceAtLeast(10))

                    cycleStatus.upcomingPredictedCycles.forEachIndexed { idx, (startKey, endKey) ->
                        val estOvulation = DateUtils.shiftDateKey(startKey, ovulationOffset)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${DateUtils.formatDayMonth(startKey)} – ${DateUtils.formatDayMonth(endKey)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Ovulation est. ${DateUtils.formatDayMonth(estOvulation)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CycleOvulationViolet
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (idx == 0) CyclePredictedRose.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = if (idx == 0) "Next" else "Cycle +${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (idx == 0) CycleLoggedRose else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (cycleStatus.pastCycles.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = CycleLoggedRose,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Recent Logged Period Dates",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        cycleStatus.pastCycles.take(4).forEach { ep ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (ep.startDateKey == ep.endDateKey) {
                                        DateUtils.formatDayMonthYear(ep.startDateKey)
                                    } else {
                                        "${DateUtils.formatDayMonth(ep.startDateKey)} – ${DateUtils.formatDayMonth(ep.endDateKey)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = buildString {
                                        append("${ep.periodDays}d flow")
                                        if (ep.cycleLengthDays != null) {
                                            append(" • ${ep.cycleLengthDays}d cycle")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Predictions are estimates based on your logged history and cycle settings.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleForecastMiniCard(
    label: String,
    dateText: String,
    subText: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CycleLegendDot(
    color: Color,
    label: String,
    borderColor: Color = Color.Transparent
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
                .then(
                    if (borderColor != Color.Transparent) {
                        Modifier.border(1.dp, borderColor, CircleShape)
                    } else Modifier
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
