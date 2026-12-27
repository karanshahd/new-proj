package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.VoiceMemoItem
import com.example.data.audio.VoiceMemoAudioManager
import com.example.data.audio.VoicePlaybackState
import com.example.data.audio.VoiceRecorderState
import com.example.data.screen.ScreenTimeSummary
import com.example.ui.screens.DiaryStudioMode
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DirectFreeDiaryCard(
    dateKey: String,
    diaryTitle: String,
    diaryText: String,
    inkStrokeCount: Int,
    voiceMemos: List<VoiceMemoItem>,
    recorderState: VoiceRecorderState,
    playbackState: VoicePlaybackState,
    onTitleChange: (String) -> Unit,
    onTextChange: (String) -> Unit,
    onDictateToDiary: () -> Unit,
    onStartVoiceMemo: () -> Unit,
    onStopSaveVoiceMemo: () -> Unit,
    onCancelVoiceMemo: () -> Unit,
    onTogglePlayVoiceMemo: (VoiceMemoItem) -> Unit,
    onDeleteVoiceMemo: (VoiceMemoItem) -> Unit,
    onOpenDiaryStudio: (DiaryStudioMode) -> Unit,
    modifier: Modifier = Modifier,
    diaryBgColorHex: String = "",
    diaryTextColorHex: String = "",
    onUpdateDiaryColors: (String, String) -> Unit = { _, _ -> }
) {
    var showColorPicker by remember { mutableStateOf(false) }
    val wordCount = remember(diaryText) {
        diaryText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val accentColor = MaterialTheme.colorScheme.tertiary
    val isRecordingThisDay = recorderState.isRecording

    val customBg = remember(diaryBgColorHex) { parseHexColorOrNull(diaryBgColorHex) }
    val cardBgColor = customBg ?: MaterialTheme.colorScheme.surfaceContainerLow
    val isDarkPaper = customBg != null && isDarkBackgroundColor(customBg)
    val customInk = remember(diaryTextColorHex) { parseHexColorOrNull(diaryTextColorHex) }
    val effectiveInkColor = customInk ?: if (isDarkPaper) androidx.compose.ui.graphics.Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface
    val subtleTextColor = if (isDarkPaper) androidx.compose.ui.graphics.Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant
    val hasCustomTheme = diaryBgColorHex.isNotBlank() || diaryTextColorHex.isNotBlank()

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBgColor,
        border = BorderStroke(1.2.dp, if (isDarkPaper) accentColor.copy(alpha = 0.55f) else accentColor.copy(alpha = 0.32f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("direct_free_diary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        color = accentColor.copy(alpha = 0.55f),
                        topLeft = Offset(0f, 18.dp.toPx()),
                        size = Size(4.dp.toPx(), (size.height - 36.dp.toPx()).coerceAtLeast(0f))
                    )
                }
                .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: Title + Word Count + S-Pen & Fullscreen icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "FREE DIARY",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = buildString {
                                if (wordCount > 0) append("$wordCount words") else append("Write or speak freely")
                                if (voiceMemos.isNotEmpty()) append(" • ${voiceMemos.size} voice")
                                if (inkStrokeCount > 0) append(" • Ink")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = subtleTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showColorPicker = true },
                        modifier = Modifier.testTag("diary_inline_color_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Diary color picker",
                            tint = if (hasCustomTheme) accentColor else subtleTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onOpenDiaryStudio(DiaryStudioMode.INK) },
                        modifier = Modifier.testTag("diary_inline_ink_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Draw,
                            contentDescription = "Open S-Pen Ink Pad",
                            tint = if (inkStrokeCount > 0) accentColor else subtleTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onOpenDiaryStudio(DiaryStudioMode.WRITE) },
                        modifier = Modifier.testTag("diary_inline_expand_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Open full-screen diary",
                            tint = subtleTextColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = effectiveInkColor,
                unfocusedTextColor = effectiveInkColor,
                cursorColor = accentColor,
                focusedBorderColor = accentColor,
                unfocusedBorderColor = effectiveInkColor.copy(alpha = 0.24f),
                focusedPlaceholderColor = subtleTextColor.copy(alpha = 0.72f),
                unfocusedPlaceholderColor = subtleTextColor.copy(alpha = 0.72f)
            )

            // Inline Title Input
            OutlinedTextField(
                value = diaryTitle,
                onValueChange = { onTitleChange(it.take(120)) },
                placeholder = { Text("Chapter or headline for ${DateUtils.formatShortDate(dateKey)} (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_inline_title_input")
            )

            // Inline Free Diary Body Input
            OutlinedTextField(
                value = diaryText,
                onValueChange = { onTextChange(it.take(20_000)) },
                placeholder = { Text("Pour out your thoughts, stories, or reflections directly here…") },
                minLines = 4,
                maxLines = 10,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_inline_body_input")
            )

            // Live Recording Bar (when recording a voice memo)
            AnimatedVisibility(visible = isRecordingThisDay) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_memo_recording_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onCancelVoiceMemo,
                            modifier = Modifier.testTag("voice_memo_cancel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancel recording",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }

                        LiveWaveformBars(
                            amplitude = recorderState.amplitudeNormalized,
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                        )

                        Text(
                            text = VoiceMemoAudioManager.formatSeconds(recorderState.elapsedSeconds),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )

                        Button(
                            onClick = onStopSaveVoiceMemo,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("voice_memo_stop_save_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save")
                        }
                    }
                }
            }

            // Voice Controls Row: Speech-to-Text + Record Voice Memo
            if (!isRecordingThisDay) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onDictateToDiary,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("diary_dictate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dictate Text", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = onStartVoiceMemo,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("diary_record_voice_memo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Voice Memo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Saved Voice Memos List
            if (voiceMemos.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    voiceMemos.forEach { memo ->
                        VoiceMemoRow(
                            memo = memo,
                            playbackState = playbackState,
                            readOnly = false,
                            onTogglePlay = { onTogglePlayVoiceMemo(memo) },
                            onDelete = { onDeleteVoiceMemo(memo) }
                        )
                    }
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

@Composable
fun DashboardDiaryReadOnlyCard(
    entry: DailyEntry,
    isToday: Boolean,
    playbackState: VoicePlaybackState,
    onTogglePlayVoiceMemo: (VoiceMemoItem) -> Unit,
    onOpenInJournal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(entry.dateKey) { mutableStateOf(false) }
    val accentColor = MaterialTheme.colorScheme.tertiary
    val hasInk = entry.inkStrokesJson.isNotBlank() && entry.inkStrokesJson != "[]"
    val isLongText = entry.diaryText.length > 220 || entry.diaryText.count { it == '\n' } >= 4

    val customBg = remember(entry.diaryBgColorHex) { parseHexColorOrNull(entry.diaryBgColorHex) }
    val cardBg = customBg ?: MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.34f)
    val isDarkPaper = customBg != null && isDarkBackgroundColor(customBg)
    val customInk = remember(entry.diaryTextColorHex) { parseHexColorOrNull(entry.diaryTextColorHex) }
    val effectiveInk = customInk ?: if (isDarkPaper) androidx.compose.ui.graphics.Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface
    val subtleColor = if (isDarkPaper) androidx.compose.ui.graphics.Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = if (isDarkPaper) 0.55f else 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_diary_readonly_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isToday) "TODAY'S DIARY" else "DIARY • ${DateUtils.formatShortDate(entry.dateKey).uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Read-only",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                TextButton(
                    onClick = { onOpenInJournal(entry.dateKey) },
                    modifier = Modifier.testTag("dashboard_diary_open_journal")
                ) {
                    Text("Journal")
                }
            }

            // Title (if present)
            if (entry.diaryTitle.isNotBlank()) {
                Text(
                    text = entry.diaryTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = effectiveInk
                )
            }

            // Read-only body text
            if (entry.diaryText.isNotBlank()) {
                Text(
                    text = entry.diaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = effectiveInk.copy(alpha = 0.92f),
                    maxLines = if (expanded) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis
                )

                if (isLongText) {
                    Text(
                        text = if (expanded) "Show less" else "Read full entry",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { expanded = !expanded }
                            .padding(vertical = 4.dp)
                            .testTag("dashboard_diary_toggle_expand")
                    )
                }
            }

            // Voice memos (playable right from Dashboard view-only card)
            if (entry.voiceMemos.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    entry.voiceMemos.forEach { memo ->
                        VoiceMemoRow(
                            memo = memo,
                            playbackState = playbackState,
                            readOnly = true,
                            onTogglePlay = { onTogglePlayVoiceMemo(memo) },
                            onDelete = {}
                        )
                    }
                }
            }

            // Subtle S-Pen sketch indicator
            if (hasInk) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Draw,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Includes handwritten S-Pen ink sketch",
                        style = MaterialTheme.typography.labelSmall,
                        color = subtleColor
                    )
                }
            }
        }
    }
}

