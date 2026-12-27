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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DiaryColorCatalog
import com.example.data.LifeScoreTemplate
import com.example.data.LifeScoreTemplateCatalog
import com.example.data.MetricPriority
import com.example.data.MoodCatalog
import com.example.data.MoodOption
import com.example.data.ScoreMetricKey
import java.util.UUID

fun parseHexColorOrNull(hex: String): Color? {
    val clean = hex.trim()
    if (clean.isEmpty()) return null
    val normalized = if (clean.startsWith("#")) clean else "#$clean"
    return runCatching {
        Color(android.graphics.Color.parseColor(normalized))
    }.getOrNull()
}

fun colorToHexString(color: Color): String {
    val rgb = color.toArgb() and 0xFFFFFF
    return "#%06X".format(rgb)
}

fun isDarkBackgroundColor(color: Color): Boolean = color.luminance() < 0.42f

private fun hsvToComposeColor(hue: Float, saturation: Float, value: Float): Color {
    val argb = android.graphics.Color.HSVToColor(
        floatArrayOf(hue.coerceIn(0f, 360f), saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
    )
    return Color(argb)
}

private fun colorToHsv(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv
}

@Composable
fun EmojiMoodPickerGrid(
    allMoods: List<MoodOption>,
    selectedMood: MoodOption?,
    onSelectMood: (MoodOption) -> Unit,
    onAddCustomMoodClick: (() -> Unit)? = null,
    onDeleteCustomMood: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "How are you feeling?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (selectedMood != null) {
                        "${selectedMood.emoji} ${selectedMood.label}"
                    } else {
                        "Pick an emoji mood below"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (onAddCustomMoodClick != null) {
                FilledTonalButton(
                    onClick = onAddCustomMoodClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_custom_mood_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Custom Mood")
                }
            }
        }

        val rows = remember(allMoods) { allMoods.chunked(3) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { option ->
                        val isSelected = selectedMood != null &&
                            selectedMood.emoji == option.emoji &&
                            selectedMood.label.equals(option.label, ignoreCase = true)
                        val accent = parseHexColorOrNull(option.colorHex) ?: MaterialTheme.colorScheme.primary
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 72.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectMood(option) }
                                .testTag("emoji_mood_${option.id}")
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = option.emoji,
                                        fontSize = 26.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (option.isCustom && onDeleteCustomMood != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .clickable { onDeleteCustomMood(option.id) }
                                            .testTag("delete_custom_mood_${option.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Delete custom mood ${option.label}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomMoodEditorDialog(
    onDismiss: () -> Unit,
    onSave: (MoodOption) -> Unit
) {
    var emoji by remember { mutableStateOf("✨") }
    var label by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf(MoodCatalog.customMoodColorHexes.first()) }
    var wellnessScore by remember { mutableLongStateOf(4L) }

    val feelOptions = listOf(
        5L to "Uplifted",
        4L to "Good",
        3L to "Neutral",
        2L to "Low",
        1L to "Tough"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Create Custom Mood",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4) },
                        label = { Text("Emoji") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(84.dp)
                            .testTag("custom_mood_emoji_input")
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it.take(24) },
                        label = { Text("Mood name") },
                        placeholder = { Text("e.g. Cozy, Focused") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_mood_label_input")
                    )
                }

                Text(
                    text = "Pick an emoji",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MoodCatalog.customEmojiPalette.forEach { candidate ->
                        val active = emoji == candidate
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { emoji = candidate }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = candidate, fontSize = 20.sp)
                            }
                        }
                    }
                }

                Text(
                    text = "Accent color",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoodCatalog.customMoodColorHexes.forEach { hex ->
                        val c = parseHexColorOrNull(hex) ?: MaterialTheme.colorScheme.primary
                        val selected = colorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Overall vibe (for Life Score trends)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    feelOptions.forEach { (score, name) ->
                        FilterChip(
                            selected = wellnessScore == score,
                            onClick = { wellnessScore = score },
                            label = { Text(name) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanEmoji = emoji.trim().ifBlank { "✨" }
                    val cleanLabel = label.trim()
                    if (cleanLabel.isNotBlank()) {
                        onSave(
                            MoodOption(
                                id = "custom_${UUID.randomUUID().toString().take(8)}",
                                emoji = cleanEmoji,
                                label = cleanLabel,
                                score = wellnessScore,
                                colorHex = colorHex,
                                isCustom = true
                            )
                        )
                    }
                },
                enabled = label.trim().isNotBlank(),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_custom_mood_button")
            ) {
                Text("Save Mood")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiaryColorPickerSheet(
    currentBgHex: String,
    currentTextHex: String,
    onApplyColors: (bgHex: String, textHex: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedBgHex by remember(currentBgHex) { mutableStateOf(currentBgHex) }
    var selectedTextHex by remember(currentTextHex) { mutableStateOf(currentTextHex) }
    var showCustomPaperSliders by remember { mutableStateOf(false) }

    val initialBgColor = parseHexColorOrNull(selectedBgHex) ?: Color(0xFFFFF9EC)
    val initialHsv = remember(selectedBgHex) { colorToHsv(initialBgColor) }
    var customHue by remember { mutableFloatStateOf(initialHsv[0]) }
    var customSat by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0.05f, 0.85f)) }
    var customVal by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0.15f, 1f)) }

    val previewBg = parseHexColorOrNull(selectedBgHex) ?: MaterialTheme.colorScheme.surfaceContainerLow
    val darkBg = isDarkBackgroundColor(previewBg)
    val previewText = parseHexColorOrNull(selectedTextHex)
        ?: if (darkBg) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Diary Color & Ink",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close color picker")
                }
            }

            // Live Stationery Preview
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = previewBg,
                border = BorderStroke(1.2.dp, previewText.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PREVIEW PAGE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = previewText.copy(alpha = 0.72f)
                    )
                    Text(
                        text = "A calm, colourful page for today's memories",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = previewText
                    )
                    Text(
                        text = "Your chosen paper tint and ink color apply to today's Journal card, full-screen Diary Studio, and Dashboard diary view.",
                        style = MaterialTheme.typography.bodySmall,
                        color = previewText.copy(alpha = 0.85f)
                    )
                }
            }

            // Paper Background Swatches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Paper Background",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(
                    onClick = { showCustomPaperSliders = !showCustomPaperSliders },
                    modifier = Modifier.testTag("diary_toggle_custom_color")
                ) {
                    Text(if (showCustomPaperSliders) "Hide Custom Picker" else "Custom Color…")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DiaryColorCatalog.paperPresets.forEach { preset ->
                    val swatchColor = parseHexColorOrNull(preset.hex) ?: MaterialTheme.colorScheme.surfaceContainerLow
                    val selected = selectedBgHex.equals(preset.hex, ignoreCase = true)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .width(62.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedBgHex = preset.hex
                                // Automatically pick light ink on dark paper if ink is still default
                                if (preset.hex.equals("#1E2430", ignoreCase = true) && selectedTextHex.isBlank()) {
                                    selectedTextHex = "#F8FAFC"
                                } else if (preset.hex.isBlank() && selectedTextHex.equals("#F8FAFC", ignoreCase = true)) {
                                    selectedTextHex = ""
                                }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("diary_paper_${preset.name.lowercase().replace(" ", "_")}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected ${preset.name}",
                                    tint = if (isDarkBackgroundColor(swatchColor)) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Custom HSV Sliders for Any Paper Color
            if (showCustomPaperSliders) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val rainbow = Brush.horizontalGradient(
                            listOf(
                                Color.Red,
                                Color.Yellow,
                                Color.Green,
                                Color.Cyan,
                                Color.Blue,
                                Color.Magenta,
                                Color.Red
                            )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(rainbow)
                        )
                        Text("Hue", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = customHue,
                            onValueChange = {
                                customHue = it
                                selectedBgHex = colorToHexString(hsvToComposeColor(customHue, customSat, customVal))
                            },
                            valueRange = 0f..360f
                        )
                        Text("Tint Saturation", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = customSat,
                            onValueChange = {
                                customSat = it
                                selectedBgHex = colorToHexString(hsvToComposeColor(customHue, customSat, customVal))
                            },
                            valueRange = 0f..0.9f
                        )
                        Text("Brightness", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = customVal,
                            onValueChange = {
                                customVal = it
                                selectedBgHex = colorToHexString(hsvToComposeColor(customHue, customSat, customVal))
                            },
                            valueRange = 0.12f..1f
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Ink / Text Color Swatches
            Text(
                text = "Ink / Text Color",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DiaryColorCatalog.inkPresets.forEach { preset ->
                    val inkColor = parseHexColorOrNull(preset.hex) ?: MaterialTheme.colorScheme.onSurface
                    val selected = selectedTextHex.equals(preset.hex, ignoreCase = true)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .width(62.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedTextHex = preset.hex }
                            .padding(vertical = 4.dp)
                            .testTag("diary_ink_${preset.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(inkColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected ${preset.name} ink",
                                    tint = if (isDarkBackgroundColor(inkColor)) Color.White else Color.Black,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        selectedBgHex = ""
                        selectedTextHex = ""
                        onApplyColors("", "")
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("diary_color_reset_button")
                ) {
                    Text("Reset")
                }
                Button(
                    onClick = {
                        onApplyColors(selectedBgHex, selectedTextHex)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("diary_color_apply_button")
                ) {
                    Text("Apply Colors")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LifeScoreTemplatesSheet(
    allTemplates: List<LifeScoreTemplate>,
    activeTemplateId: String,
    allMoods: List<MoodOption>,
    onApplyTemplate: (LifeScoreTemplate) -> Unit,
    onSaveCustomTemplate: (LifeScoreTemplate) -> Unit,
    onDeleteCustomTemplate: (String) -> Unit,
    onOpenManualWeights: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCreateDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Life Score Templates",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Switch scoring priorities for workdays, travel, recovery, or create your own",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close templates")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("create_life_score_template_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Template", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenManualWeights()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_manual_weights_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Fine-Tune", maxLines = 1)
                }
            }

            allTemplates.forEach { tpl ->
                val isActive = tpl.id == activeTemplateId
                val topPillars = tpl.weights.entries
                    .filter { it.value > 0 }
                    .sortedByDescending { it.value }
                    .take(4)

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (isActive) 1.6.dp else 1.dp,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            onApplyTemplate(tpl)
                            onDismiss()
                        }
                        .testTag("life_template_card_${tpl.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = tpl.emoji, fontSize = 24.sp)
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = tpl.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isActive) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = "Active",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (tpl.description.isNotBlank()) {
                                        Text(
                                            text = tpl.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (tpl.isCustom) {
                                IconButton(
                                    onClick = { onDeleteCustomTemplate(tpl.id) },
                                    modifier = Modifier.testTag("delete_template_${tpl.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete template ${tpl.name}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            topPillars.forEach { (metric, weight) ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = "${metric.shortLabel} ${MetricPriority.fromWeight(weight).shortLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (tpl.suggestedMoodEmoji.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "Mood ${tpl.suggestedMoodEmoji} ${tpl.suggestedMoodLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CustomLifeScoreTemplateDialog(
            allMoods = allMoods,
            onDismiss = { showCreateDialog = false },
            onSave = { tpl ->
                onSaveCustomTemplate(tpl)
                showCreateDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomLifeScoreTemplateDialog(
    allMoods: List<MoodOption>,
    onDismiss: () -> Unit,
    onSave: (LifeScoreTemplate) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("🎯") }
    var description by remember { mutableStateOf("") }
    var diaryPrompt by remember { mutableStateOf("") }
    var selectedSuggestedMood by remember { mutableStateOf<MoodOption?>(null) }
    val draftWeights = remember {
        mutableStateMapOf<ScoreMetricKey, Int>().apply {
            ScoreMetricKey.entries.forEach { put(it, it.defaultWeight) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "New Life Score Template",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.width(76.dp)
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(40) },
                        label = { Text("Template name") },
                        placeholder = { Text("e.g. Exam Prep, Weekend") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_template_name_input")
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LifeScoreTemplateCatalog.templateEmojis.forEach { candidate ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (emoji == candidate) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { emoji = candidate }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(candidate, fontSize = 18.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(100) },
                    label = { Text("Short note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = diaryPrompt,
                    onValueChange = { diaryPrompt = it.take(160) },
                    label = { Text("Daily reflection prompt (optional)") },
                    placeholder = { Text("Pre-fills today's prompt when applied") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Optional default mood",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedSuggestedMood == null,
                        onClick = { selectedSuggestedMood = null },
                        label = { Text("None") }
                    )
                    allMoods.take(8).forEach { m ->
                        FilterChip(
                            selected = selectedSuggestedMood?.id == m.id,
                            onClick = { selectedSuggestedMood = m },
                            label = { Text("${m.emoji} ${m.label}") }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "Pillar weightages (Off to 4×)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                ScoreMetricKey.entries.forEach { key ->
                    val w = draftWeights[key] ?: key.defaultWeight
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(key.shortLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                MetricPriority.fromWeight(w).label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MetricPriority.entries.forEach { prio ->
                                val active = w == prio.weight
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { draftWeights[key] = prio.weight }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = prio.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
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
                    val cleanName = name.trim()
                    if (cleanName.isNotBlank()) {
                        onSave(
                            LifeScoreTemplate(
                                id = "custom_tpl_${UUID.randomUUID().toString().take(8)}",
                                name = cleanName,
                                emoji = emoji.trim().ifBlank { "✨" },
                                description = description.trim(),
                                weights = draftWeights.toMap(),
                                suggestedMoodEmoji = selectedSuggestedMood?.emoji.orEmpty(),
                                suggestedMoodLabel = selectedSuggestedMood?.label.orEmpty(),
                                diaryPrompt = diaryPrompt.trim(),
                                isCustom = true
                            )
                        )
                    }
                },
                enabled = name.trim().isNotBlank(),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_custom_template_button")
            ) {
                Text("Save & Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
