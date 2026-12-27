package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.data.local.BackupPreferences
import com.example.notifications.DayleafReminderScheduler
import com.example.ui.components.DayleafPageHeader

@Composable
fun ProfileHubScreen(
    profile: UserProfile,
    backupPrefs: BackupPreferences,
    totalEntriesCount: Int,
    onOpenSettingsSection: (SettingsSection) -> Unit,
    onToggleQuietHours: (enabled: Boolean, startHour: Int, endHour: Int) -> Unit,
    onToggleHydrationReminder: (enabled: Boolean, hour: Int) -> Unit,
    onToggleMoodReminder: (enabled: Boolean, hour: Int) -> Unit,
    onToggleJournalReminder: (enabled: Boolean, hour: Int) -> Unit,
    onToggleLanguageReminder: (enabled: Boolean, hour: Int) -> Unit,
    onToggleNutritionReminder: (enabled: Boolean, hour: Int) -> Unit,
    onToggleHideNotifDetailsWhenLocked: (Boolean) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            DayleafPageHeader(
                eyebrow = "YOUR SPACE",
                title = "Make Dayleaf yours",
                subtitle = "Your profile, preferences and privacy controls."
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            profile.displayName.ifBlank { "Your Dayleaf" },
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "$totalEntriesCount recorded days • Local-first private vault",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (backupPrefs.isGoogleConnected) {
                            Text(
                                "Google Drive connected: ${backupPrefs.connectedEmail}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Actionable Notifications & Quiet Hours Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Actionable Notifications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Log water, mood, or habits straight from notifications — even while closed.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    ReminderToggleRow(
                        label = "Quiet Hours (${DayleafReminderScheduler.formatHourLabel(backupPrefs.quietStartHour)} – ${DayleafReminderScheduler.formatHourLabel(backupPrefs.quietEndHour)})",
                        checked = backupPrefs.quietHoursEnabled,
                        onCheckedChange = { onToggleQuietHours(it, backupPrefs.quietStartHour, backupPrefs.quietEndHour) }
                    )
                    ReminderToggleRow(
                        label = "Hide notification details on lock screen",
                        checked = backupPrefs.hideNotificationDetailsWhenLocked,
                        onCheckedChange = onToggleHideNotifDetailsWhenLocked
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ReminderToggleRow(
                        label = "Hydration (+250/+500 ml) • ${DayleafReminderScheduler.formatHourLabel(backupPrefs.hydrationReminderHour)}",
                        checked = backupPrefs.hydrationReminderEnabled,
                        onCheckedChange = { onToggleHydrationReminder(it, backupPrefs.hydrationReminderHour) }
                    )
                    ReminderToggleRow(
                        label = "Mood Check-In • ${DayleafReminderScheduler.formatHourLabel(backupPrefs.moodReminderHour)}",
                        checked = backupPrefs.moodReminderEnabled,
                        onCheckedChange = { onToggleMoodReminder(it, backupPrefs.moodReminderHour) }
                    )
                    ReminderToggleRow(
                        label = "Evening Journal & Voice • ${DayleafReminderScheduler.formatHourLabel(backupPrefs.journalReminderHour)}",
                        checked = backupPrefs.journalReminderEnabled,
                        onCheckedChange = { onToggleJournalReminder(it, backupPrefs.journalReminderHour) }
                    )
                    ReminderToggleRow(
                        label = "Daily Languages • ${DayleafReminderScheduler.formatHourLabel(backupPrefs.languageReminderHour)}",
                        checked = backupPrefs.languageReminderEnabled,
                        onCheckedChange = { onToggleLanguageReminder(it, backupPrefs.languageReminderHour) }
                    )
                    ReminderToggleRow(
                        label = "Nutrition Meal Log • ${DayleafReminderScheduler.formatHourLabel(backupPrefs.nutritionReminderHour)}",
                        checked = backupPrefs.nutritionReminderEnabled,
                        onCheckedChange = { onToggleNutritionReminder(it, backupPrefs.nutritionReminderHour) }
                    )
                }
            }
        }

        // Settings Shortcuts
        item {
            Text("Settings & Controls", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        item {
            ProfileShortcutRow(
                title = "Appearance, Fonts & Wallpaper",
                subtitle = "Theme presets, editorial fonts, dark mode & custom wallpapers",
                icon = Icons.Default.Palette,
                tag = "profile_appearance_row",
                onClick = { onOpenSettingsSection(SettingsSection.ALL) }
            )
        }
        item {
            ProfileShortcutRow(
                title = "Goals, Habits, Medicines & Routines",
                subtitle = "Configure daily targets, active habits, life score weights & reminders",
                icon = Icons.Default.Settings,
                tag = "profile_goals_row",
                onClick = { onOpenSettingsSection(SettingsSection.GOALS_HEALTH) }
            )
        }
        item {
            ProfileShortcutRow(
                title = "Privacy Lock & Security",
                subtitle = if (backupPrefs.privacyLockEnabled) "PIN / Biometric protection active" else "Configure PIN, lockout limit & widget privacy",
                icon = Icons.Default.Lock,
                tag = "profile_privacy_row",
                onClick = { onOpenSettingsSection(SettingsSection.PRIVACY_BACKUP) }
            )
        }
        item {
            ProfileShortcutRow(
                title = "Live Sync (Health, Calendar & Screen Time)",
                subtitle = if (backupPrefs.autoSyncIntervalMinutes > 0) "Auto-sync every ${backupPrefs.autoSyncIntervalMinutes}m" else "Manual sync",
                icon = Icons.Default.Sync,
                tag = "profile_sync_row",
                onClick = { onOpenSettingsSection(SettingsSection.GOALS_HEALTH) }
            )
        }
        item {
            ProfileShortcutRow(
                title = "Encrypted Backups & Google Drive",
                subtitle = "Password-encrypted local backups, safety copies & Drive sync",
                icon = Icons.Default.Backup,
                tag = "profile_backup_row",
                onClick = { onOpenSettingsSection(SettingsSection.PRIVACY_BACKUP) }
            )
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun ReminderToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ProfileShortcutRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open $title", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