@Composable
fun VoiceMemoRow(
    memo: VoiceMemoItem,
    playbackState: VoicePlaybackState,
    readOnly: Boolean,
    onTogglePlay: () -> Unit,
    onDelete: () -> Unit
) {
    val isThisPlaying = playbackState.playingMemoId == memo.id && playbackState.isPlaying
    val progress = if (isThisPlaying && playbackState.durationMs > 0) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isThisPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_memo_row_${memo.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("voice_memo_play_${memo.id}")
            ) {
                Icon(
                    imageVector = if (isThisPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isThisPlaying) "Stop voice memo" else "Play voice memo",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = memo.title.ifBlank { "Voice memo" },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isThisPlaying) {
                            "${VoiceMemoAudioManager.formatSeconds(playbackState.positionMs / 1000)} / ${VoiceMemoAudioManager.formatSeconds(memo.durationSeconds)}"
                        } else {
                            VoiceMemoAudioManager.formatSeconds(memo.durationSeconds)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LinearProgressIndicator(
                    progress = { if (isThisPlaying) progress else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                )
            }

            if (!readOnly) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("voice_memo_delete_${memo.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete voice memo",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveWaveformBars(
    amplitude: Float,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.error
    Canvas(modifier = modifier) {
        val barCount = 14
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2.dp.toPx())
        for (i in 0 until barCount) {
            val waveFactor = when (i % 4) {
                0 -> 0.45f
                1 -> 0.85f
                2 -> 1.0f
                else -> 0.6f
            }
            val barHeight = (size.height * (0.22f + amplitude * 0.78f * waveFactor)).coerceIn(4.dp.toPx(), size.height)
            val left = i * (barWidth + gap)
            val top = (size.height - barHeight) / 2f
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneScreenTimeSyncCard(
    dateKey: String,
    screenTimeSummary: ScreenTimeSummary,
    onRequestUsageAccess: () -> Unit,
    onSyncScreenTimeFromPhone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = activityPaletteFor("screen")
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.container,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("phone_screen_time_sync_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Phone Usage Sync",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (screenTimeSummary.hasPermission) {
                                "Usage Access granted • Reads Android screen time"
                            } else {
                                "Allow Android Usage Access to auto-fetch screen time"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!screenTimeSummary.hasPermission) {
                FilledTonalButton(
                    onClick = onRequestUsageAccess,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("allow_screen_time_access_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Allow Usage Access in Settings")
                }
            } else {
                FilledTonalButton(
                    onClick = onSyncScreenTimeFromPhone,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sync_screen_time_from_phone_button")
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Fetch ${DateUtils.formatShortDate(dateKey)} Screen Time")
                }

                if (screenTimeSummary.dateKey == dateKey && screenTimeSummary.topApps.isNotEmpty()) {
                    HorizontalDivider(color = palette.border)
                    Text(
                        text = "TOP APPS ON ${DateUtils.formatShortDate(dateKey).uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                    val maxAppMin = screenTimeSummary.topApps.maxOf { it.minutes }.coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        screenTimeSummary.topApps.forEach { app ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatDurationMinutes(app.minutes),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = palette.accent
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (app.minutes.toFloat() / maxAppMin.toFloat()).coerceIn(0.08f, 1f) },
                                    color = palette.accent,
                                    trackColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
