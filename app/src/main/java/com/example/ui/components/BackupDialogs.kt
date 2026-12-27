package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupPreviewSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExportBackupOptionsDialog(
    onDismiss: () -> Unit,
    onConfirmExport: (passphrase: String?) -> Unit
) {
    var encryptEnabled by remember { mutableStateOf(true) }
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val passError = when {
        !encryptEnabled -> null
        passphrase.length < 4 -> "Use at least 4 characters for your backup passphrase."
        passphrase != confirmPassphrase -> "Passphrases do not match."
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Export Private Backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Includes all journal entries, health logs, finances, routines, life spaces, photos, and voice memos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Encrypt with passphrase (AES-256)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Recommended for diary, health & finance privacy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = encryptEnabled,
                            onCheckedChange = { encryptEnabled = it },
                            modifier = Modifier.testTag("export_encrypt_switch")
                        )
                    }
                }

                if (encryptEnabled) {
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it.take(128) },
                        label = { Text("Backup passphrase") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showPassword) "Hide passphrase" else "Show passphrase"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_passphrase_input")
                    )
                    OutlinedTextField(
                        value = confirmPassphrase,
                        onValueChange = { confirmPassphrase = it.take(128) },
                        label = { Text("Confirm passphrase") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = confirmPassphrase.isNotEmpty() && passphrase != confirmPassphrase,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_passphrase_confirm_input")
                    )
                    if (passError != null && (passphrase.isNotEmpty() || confirmPassphrase.isNotEmpty())) {
                        Text(
                            text = passError,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        text = "Keep this passphrase safe—Dayleaf cannot recover an encrypted backup without it.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmExport(if (encryptEnabled) passphrase else null) },
                enabled = !encryptEnabled || passError == null,
                modifier = Modifier.testTag("export_confirm_button")
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (encryptEnabled) "Encrypt & Save" else "Export Plain JSON")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun DecryptBackupDialog(
    errorText: String? = null,
    onDismiss: () -> Unit,
    onSubmitPassphrase: (String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Encrypted Backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the passphrase used when this Dayleaf backup was exported.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it.take(128) },
                    label = { Text("Passphrase") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPassword) "Hide passphrase" else "Show passphrase"
                            )
                        }
                    },
                    isError = !errorText.isNullOrBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decrypt_passphrase_input")
                )
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitPassphrase(passphrase) },
                enabled = passphrase.isNotBlank(),
                modifier = Modifier.testTag("decrypt_submit_button")
            ) {
                Text("Unlock & Preview")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ConfirmRestoreBackupDialog(
    summary: BackupPreviewSummary,
    onDismiss: () -> Unit,
    onConfirmRestore: () -> Unit
) {
    val exportedLabel = remember(summary.exportedAtMillis) {
        if (summary.exportedAtMillis > 0L) {
            SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(summary.exportedAtMillis))
        } else {
            "Unknown date"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Replace Device Data?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Restoring this backup will replace your current device records. Dayleaf will automatically save a pre-restore safety copy on this device first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Backup exported $exportedLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• ${summary.entriesCount} journal pages",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• ${summary.habitsCount} habits · ${summary.medicinesCount} medicines · ${summary.goalsCount} goals",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• ${summary.listsAndCelebrationsCount} lists/celebrations · ${summary.accountsCount} finance accounts",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (summary.lifeModulesCount > 0) {
                            Text(
                                text = "• ${summary.lifeModulesCount} Life Spaces records (capsules, people, trips, renewals, focus)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = "• ${summary.mediaFilesCount} bundled photos & voice memos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRestore,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_restore_button")
            ) {
                Text("Save Safety Copy & Restore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
