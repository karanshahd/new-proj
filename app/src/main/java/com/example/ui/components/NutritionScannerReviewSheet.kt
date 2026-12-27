package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.nutrition.FoodItem
import com.example.data.nutrition.MealLogEntry
import com.example.data.nutrition.MealSlot
import com.example.data.scanner.ParsedNutritionLabel
import java.util.UUID

sealed class ScannedFoodDraft {
    data class FromBarcode(val barcode: String, val item: FoodItem?) : ScannedFoodDraft()
    data class FromLabel(val label: ParsedNutritionLabel) : ScannedFoodDraft()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScannerReviewSheet(
    dateKey: String,
    draft: ScannedFoodDraft,
    defaultSlot: MealSlot,
    onDismiss: () -> Unit,
    onSwitchToLabelScan: () -> Unit,
    onConfirmLog: (MealLogEntry, FoodItem?) -> Unit
) {
    val initialItem = (draft as? ScannedFoodDraft.FromBarcode)?.item
    val initialLabel = (draft as? ScannedFoodDraft.FromLabel)?.label

    var selectedSlot by remember { mutableStateOf(defaultSlot) }
    var name by remember(draft) {
        mutableStateOf(
            when (draft) {
                is ScannedFoodDraft.FromBarcode -> draft.item?.name ?: ""
                is ScannedFoodDraft.FromLabel -> ""
            }
        )
    }
    var brand by remember(draft) { mutableStateOf(initialItem?.brand.orEmpty()) }
    var servingDesc by remember(draft) {
        mutableStateOf(initialItem?.servingDescription ?: initialLabel?.servingDescription ?: "1 serving")
    }
    var servingsText by remember(draft) { mutableStateOf("1") }
    var kcalText by remember(draft) {
        mutableStateOf((initialItem?.caloriesKcal ?: initialLabel?.caloriesKcal)?.let { formatCleanNum(it) }.orEmpty())
    }
    var proteinText by remember(draft) {
        mutableStateOf((initialItem?.proteinG ?: initialLabel?.proteinG)?.let { formatCleanNum(it) }.orEmpty())
    }
    var carbsText by remember(draft) {
        mutableStateOf((initialItem?.carbsG ?: initialLabel?.carbsG)?.let { formatCleanNum(it) }.orEmpty())
    }
    var fatText by remember(draft) {
        mutableStateOf((initialItem?.fatG ?: initialLabel?.fatG)?.let { formatCleanNum(it) }.orEmpty())
    }
    var fiberText by remember(draft) {
        mutableStateOf((initialItem?.fiberG ?: initialLabel?.fiberG)?.let { formatCleanNum(it) }.orEmpty())
    }
    var sugarText by remember(draft) {
        mutableStateOf((initialItem?.sugarG ?: initialLabel?.sugarG)?.let { formatCleanNum(it) }.orEmpty())
    }
    var saveToCustomFoods by remember(draft) { mutableStateOf(initialItem == null) }

    val notFoundBarcode = draft is ScannedFoodDraft.FromBarcode && draft.item == null

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when (draft) {
                    is ScannedFoodDraft.FromBarcode ->
                        if (draft.item != null) "Scanned Product Ready" else "Barcode ${draft.barcode} Not Listed"
                    is ScannedFoodDraft.FromLabel -> "Scanned Nutrition Facts"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (notFoundBarcode) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "This barcode wasn't in the Open Food Facts catalog (or you're offline). Scan the Nutrition Facts panel on the package to read values directly on device.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedButton(
                            onClick = onSwitchToLabelScan,
                            modifier = Modifier.testTag("switch_to_label_scan_button")
                        ) {
                            Icon(Icons.Default.DocumentScanner, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Scan Nutrition Label Instead")
                        }
                    }
                }
            } else if (draft is ScannedFoodDraft.FromLabel && !draft.label.hasAnyNutrient()) {
                Text(
                    "Couldn't detect specific numbers automatically. You can type them below or re-scan closer to the label.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = if (draft is ScannedFoodDraft.FromBarcode) {
                        "Values from Open Food Facts (${initialItem?.servingDescription ?: "100 g"}). Adjust servings or tap Log."
                    } else {
                        "Extracted on-device from the label. Blank fields were not detected and stay empty unless you fill them in."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Meal Slot Picker
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MealSlot.entries) { slot ->
                    FilterChip(
                        selected = selectedSlot == slot,
                        onClick = { selectedSlot = slot },
                        label = { Text(slot.label) },
                        modifier = Modifier.testTag("scan_slot_${slot.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Food / Product Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scan_food_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = servingDesc,
                    onValueChange = { servingDesc = it },
                    label = { Text("Serving Size") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = servingsText,
                    onValueChange = { servingsText = it },
                    label = { Text("Servings") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.7f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it },
                    label = { Text("Calories") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = { carbsText = it },
                    label = { Text("Carbs (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fatText,
                    onValueChange = { fatText = it },
                    label = { Text("Fat (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = fiberText,
                    onValueChange = { fiberText = it },
                    label = { Text("Fibre (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sugarText,
                    onValueChange = { sugarText = it },
                    label = { Text("Sugar (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = saveToCustomFoods,
                    onCheckedChange = { saveToCustomFoods = it }
                )
                Text(
                    "Save to My Foods for instant future logging",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    val mult = (servingsText.toDoubleOrNull() ?: 1.0).coerceIn(0.1, 20.0)
                    val baseKcal = kcalText.toDoubleOrNull()?.takeIf { it >= 0.0 }
                    val baseProtein = proteinText.toDoubleOrNull()?.takeIf { it >= 0.0 }
                    val baseCarbs = carbsText.toDoubleOrNull()?.takeIf { it >= 0.0 }
                    val baseFat = fatText.toDoubleOrNull()?.takeIf { it >= 0.0 }
                    val baseFiber = fiberText.toDoubleOrNull()?.takeIf { it >= 0.0 }
                    val baseSugar = sugarText.toDoubleOrNull()?.takeIf { it >= 0.0 }
                    val source = when (draft) {
                        is ScannedFoodDraft.FromBarcode ->
                            if (draft.item != null) "Scanned Barcode • Open Food Facts" else "Scanned Barcode (Custom)"
                        is ScannedFoodDraft.FromLabel -> "Scanned Nutrition Label"
                    }

                    val entry = MealLogEntry(
                        dateKey = dateKey,
                        slot = selectedSlot,
                        foodName = name.trim(),
                        servingDescription = servingDesc.trim().ifBlank { "1 serving" },
                        servings = mult,
                        caloriesKcal = baseKcal?.times(mult),
                        proteinG = baseProtein?.times(mult),
                        carbsG = baseCarbs?.times(mult),
                        fatG = baseFat?.times(mult),
                        fiberG = baseFiber?.times(mult),
                        sugarG = baseSugar?.times(mult),
                        sourceLabel = source,
                        isEstimate = draft is ScannedFoodDraft.FromBarcode && draft.item != null
                    )

                    val customFood = if (saveToCustomFoods) {
                        FoodItem(
                            id = "scan_${UUID.randomUUID()}",
                            name = name.trim(),
                            brand = brand.trim(),
                            servingDescription = servingDesc.trim().ifBlank { "1 serving" },
                            caloriesKcal = baseKcal,
                            proteinG = baseProtein,
                            carbsG = baseCarbs,
                            fatG = baseFat,
                            fiberG = baseFiber,
                            sugarG = baseSugar,
                            sourceLabel = source,
                            isEstimate = false,
                            isCustom = true
                        )
                    } else null

                    onConfirmLog(entry, customFood)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_scanned_food_log_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Log to ${selectedSlot.label}")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun formatCleanNum(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString()
    else String.format(java.util.Locale.US, "%.1f", value)
}
