package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoodOption
import com.example.data.SpendingCategory

private enum class QuickAddMode { MENU, EXPENSE, NOTE }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddBottomSheet(
    allMoods: List<MoodOption>,
    selectedMoodLabel: String,
    waterGlassesToday: Long,
    waterGoal: Long,
    currencySymbol: String,
    gentleFeedbackEnabled: Boolean,
    onSelectMood: (MoodOption) -> Unit,
    onAddWater: () -> Unit,
    onAddExpense: (Double, SpendingCategory, String) -> Unit,
    onAddQuickNote: (String) -> Unit,
    onStartVoiceMemo: () -> Unit,
    onOpenFocusTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(QuickAddMode.MENU) }
    var amountText by remember { mutableStateOf("") }
    var expenseCategory by remember { mutableStateOf(SpendingCategory.FOOD) }
    var expenseNote by remember { mutableStateOf("") }
    var quickNote by remember { mutableStateOf("") }
    val haptic = rememberGentleHaptic(gentleFeedbackEnabled)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = when (mode) {
                    QuickAddMode.MENU -> "Quick add"
                    QuickAddMode.EXPENSE -> "Add an expense"
                    QuickAddMode.NOTE -> "Write a quick note"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (mode == QuickAddMode.MENU) {
                Text(
                    "A small update is all it takes to keep your day in sync.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (mode) {
                QuickAddMode.MENU -> {
                    // Instant Mood Picker Row
                    Text(
                        text = "How are you feeling?",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allMoods.take(10).forEach { mood ->
                            val active = selectedMoodLabel.equals(mood.label, ignoreCase = true)
                            Surface(
                                shape = CircleShape,
                                color = if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        haptic()
                                        onSelectMood(mood)
                                        onDismiss()
                                    }
                                    .testTag("quick_add_mood_${mood.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(mood.emoji, fontSize = 18.sp)
                                    Text(
                                        text = mood.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // 2x2 Quick Action Grid + Focus Timer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickAddActionTile(
                            icon = Icons.Rounded.WaterDrop,
                            title = "+1 Water",
                            subtitle = "$waterGlassesToday / $waterGoal today",
                            onClick = {
                                haptic()
                                onAddWater()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_add_water")
                        )
                        QuickAddActionTile(
                            icon = Icons.Rounded.Payments,
                            title = "Expense",
                            subtitle = "Log $currencySymbol spend",
                            onClick = { mode = QuickAddMode.EXPENSE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_add_expense")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickAddActionTile(
                            icon = Icons.Rounded.EditNote,
                            title = "Quick Note",
                            subtitle = "Append to diary",
                            onClick = { mode = QuickAddMode.NOTE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_add_note")
                        )
                        QuickAddActionTile(
                            icon = Icons.Rounded.Mic,
                            title = "Voice Memo",
                            subtitle = "Record audio",
                            onClick = {
                                haptic()
                                onDismiss()
                                onStartVoiceMemo()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_add_voice")
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenFocusTimer()
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("quick_add_focus")
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Focus Timer (Reading, Study, Meditation)")
                    }
                }

                QuickAddMode.EXPENSE -> {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { txt ->
                            amountText = txt.filter { it.isDigit() || it == '.' }.take(10)
                        },
                        label = { Text("Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_expense_amount")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SpendingCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = expenseCategory == cat,
                                onClick = { expenseCategory = cat },
                                label = { Text(cat.shortLabel) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = expenseNote,
                        onValueChange = { expenseNote = it.take(80) },
                        label = { Text("Merchant or note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { mode = QuickAddMode.MENU },
                            modifier = Modifier.weight(1f)
                        ) { Text("Back") }
                        Button(
                            onClick = {
                                val amt = amountText.toDoubleOrNull() ?: 0.0
                                if (amt > 0.0) {
                                    haptic()
                                    onAddExpense(amt, expenseCategory, expenseNote)
                                    onDismiss()
                                }
                            },
                            enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("quick_expense_save")
                        ) { Text("Save Expense") }
                    }
                }

                QuickAddMode.NOTE -> {
                    OutlinedTextField(
                        value = quickNote,
                        onValueChange = { quickNote = it.take(2000) },
                        label = { Text("What's on your mind?") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_note_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { mode = QuickAddMode.MENU },
                            modifier = Modifier.weight(1f)
                        ) { Text("Back") }
                        Button(
                            onClick = {
                                if (quickNote.isNotBlank()) {
                                    haptic()
                                    onAddQuickNote(quickNote)
                                    onDismiss()
                                }
                            },
                            enabled = quickNote.isNotBlank(),
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("quick_note_save")
                        ) { Text("Add to Diary") }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
