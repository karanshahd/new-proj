package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.LocalMemoryPhotoImage
import com.example.data.UserProfile
import com.example.ui.components.formatCurrency
import com.example.ui.components.moodColorFor
import com.example.ui.components.moodLabelFor
import com.example.ui.theme.JetBrainsMonoFontFamily

private enum class ArchiveViewMode { CALENDAR, GALLERY }

@Composable
fun CalendarArchiveScreen(
    entries: List<DailyEntry>,
    profile: UserProfile,
    onOpenDateInJournal: (String) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val todayKey = remember { DateUtils.todayKey() }
    val (initYear, initMonth) = remember { DateUtils.yearMonthOf(todayKey) }
    var displayYear by remember { mutableIntStateOf(initYear) }
    var displayMonth by remember { mutableIntStateOf(initMonth) }
    var focusedDateKey by remember { mutableStateOf(todayKey) }
    var pendingDeleteDateKey by remember { mutableStateOf<String?>(null) }
    var viewMode by remember { mutableStateOf(ArchiveViewMode.CALENDAR) }
    var lightboxEntry by remember { mutableStateOf<DailyEntry?>(null) }

    val entriesByDate = remember(entries) { entries.associateBy { it.dateKey } }
    val monthCells = remember(displayYear, displayMonth) {
        DateUtils.buildMonthCells(displayYear, displayMonth)
    }
    val focusedEntry = entriesByDate[focusedDateKey]
    val loggedEntries = remember(entries) { entries.filter { it.hasAnyContent() } }
    val photoEntries = remember(entries) {
        entries.filter { it.hasPhoto }.sortedByDescending { it.dateKey }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "archive_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text(
                            text = "ARCHIVE & MEMORIES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Your days at a glance",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // Calendar | Photo Gallery Segmented Switch
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ArchiveModeChip(
                                selected = viewMode == ArchiveViewMode.CALENDAR,
                                icon = Icons.Rounded.CalendarMonth,
                                label = "Calendar",
                                onClick = { viewMode = ArchiveViewMode.CALENDAR },
                                testTag = "archive_mode_calendar",
                                modifier = Modifier.weight(1f)
                            )
                            ArchiveModeChip(
                                selected = viewMode == ArchiveViewMode.GALLERY,
                                icon = Icons.Rounded.PhotoLibrary,
                                label = "Photos (${photoEntries.size})",
                                onClick = { viewMode = ArchiveViewMode.GALLERY },
                                testTag = "archive_mode_gallery",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (viewMode == ArchiveViewMode.GALLERY) {
                if (photoEntries.isEmpty()) {
                    item(key = "empty_photo_gallery") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "No photo memories yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tap the Photo Memory tile on any Journal page to attach a photo of the day and build your visual timeline.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { onOpenDateInJournal(todayKey) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Add Today's Photo")
                                }
                            }
                        }
                    }
                } else {
                    items(photoEntries.chunked(2), key = { row -> row.joinToString("_") { it.dateKey } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { entry ->
                                PhotoMemoryGalleryCard(
                                    entry = entry,
                                    onClick = { lightboxEntry = entry },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                // Monthly Calendar Heatmap Card
                item(key = "calendar_card") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (displayMonth == 0) {
                                            displayMonth = 11
                                            displayYear--
                                        } else {
                                            displayMonth--
                                        }
                                    },
                                    modifier = Modifier.testTag("calendar_prev_month")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous month")
                                }
                                Text(
                                    text = DateUtils.formatMonthYear(displayYear, displayMonth),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                IconButton(
                                    onClick = {
                                        if (displayMonth == 11) {
                                            displayMonth = 0
                                            displayYear++
                                        } else {
                                            displayMonth++
                                        }
                                    },
                                    modifier = Modifier.testTag("calendar_next_month")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next month")
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(modifier = Modifier.fillMaxWidth()) {
                                listOf("S", "M", "T", "W", "T", "F", "S").forEach { dow ->
                                    Text(
                                        text = dow,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            monthCells.chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    week.forEach { dateKey ->
                                        if (dateKey == null) {
                                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                        } else {
                                            val entry = entriesByDate[dateKey]
                                            val isSelected = dateKey == focusedDateKey
                                            val isToday = dateKey == todayKey
                                            val isFuture = DateUtils.isFutureDate(dateKey)
                                            val hasMood = (entry?.moodScore ?: 0L) > 0L
                                            val hasAny = entry?.hasAnyContent() == true
                                            val hasPhoto = entry?.hasPhoto == true

                                            val cellBg = when {
                                                hasMood -> moodColorFor(entry!!.moodScore).copy(alpha = 0.22f)
                                                hasAny -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                else -> MaterialTheme.colorScheme.surface
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(cellBg)
                                                    .border(
                                                        width = if (isSelected) 2.dp else if (isToday) 1.dp else 0.dp,
                                                        color = when {
                                                            isSelected -> MaterialTheme.colorScheme.primary
                                                            isToday -> MaterialTheme.colorScheme.secondary
                                                            else -> MaterialTheme.colorScheme.outlineVariant
                                                        },
                                                        shape = RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable(enabled = !isFuture) {
                                                        focusedDateKey = dateKey
                                                    }
                                                    .testTag("calendar_day_$dateKey"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = DateUtils.dayNumberOf(dateKey),
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                                        ),
                                                        color = if (isFuture) {
                                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                    if (hasMood || hasAny || hasPhoto) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            if (hasMood) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(6.dp)
                                                                        .clip(CircleShape)
                                                                        .background(moodColorFor(entry!!.moodScore))
                                                                )
                                                            } else if (hasAny) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(MaterialTheme.colorScheme.primary)
                                                                )
                                                            }
                                                            if (hasPhoto) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(MaterialTheme.colorScheme.tertiary)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Focused Day Preview Card
                item(key = "focused_day_preview") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = DateUtils.formatFullDate(focusedDateKey),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = if (focusedEntry != null && focusedEntry.hasAnyContent()) {
                                            "${focusedEntry.loggedPromptCount()} prompts logged • Mood: ${moodLabelFor(focusedEntry.moodScore)}"
                                        } else {
                                            "No journal page written for this day yet."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (focusedEntry != null) {
                                    IconButton(
                                        onClick = { pendingDeleteDateKey = focusedDateKey },
                                        modifier = Modifier.testTag("delete_focused_entry")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Clear entry for $focusedDateKey",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            if (focusedEntry != null && focusedEntry.hasAnyContent()) {
                                if (focusedEntry.hasPhoto) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    LocalMemoryPhotoImage(
                                        relativePath = focusedEntry.photoPath,
                                        contentDescription = focusedEntry.photoCaption.ifBlank { "Photo memory for $focusedDateKey" },
                                        thumbnail = true,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { lightboxEntry = focusedEntry }
                                    )
                                    if (focusedEntry.photoCaption.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = focusedEntry.photoCaption,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                EntryCompactMetricsRow(focusedEntry, profile.currencySymbol)
                                if (focusedEntry.journalText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = focusedEntry.journalText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = { onOpenDateInJournal(focusedDateKey) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_selected_date_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (focusedEntry != null) "Open & Edit Page" else "Start Page for This Day")
                            }
                        }
                    }
                }

                // Recent Entries Timeline
                item(key = "timeline_header") {
                    Text(
                        text = "Recent Journal Pages (${loggedEntries.size})",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (loggedEntries.isEmpty()) {
                    item(key = "empty_timeline") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_reflection_1797934230344),
                                    contentDescription = "Open paper journal and teacup illustration",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(18.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Your journal archive begins today",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Log your mood, sleep, habits, or a short reflection on the Journal tab and every day will appear here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(loggedEntries.take(20), key = { it.dateKey }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDateInJournal(entry.dateKey) }
                                .testTag("timeline_entry_${entry.dateKey}")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = DateUtils.formatFullDate(entry.dateKey),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        if (entry.moodScore > 0L) {
                                            Surface(
                                                shape = CircleShape,
                                                color = moodColorFor(entry.moodScore).copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = moodLabelFor(entry.moodScore),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = moodColorFor(entry.moodScore),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    EntryCompactMetricsRow(entry, profile.currencySymbol)
                                    val preview = entry.highlightText.ifBlank {
                                        entry.photoCaption.ifBlank {
                                            entry.journalText.ifBlank { entry.gratitudeText }
                                        }
                                    }
                                    if (preview.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = preview,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (entry.hasPhoto) {
                                    LocalMemoryPhotoImage(
                                        relativePath = entry.photoPath,
                                        contentDescription = "Photo memory thumbnail",
                                        thumbnail = true,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Full-screen Photo Lightbox Dialog
    val previewPhotoEntry = lightboxEntry
    if (previewPhotoEntry != null) {
        Dialog(
            onDismissRequest = { lightboxEntry = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DateUtils.formatFullDate(previewPhotoEntry.dateKey),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (previewPhotoEntry.moodScore > 0L) {
                                Text(
                                    text = "Mood: ${moodLabelFor(previewPhotoEntry.moodScore)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = moodColorFor(previewPhotoEntry.moodScore)
                                )
                            }
                        }
                        IconButton(onClick = { lightboxEntry = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close photo preview")
                        }
                    }
                    LocalMemoryPhotoImage(
                        relativePath = previewPhotoEntry.photoPath,
                        contentDescription = previewPhotoEntry.photoCaption.ifBlank { "Photo memory" },
                        thumbnail = false,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                    if (previewPhotoEntry.photoCaption.isNotBlank()) {
                        Text(
                            text = previewPhotoEntry.photoCaption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = {
                            val dk = previewPhotoEntry.dateKey
                            lightboxEntry = null
                            onOpenDateInJournal(dk)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Journal Page")
                    }
                }
            }
        }
    }

    if (pendingDeleteDateKey != null) {
        val targetDate = pendingDeleteDateKey!!
        AlertDialog(
            onDismissRequest = { pendingDeleteDateKey = null },
            title = { Text("Clear journal page?") },
            text = { Text("This removes your saved metrics and notes for ${DateUtils.formatFullDate(targetDate)}.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteEntry(targetDate)
                        pendingDeleteDateKey = null
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDateKey = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ArchiveModeChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PhotoMemoryGalleryCard(
    entry: DailyEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .aspectRatio(0.88f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("gallery_photo_${entry.dateKey}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LocalMemoryPhotoImage(
                relativePath = entry.photoPath,
                contentDescription = entry.photoCaption.ifBlank { "Memory from ${entry.dateKey}" },
                thumbnail = true,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )
            if (entry.moodScore > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(moodColorFor(entry.moodScore))
                        .border(1.5.dp, Color.White, CircleShape)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = DateUtils.formatShortDate(entry.dateKey),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (entry.photoCaption.isNotBlank()) {
                    Text(
                        text = entry.photoCaption,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryCompactMetricsRow(entry: DailyEntry, currencySymbol: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (entry.sleepHours > 0.0) {
            MiniStatBadge("Sleep", "${"%.1f".format(entry.sleepHours)}h")
        }
        if (entry.stepsCount > 0L) {
            MiniStatBadge("Steps", "%,d".format(entry.stepsCount))
        }
        if (entry.readingMinutes > 0L) {
            MiniStatBadge("Read", "${entry.readingMinutes}m")
        }
        if (entry.totalSpending > 0.0) {
            MiniStatBadge("Spent", formatCurrency(entry.totalSpending, currencySymbol))
        }
        if (entry.completedHabitIds.isNotEmpty()) {
            MiniStatBadge("Habits", "${entry.completedHabitIds.size}")
        }
    }
}

@Composable
private fun MiniStatBadge(label: String, value: String) {
    Column {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
