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
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.health.HealthConnectStatus
import com.example.data.local.BackupPreferences
import com.example.data.screen.ScreenTimeSummary
import com.example.data.sync.DayleafBackgroundSyncScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveAutoSyncSettingsCard(
    backupPrefs: BackupPreferences,
    healthStatus: HealthConnectStatus,
    screenTimeSummary: ScreenTimeSummary,
    hasCalendarPermission: Boolean,
    isLiveSyncing: Boolean,
    onSelectIntervalMinutes: (Int) -> Unit,
    onToggleAutoImportCalendarTodos: (Boolean) -> Unit,
    onSyncAllNow: () -> Unit,
    onRequestHealthBackgroundAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interval = backupPrefs.autoSyncIntervalMinutes
    val bgInterval = DayleafBackgroundSyncScheduler.effectiveBackgroundMinutes(interval)
    val isEnabled = interval > 0

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isEnabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_auto_sync_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isEnabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Autorenew,
                        contentDescription = null,
                        tint = if (isEnabled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live & Background Auto-Sync",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when (interval) {
                            0 -> "Paused • Tap an interval below to auto-refresh"
                            5 -> "Live every 5 min while open • Background every 15 min"
                            else -> "Live & background auto-refresh every $interval min"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isEnabled) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = if (isEnabled) "LIVE • ${interval}m" else "OFF",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Connected source readiness pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SyncSourceBadge(
                    icon = Icons.Rounded.Favorite,
                    label = when {
                        healthStatus.hasAnyPermission && healthStatus.hasBackgroundPermission -> "Health (Live + BG)"
                        healthStatus.hasAnyPermission -> "Health (Live)"
                        else -> "Health (Off)"
                    },
                    active = healthStatus.hasAnyPermission
                )
                SyncSourceBadge(
                    icon = Icons.Rounded.PhoneAndroid,
                    label = if (screenTimeSummary.hasPermission) "Usage Access" else "Usage (Off)",
                    active = screenTimeSummary.hasPermission
                )
                SyncSourceBadge(
                    icon = Icons.Rounded.CalendarMonth,
                    label = if (hasCalendarPermission) "Calendar" else "Calendar (Off)",
                    active = hasCalendarPermission
                )
            }

            // Refresh interval selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Refresh frequency",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        0 to "Off",
                        5 to "Every 5 min",
                        15 to "Every 15 min",
                        30 to "Every 30 min"
                    ).forEach { (mins, label) ->
                        FilterChip(
                            selected = interval == mins,
                            onClick = { onSelectIntervalMinutes(mins) },
                            label = { Text(label) },
                            leadingIcon = if (interval == mins) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("auto_sync_interval_${mins}")
                        )
                    }
                }
                if (interval == 5) {
                    Text(
                        text = "Android allows background jobs at 15-minute intervals minimum, so Dayleaf refreshes live every 5 min while open and every $bgInterval min in the background.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Calendar auto-import toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-add Calendar events to Today's To-Dos",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Automatically imports new calendar meetings into today's tracker during each sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = backupPrefs.autoSyncCalendarToTodos,
                    onCheckedChange = onToggleAutoImportCalendarTodos,
                    modifier = Modifier.testTag("auto_sync_calendar_todos_switch")
                )
            }

            // Optional Health Connect background permission prompt when supported & not yet granted
            if (healthStatus.hasAnyPermission &&
                healthStatus.backgroundReadSupported &&
                !healthStatus.hasBackgroundPermission
            ) {
                FilledTonalButton(
                    onClick = onRequestHealthBackgroundAccess,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("allow_health_background_sync_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Allow Health Connect in Background")
                }
            }

            // Last synced timestamp + Sync All Now CTA
            if (backupPrefs.lastAutoSyncEpochMs > 0L) {
                val formatted = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                    .format(Date(backupPrefs.lastAutoSyncEpochMs))
                val detail = backupPrefs.lastAutoSyncSummary.ifBlank { "Health • Screen Time • Calendar" }
                Text(
                    text = "Last auto-sync: $formatted • $detail",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onSyncAllNow,
                enabled = !isLiveSyncing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_all_integrations_now_button")
            ) {
                if (isLiveSyncing) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Syncing Health, Screen Time & Calendar…")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sync All Now")
                }
            }
        }
    }
}

@Composable
private fun SyncSourceBadge(
    icon: ImageVector,
    label: String,
    active: Boolean
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (active) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (active) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (active) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
