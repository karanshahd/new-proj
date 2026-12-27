package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.MedicineFrequency
import com.example.data.MedicineItem
import com.example.data.MedicineScheduleHelper
import com.example.data.MedicineTimeOfDay
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.UUID

private val weekdayItems = listOf(
    1 to "Mon",
    2 to "Tue",
    3 to "Wed",
    4 to "Thu",
    5 to "Fri",
    6 to "Sat",
    7 to "Sun"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicineEditorDialog(
    initialMedicine: MedicineItem? = null,
    onDismiss: () -> Unit,
    onSave: (MedicineItem) -> Unit
) {
    val isEditing = initialMedicine != null
    var name by remember { mutableStateOf(initialMedicine?.name.orEmpty()) }
    var dosage by remember { mutableStateOf(initialMedicine?.dosage.orEmpty()) }
    var timeOfDay by remember {
        mutableStateOf(
            initialMedicine?.let { MedicineTimeOfDay.fromRaw(it.timeOfDay) } ?: MedicineTimeOfDay.MORNING
        )
    }
    var frequency by remember {
        mutableStateOf(
            initialMedicine?.let { MedicineFrequency.fromRaw(it.frequency) } ?: MedicineFrequency.DAILY
        )
    }
    var intervalDays by remember {
        mutableIntStateOf((initialMedicine?.intervalDays ?: 3).coerceIn(2, 90))
    }
    var selectedWeekdays by remember {
        mutableStateOf(
            initialMedicine?.daysOfWeek?.takeIf { it.isNotEmpty() }
                ?: listOf(DateUtils.dayOfWeekMon1Sun7(DateUtils.todayKey()))
        )
    }
    var dayOfMonthText by remember {
        mutableStateOf(
            (initialMedicine?.dayOfMonth ?: DateUtils.dayOfMonthNumber(DateUtils.todayKey()))
                .coerceIn(1, 31)
                .toString()
        )
    }

    val previewItem = MedicineItem(
        id = initialMedicine?.id ?: "",
        name = name,
        dosage = dosage,
        timeOfDay = timeOfDay.name,
        frequency = frequency.name,
        intervalDays = if (frequency == MedicineFrequency.ALTERNATE_DAYS) 2 else intervalDays,
        daysOfWeek = when (frequency) {
            MedicineFrequency.SPECIFIC_DAYS -> selectedWeekdays.sorted()
            MedicineFrequency.WEEKLY -> listOf(selectedWeekdays.firstOrNull() ?: 1)
            else -> emptyList()
        },
        dayOfMonth = dayOfMonthText.toIntOrNull()?.coerceIn(1, 31) ?: 1,
        startDateKey = initialMedicine?.startDateKey?.ifBlank { DateUtils.todayKey() } ?: DateUtils.todayKey(),
        active = initialMedicine?.active ?: true,
        createdAtMillis = initialMedicine?.createdAtMillis ?: System.currentTimeMillis()
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEditing) "Edit Medicine Schedule" else "Add Medicine or Supplement")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Medicine or supplement name") },
                    placeholder = { Text("e.g. Vitamin D3, Omega-3, Iron") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("medicine_name_input")
                )

                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it.take(60) },
                    label = { Text("Dosage / note (optional)") },
                    placeholder = { Text("e.g. 500mg after breakfast") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("medicine_dosage_input")
                )

                Text("Time of day", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MedicineTimeOfDay.entries.forEach { slot ->
                        FilterChip(
                            selected = timeOfDay == slot,
                            onClick = { timeOfDay = slot },
                            label = { Text(slot.label) },
                            modifier = Modifier.testTag("med_time_${slot.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventRepeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Recurring frequency", style = MaterialTheme.typography.labelLarge)
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MedicineFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("med_freq_${freq.name.lowercase()}")
                        )
                    }
                }

                when (frequency) {
                    MedicineFrequency.EVERY_N_DAYS -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                                Text("Repeat every", style = MaterialTheme.typography.bodyMedium)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { intervalDays = (intervalDays - 1).coerceAtLeast(2) },
                                        modifier = Modifier.testTag("med_interval_minus")
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease interval")
                                    }
                                    Text(
                                        text = "$intervalDays days",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    FilledTonalIconButton(
                                        onClick = { intervalDays = (intervalDays + 1).coerceAtMost(90) },
                                        modifier = Modifier.testTag("med_interval_plus")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Increase interval")
                                    }
                                }
                            }
                        }
                    }

                    MedicineFrequency.SPECIFIC_DAYS -> {
                        Text(
                            text = "Select weekdays",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekdayItems.forEach { (num, label) ->
                                val selected = num in selectedWeekdays
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedWeekdays = if (selected) {
                                            if (selectedWeekdays.size > 1) selectedWeekdays - num else selectedWeekdays
                                        } else {
                                            (selectedWeekdays + num).sorted()
                                        }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("med_weekday_$num")
                                )
                            }
                        }
                    }

                    MedicineFrequency.WEEKLY -> {
                        Text(
                            text = "Pick day of week",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val activeDay = selectedWeekdays.firstOrNull() ?: 1
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekdayItems.forEach { (num, label) ->
                                FilterChip(
                                    selected = activeDay == num,
                                    onClick = { selectedWeekdays = listOf(num) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("med_weekly_day_$num")
                                )
                            }
                        }
                    }

                    MedicineFrequency.MONTHLY -> {
                        OutlinedTextField(
                            value = dayOfMonthText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(2)
                                dayOfMonthText = digits
                            },
                            label = { Text("Day of month (1–31)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("med_month_day_input")
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1 to "1st", 10 to "10th", 15 to "15th", 28 to "28th").forEach { (dayNum, label) ->
                                FilterChip(
                                    selected = dayOfMonthText.toIntOrNull() == dayNum,
                                    onClick = { dayOfMonthText = dayNum.toString() },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    else -> Unit
                }

                // Live summary pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Schedule: ${timeOfDay.label} • ${MedicineScheduleHelper.formatFrequencySummary(previewItem)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalMed = previewItem.copy(
                        id = initialMedicine?.id?.ifBlank { UUID.randomUUID().toString() }
                            ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        dosage = dosage.trim()
                    )
                    onSave(finalMed)
                },
                enabled = name.isNotBlank(),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_medicine_button")
            ) {
                Text(if (isEditing) "Save Schedule" else "Add Medicine")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
