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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.data.local.BackupPreferences
import com.example.security.PrivacyLockManager
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun PrivacyLockGate(
    biometricEnabled: Boolean,
    failedAttempts: Int = 0,
    lockoutUntilEpochMs: Long = 0L,
    onVerifyPin: (String) -> Boolean,
    onRecordPinAttempt: (Boolean) -> Unit = {},
    onUnlocked: () -> Unit,
    onRecoveredViaDeviceLock: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val biometricsReady = remember(context) { PrivacyLockManager.canUseBiometrics(context) }
    val deviceCredReady = remember(context) { PrivacyLockManager.canUseDeviceCredential(context) }

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    val remainingLockSeconds = ((lockoutUntilEpochMs - nowMs + 999L) / 1000L).coerceAtLeast(0L)
    val isLockedOut = remainingLockSeconds > 0L

    LaunchedEffect(lockoutUntilEpochMs) {
        nowMs = System.currentTimeMillis()
        while (lockoutUntilEpochMs > System.currentTimeMillis()) {
            delay(500L)
            nowMs = System.currentTimeMillis()
        }
    }

    // Auto-trigger biometric prompt once when lock gate appears if enabled
    LaunchedEffect(biometricEnabled, biometricsReady, activity) {
        if (biometricEnabled && biometricsReady && activity != null) {
            PrivacyLockManager.showBiometricUnlock(
                activity = activity,
                onSuccess = {
                    onRecordPinAttempt(true)
                    onUnlocked()
                },
                onError = { msg -> errorMessage = msg }
            )
        }
    }

    fun handlePinEvaluation(candidate: String, forceSubmit: Boolean) {
        if (isLockedOut || candidate.length < 4) return
        if (onVerifyPin(candidate)) {
            errorMessage = null
            enteredPin = ""
            onRecordPinAttempt(true)
            onUnlocked()
        } else if (forceSubmit || candidate.length >= 6) {
            onRecordPinAttempt(false)
            val nextFails = failedAttempts + 1
            val attemptsLeftBeforeCooldown = (5 - nextFails).coerceAtLeast(0)
            errorMessage = if (attemptsLeftBeforeCooldown > 0) {
                "Incorrect PIN ($attemptsLeftBeforeCooldown attempt${if (attemptsLeftBeforeCooldown == 1) "" else "s"} left before cooldown)."
            } else {
                "Too many wrong PIN attempts. Please wait before trying again."
            }
            enteredPin = ""
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("privacy_lock_gate")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Dayleaf is locked",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Dayleaf is Locked",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enter your 4–6 digit PIN to open your private journal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // PIN Dots indicator (up to 6 dots)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    repeat(6) { index ->
                        val filled = index < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(if (filled) 15.dp else 12.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                if (isLockedOut) {
                    Text(
                        text = "Too many wrong attempts. Try again in ${remainingLockSeconds}s.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                } else if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // 3x4 Numeric Keypad (all buttons >= 64.dp touch target)
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { digit ->
                                KeypadDigitButton(
                                    digit = digit,
                                    enabled = !isLockedOut,
                                    onClick = {
                                        if (isLockedOut) return@KeypadDigitButton
                                        errorMessage = null
                                        if (enteredPin.length < 6) {
                                            val next = enteredPin + digit
                                            enteredPin = next
                                            handlePinEvaluation(next, forceSubmit = false)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Bottom row: Biometric | 0 | Backspace
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (biometricEnabled && biometricsReady && activity != null) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        PrivacyLockManager.showBiometricUnlock(
                                            activity = activity,
                                            onSuccess = onUnlocked,
                                            onError = { msg -> errorMessage = msg }
                                        )
                                    }
                                    .testTag("lock_biometric_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fingerprint,
                                        contentDescription = "Unlock with biometrics",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.size(68.dp))
                        }

                        KeypadDigitButton(
                            digit = "0",
                            enabled = !isLockedOut,
                            onClick = {
                                if (isLockedOut) return@KeypadDigitButton
                                errorMessage = null
                                if (enteredPin.length < 6) {
                                    val next = enteredPin + "0"
                                    enteredPin = next
                                    handlePinEvaluation(next, forceSubmit = false)
                                }
                            }
                        )

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (enteredPin.isNotEmpty()) {
                                        enteredPin = enteredPin.dropLast(1)
                                    }
                                }
                                .testTag("lock_backspace_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Delete last digit",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                // Explicit Unlock button for 4 or 5 digit PINs if user wants visual confirmation
                if (enteredPin.length in 4..5 && !isLockedOut) {
                    Button(
                        onClick = { handlePinEvaluation(enteredPin, forceSubmit = true) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lock_submit_pin_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unlock")
                    }
                }

                if (deviceCredReady && activity != null) {
                    TextButton(
                        onClick = {
                            PrivacyLockManager.showDeviceCredentialRecovery(
                                activity = activity,
                                onSuccess = onRecoveredViaDeviceLock,
                                onError = { msg -> errorMessage = msg }
                            )
                        },
                        modifier = Modifier.testTag("lock_forgot_pin_button")
                    ) {
                        Text("Forgot PIN? Recover with Device Lock")
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadDigitButton(
    digit: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (enabled) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("lock_key_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
fun PinSetupDialog(
    isChangingExisting: Boolean,
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit
) {
    var step by remember { mutableStateOf(1) } // 1 = enter new PIN, 2 = confirm PIN
    var firstPin by remember { mutableStateOf("") }
    var secondPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val activePin = if (step == 1) firstPin else secondPin

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Key, contentDescription = null) },
        title = {
            Text(
                text = when {
                    step == 1 && isChangingExisting -> "Enter New PIN"
                    step == 1 -> "Create Privacy PIN"
                    else -> "Confirm Your PIN"
                }
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (step == 1) {
                        "Choose a 4 to 6 digit PIN to protect your journal & diary."
                    } else {
                        "Re-enter your PIN to confirm."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(6) { idx ->
                        val filled = idx < activePin.length
                        Box(
                            modifier = Modifier
                                .size(if (filled) 13.dp else 10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("", "0", "⌫")
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { r ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            r.forEach { key ->
                                if (key.isEmpty()) {
                                    Spacer(modifier = Modifier.size(52.dp))
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                errorText = null
                                                if (key == "⌫") {
                                                    if (step == 1) firstPin = firstPin.dropLast(1)
                                                    else secondPin = secondPin.dropLast(1)
                                                } else {
                                                    if (step == 1 && firstPin.length < 6) firstPin += key
                                                    else if (step == 2 && secondPin.length < 6) secondPin += key
                                                }
                                            }
                                            .testTag("pin_setup_key_$key")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                                fontWeight = FontWeight.SemiBold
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
            Button(
                onClick = {
                    if (step == 1) {
                        if (firstPin.length < 4) {
                            errorText = "Enter at least 4 digits"
                        } else {
                            step = 2
                            secondPin = ""
                        }
                    } else {
                        if (secondPin == firstPin) {
                            onConfirmPin(firstPin)
                        } else {
                            errorText = "PINs didn't match. Try again."
                            secondPin = ""
                        }
                    }
                },
                enabled = activePin.length >= 4,
                modifier = Modifier.testTag("pin_setup_confirm_button")
            ) {
                Text(if (step == 1) "Next" else "Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyLockSettingsCard(
    prefs: BackupPreferences,
    onSaveNewPin: (String) -> Unit,
    onToggleLockEnabled: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleHideInRecents: (Boolean) -> Unit,
    onToggleHideWidgetsWhenLocked: (Boolean) -> Unit = {},
    onSetAutoLockDelay: (Long) -> Unit,
    onRemovePin: () -> Unit
) {
    val context = LocalContext.current
    val biometricsAvailable = remember(context) { PrivacyLockManager.canUseBiometrics(context) }
    var showPinDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("privacy_lock_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PRIVACY & APP LOCK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "PIN, Biometrics & Recents Privacy",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Text(
                text = "Lock Dayleaf with a salted local PIN and Fingerprint / Face unlock. Home screen widgets continue showing your live dashboard stats.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Enable/Disable Privacy Lock Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Privacy Lock", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (prefs.hasPinConfigured) {
                            if (prefs.privacyLockEnabled) "Active • Requires PIN or biometrics" else "PIN saved • Lock paused"
                        } else {
                            "Set a 4–6 digit PIN to activate"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.privacyLockEnabled && prefs.hasPinConfigured,
                    onCheckedChange = { wantEnabled ->
                        if (wantEnabled && !prefs.hasPinConfigured) {
                            showPinDialog = true
                        } else {
                            onToggleLockEnabled(wantEnabled)
                        }
                    },
                    modifier = Modifier.testTag("privacy_lock_toggle")
                )
            }

            if (prefs.hasPinConfigured) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Biometric Unlock Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Fingerprint / Face Unlock", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (biometricsAvailable) "Unlock instantly with device biometrics" else "Not enrolled in device settings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = prefs.biometricEnabled && biometricsAvailable,
                        enabled = biometricsAvailable,
                        onCheckedChange = onToggleBiometric,
                        modifier = Modifier.testTag("privacy_biometric_toggle")
                    )
                }

                // Hide App Preview in Recent Apps (FLAG_SECURE)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Hide preview in Recent Apps", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Blanks app switcher preview while lock is active",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = prefs.hideInRecents,
                        onCheckedChange = onToggleHideInRecents,
                        modifier = Modifier.testTag("privacy_hide_recents_toggle")
                    )
                }

                // Hide Home Screen Widget Details While Locked
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Hide widget details when locked", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Masks mood, sleep, spending, and steps on Home Screen widgets",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = prefs.hideWidgetsWhenLocked,
                        onCheckedChange = onToggleHideWidgetsWhenLocked,
                        modifier = Modifier.testTag("privacy_hide_widgets_toggle")
                    )
                }

                // Auto-lock delay chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Auto-lock when leaving app",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            0L to "Immediately",
                            60L to "After 1 min",
                            300L to "After 5 min"
                        ).forEach { (secs, label) ->
                            FilterChip(
                                selected = prefs.autoLockDelaySeconds == secs,
                                onClick = { onSetAutoLockDelay(secs) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showPinDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("change_pin_button")
                    ) {
                        Text("Change PIN")
                    }
                    OutlinedButton(
                        onClick = onRemovePin,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("remove_pin_button")
                    ) {
                        Text("Remove Lock")
                    }
                }
            } else {
                Button(
                    onClick = { showPinDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("setup_pin_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Set Up Privacy PIN")
                }
            }
        }
    }

    if (showPinDialog) {
        PinSetupDialog(
            isChangingExisting = prefs.hasPinConfigured,
            onDismiss = { showPinDialog = false },
            onConfirmPin = { pin ->
                onSaveNewPin(pin)
                showPinDialog = false
            }
        )
    }
}
