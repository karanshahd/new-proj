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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.JournalTileId
import com.example.data.MedicineTimeOfDay
import com.example.data.local.BackupPreferences
import com.example.notifications.DayleafReminderScheduler

@Composable
fun JournalTileCustomizationCard(
    backupPrefs: BackupPreferences,
    includeCycle: Boolean,
    onMoveTile: (JournalTileId, Int) -> Unit,
    onToggleTileVisible: (JournalTileId, Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val orderedTiles = remember(backupPrefs.journalTileOrderCsv, includeCycle) {
        backupPrefs.resolvedTileOrder(includeCycle)
    }
    val hiddenSet = remember(backupPrefs.journalHiddenTilesCsv, backupPrefs.journalShowReflectionTile) {
        backupPrefs.hiddenTileIds()
    }
    var expanded by remember { mutableStateOf(false) }
    val visibleCount = orderedTiles.count { it !in hiddenSet }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("journal_tile_customization_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text("Customize Journal Tiles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "$visibleCount of ${orderedTiles.size} tiles shown • Reorder or hide",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("toggle_tile_customizer_expand")
                ) {
                    Text(if (expanded) "Done" else "Edit")
                }
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                orderedTiles.forEachIndexed { index, tileId ->
                    val isVisible = tileId !in hiddenSet
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tileId.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tileId.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onMoveTile(tileId, -1) },
                                enabled = index > 0,
                                modifier = Modifier.testTag("tile_move_up_${tileId.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move ${tileId.label} up",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onMoveTile(tileId, 1) },
                                enabled = index < orderedTiles.lastIndex,
                                modifier = Modifier.testTag("tile_move_down_${tileId.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move ${tileId.label} down",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Switch(
                                checked = isVisible,
                                onCheckedChange = { onToggleTileVisible(tileId, it) },
                                modifier = Modifier.testTag("tile_visible_${tileId.name.lowercase()}")
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onResetDefaults,
                    modifier = Modifier
                        .align(Alignment.End)
                        .testTag("reset_journal_tiles_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Default Order")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartRemindersSettingsCard(
    backupPrefs: BackupPreferences,
    onToggleMedicineReminders: (Boolean) -> Unit,
    onToggleHabitReminder: (Boolean) -> Unit,
    onSetMedicineReminderHour: (MedicineTimeOfDay, Int) -> Unit,
    onSetHabitReminderHour: (Int) -> Unit,
    onSendTestReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_reminders_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text("Smart Medicine & Habit Reminders", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Only reminds you when a scheduled dose or habit is still pending, with one-tap Mark Taken",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Medicine reminders toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Medicine dose reminders", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Follows each medicine's recurring schedule & time of day",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = backupPrefs.medicineRemindersEnabled,
                    onCheckedChange = onToggleMedicineReminders,
                    modifier = Modifier.testTag("setting_medicine_reminders_switch")
                )
            }

            if (backupPrefs.medicineRemindersEnabled) {
                val slotHours = mapOf(
                    MedicineTimeOfDay.MORNING to listOf(7, 8, 9, 10),
                    MedicineTimeOfDay.AFTERNOON to listOf(12, 13, 14, 15),
                    MedicineTimeOfDay.EVENING to listOf(18, 19, 20),
                    MedicineTimeOfDay.BEDTIME to listOf(21, 22, 23)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MedicineTimeOfDay.entries.forEach { slot ->
                        val currentHour = backupPrefs.reminderHourFor(slot)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${slot.label} slot",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                slotHours[slot].orEmpty().forEach { hr ->
                                    FilterChip(
                                        selected = currentHour == hr,
                                        onClick = { onSetMedicineReminderHour(slot, hr) },
                                        label = { Text(DayleafReminderScheduler.formatHourLabel(hr)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Daily habit check-in toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Evening habit check-in", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Gentle nudge if any active habits are still unchecked",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = backupPrefs.habitReminderEnabled,
                    onCheckedChange = onToggleHabitReminder,
                    modifier = Modifier.testTag("setting_habit_reminder_switch")
                )
            }

            if (backupPrefs.habitReminderEnabled) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(18, 19, 20, 21, 22).forEach { hr ->
                        FilterChip(
                            selected = backupPrefs.habitReminderHour == hr,
                            onClick = { onSetHabitReminderHour(hr) },
                            label = { Text(DayleafReminderScheduler.formatHourLabel(hr)) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            FilledTonalButton(
                onClick = onSendTestReminder,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("send_test_reminder_button")
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send Test Medicine Reminder")
            }
        }
    }
}
