package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.ui.components.DiaryColorPickerSheet
import com.example.ui.components.FreehandInkPad
import com.example.ui.components.isDarkBackgroundColor
import com.example.ui.components.parseHexColorOrNull

enum class DiaryStudioMode {
    WRITE,
    INK
}

@Composable
fun DiaryStudioOverlay(
    dateKey: String,
    diaryTitle: String,
    diaryText: String,
    inkStrokesJson: String,
    initialMode: DiaryStudioMode,
    onTitleChange: (String) -> Unit,
    onTextChange: (String) -> Unit,
    onInkJsonChange: (String) -> Unit,
    onDictateToDiary: () -> Unit = {},
    diaryBgColorHex: String = "",
    diaryTextColorHex: String = "",
    onUpdateDiaryColors: (String, String) -> Unit = { _, _ -> },
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var showColorPicker by remember { mutableStateOf(false) }

    val customBg = remember(diaryBgColorHex) { parseHexColorOrNull(diaryBgColorHex) }
    val paperBg = customBg ?: MaterialTheme.colorScheme.surfaceContainerLowest
    val isDarkPaper = customBg != null && isDarkBackgroundColor(customBg)
    val customInk = remember(diaryTextColorHex) { parseHexColorOrNull(diaryTextColorHex) }
    val effectiveInk = customInk ?: if (isDarkPaper) androidx.compose.ui.graphics.Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface
    val hasCustomTheme = diaryBgColorHex.isNotBlank() || diaryTextColorHex.isNotBlank()

    val wordCount = remember(diaryText) {
        diaryText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onDone,
                                modifier = Modifier.testTag("diary_studio_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Close diary studio"
                                )
                            }
                            Column {
                                Text(
                                    text = "DAILY DIARY STUDIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = DateUtils.formatFullDate(dateKey),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (mode == DiaryStudioMode.WRITE) {
                                IconButton(
                                    onClick = { showColorPicker = true },
                                    modifier = Modifier.testTag("diary_studio_color_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = "Diary color picker",
                                        tint = if (hasCustomTheme) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = onDictateToDiary,
                                    modifier = Modifier.testTag("diary_studio_dictate_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = "Dictate into diary",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Button(
                                onClick = onDone,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("diary_studio_done")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Done")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        SegmentedButton(
                            selected = mode == DiaryStudioMode.WRITE,
                            onClick = { mode = DiaryStudioMode.WRITE },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("diary_mode_write")
                        ) {
                            Text("Free-Write Diary")
                        }
                        SegmentedButton(
                            selected = mode == DiaryStudioMode.INK,
                            onClick = { mode = DiaryStudioMode.INK },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = { Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("diary_mode_ink")
                        ) {
                            Text("S-Pen Ink Pad")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (mode == DiaryStudioMode.WRITE) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Clean distraction-free paper title
                    BasicTextField(
                        value = diaryTitle,
                        onValueChange = onTitleChange,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diary_studio_title_input"),
                        decorationBox = { inner ->
                            if (diaryTitle.isEmpty()) {
                                Text(
                                    text = "Give today's page a title (optional)...",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                            inner()
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Distraction-free personal page • Autosaved privately on device",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$wordCount word${if (wordCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = paperBg,
                        border = BorderStroke(1.dp, if (isDarkPaper) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(440.dp)
                    ) {
                        BasicTextField(
                            value = diaryText,
                            onValueChange = onTextChange,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = effectiveInk
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp)
                                .testTag("diary_studio_body_input"),
                            decorationBox = { inner ->
                                if (diaryText.isEmpty()) {
                                    Text(
                                        text = "Pour your thoughts out freely here — no prompts, no structure, just your own voice for today...",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = effectiveInk.copy(alpha = 0.50f)
                                    )
                                }
                                inner()
                            }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    FreehandInkPad(
                        initialInkJson = inkStrokesJson,
                        onInkJsonChanged = onInkJsonChange,
                        modifier = Modifier.fillMaxSize(),
                        canvasModifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }

    if (showColorPicker) {
        DiaryColorPickerSheet(
            currentBgHex = diaryBgColorHex,
            currentTextHex = diaryTextColorHex,
            onApplyColors = onUpdateDiaryColors,
            onDismiss = { showColorPicker = false }
        )
    }
}
