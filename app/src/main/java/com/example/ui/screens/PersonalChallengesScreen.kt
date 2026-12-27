package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.challenges.ChallengeCategory
import com.example.data.challenges.ChallengeShareCardRenderer
import com.example.data.challenges.ChallengeStatus
import com.example.data.challenges.ChallengeTemplate
import com.example.data.challenges.ChallengeTemplates
import com.example.data.challenges.PersonalChallenge
import com.example.data.challenges.PersonalChallengesState
import com.example.data.scrapbook.ScrapbookAssetHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalChallengesScreen(
    todayKey: String,
    state: PersonalChallengesState,
    onCreateChallenge: (PersonalChallenge) -> Unit,
    onToggleCheckIn: (challengeId: String, dateKey: String) -> Unit,
    onUpdateStatus: (challengeId: String, status: ChallengeStatus) -> Unit,
    onDeleteChallenge: (challengeId: String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var prefillTemplate by remember { mutableStateOf<ChallengeTemplate?>(null) }

    val activeList = remember(state.challenges) {
        state.challenges.filter { it.status == ChallengeStatus.ACTIVE || it.status == ChallengeStatus.PAUSED }
    }
    val completedList = remember(state.challenges) {
        state.challenges.filter { it.status == ChallengeStatus.COMPLETED || it.status == ChallengeStatus.ABANDONED }
    }
    val badges = remember(state.challenges) { state.earnedBadges() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Personal Challenges", fontWeight = FontWeight.SemiBold)
                        Text(
                            "${state.activeChallenges().size} active • Best streak ${state.longestStreakRecord()}d",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("challenges_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            prefillTemplate = null
                            showCreateDialog = true
                        },
                        modifier = Modifier.testTag("create_challenge_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Create personal challenge")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Active (${activeList.size})") },
                    modifier = Modifier.testTag("challenges_tab_active")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Templates") },
                    modifier = Modifier.testTag("challenges_tab_templates")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Completed (${completedList.size})") },
                    modifier = Modifier.testTag("challenges_tab_completed")
                )
            }

            when (selectedTab) {
                0 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (badges.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Milestones & Badges", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(badges, key = { it.id }) { badge ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Column {
                                                    Text(badge.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                                    Text(badge.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (activeList.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        "Start a Gentle Challenge",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "Pick a 7, 14, 21, or 30-day focus. Missing a day never resets your overall progress — simply pick back up tomorrow.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(onClick = { selectedTab = 1 }) { Text("Browse Templates") }
                                        OutlinedButton(onClick = { prefillTemplate = null; showCreateDialog = true }) {
                                            Text("Custom")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(activeList, key = { it.id }) { challenge ->
                            ChallengeCard(
                                challenge = challenge,
                                todayKey = todayKey,
                                onToggleToday = { onToggleCheckIn(challenge.id, todayKey) },
                                onTogglePause = {
                                    val next = if (challenge.status == ChallengeStatus.PAUSED) ChallengeStatus.ACTIVE
                                    else ChallengeStatus.PAUSED
                                    onUpdateStatus(challenge.id, next)
                                },
                                onArchive = { onUpdateStatus(challenge.id, ChallengeStatus.ABANDONED) },
                                onShareCard = {
                                    scope.launch {
                                        val file = ChallengeShareCardRenderer.renderPng(context, challenge)
                                        if (file != null) {
                                            ScrapbookAssetHelper.shareFile(context, file, "image/png", "Share Challenge Milestone")
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                1 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(ChallengeTemplates.presets, key = { it.id }) { tpl ->
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            "${tpl.category.label} • ${tpl.durationDays} days",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            prefillTemplate = tpl
                                            showCreateDialog = true
                                        },
                                        modifier = Modifier.testTag("use_template_${tpl.id}")
                                    ) {
                                        Text("Start")
                                    }
                                }
                                Text(tpl.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "Daily focus: ${tpl.dailyCriteria}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (completedList.isEmpty()) {
                        item {
                            Text(
                                "Completed and archived challenges will appear here with shareable milestone cards.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        items(completedList, key = { it.id }) { challenge ->
                            ChallengeCard(
                                challenge = challenge,
                                todayKey = todayKey,
                                onToggleToday = {},
                                onTogglePause = { onUpdateStatus(challenge.id, ChallengeStatus.ACTIVE) },
                                onArchive = { onDeleteChallenge(challenge.id) },
                                onShareCard = {
                                    scope.launch {
                                        val file = ChallengeShareCardRenderer.renderPng(context, challenge)
                                        if (file != null) {
                                            ScrapbookAssetHelper.shareFile(context, file, "image/png", "Share Challenge Card")
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateChallengeDialog(
            template = prefillTemplate,
            todayKey = todayKey,
            onDismiss = { showCreateDialog = false },
            onCreate = { created ->
                onCreateChallenge(created)
                showCreateDialog = false
                selectedTab = 0
            }
        )
    }
}

@Composable
private fun ChallengeCard(
    challenge: PersonalChallenge,
    todayKey: String,
    onToggleToday: () -> Unit,
    onTogglePause: () -> Unit,
    onArchive: () -> Unit,
    onShareCard: () -> Unit
) {
    val doneToday = challenge.completedDateKeys.contains(todayKey)
    val streak = challenge.currentStreak(todayKey)
    val isFinished = challenge.status == ChallengeStatus.COMPLETED || challenge.status == ChallengeStatus.ABANDONED

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            challenge.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (challenge.status == ChallengeStatus.PAUSED) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text("Paused", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("${streak}d streak", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
                }
            }

            Text(challenge.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (challenge.dailyCriteria.isNotBlank()) {
                Text(
                    challenge.dailyCriteria,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${challenge.completedDaysCount} / ${challenge.durationDays} days",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${challenge.remainingDays} remaining • Best ${challenge.bestStreak()}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { challenge.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isFinished && challenge.status == ChallengeStatus.ACTIVE) {
                    Button(
                        onClick = onToggleToday,
                        modifier = Modifier.testTag("challenge_checkin_${challenge.id}")
                    ) {
                        Icon(
                            if (doneToday) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (doneToday) "Done Today" else "Check In Today")
                    }
                } else {
                    OutlinedButton(onClick = onTogglePause) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Resume")
                    }
                }

                Row {
                    if (challenge.status == ChallengeStatus.ACTIVE) {
                        IconButton(onClick = onTogglePause) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause challenge")
                        }
                    }
                    IconButton(onClick = onShareCard) {
                        Icon(Icons.Default.Share, contentDescription = "Share milestone card")
                    }
                    TextButton(onClick = onArchive) {
                        Text(if (isFinished) "Delete" else "Archive")
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateChallengeDialog(
    template: ChallengeTemplate?,
    todayKey: String,
    onDismiss: () -> Unit,
    onCreate: (PersonalChallenge) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(template?.title ?: "") }
    var description by remember { mutableStateOf(template?.description ?: "") }
    var category by remember { mutableStateOf(template?.category ?: ChallengeCategory.PERSONAL_DEV) }
    var durationText by remember { mutableStateOf((template?.durationDays ?: 21).toString()) }
    var criteria by remember { mutableStateOf(template?.dailyCriteria ?: "Complete once daily") }
    var coverPath by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                coverPath = ScrapbookAssetHelper.copyPickedPhoto(context, uri)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (template != null) "Start Challenge" else "Create Personal Challenge") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Challenge title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = criteria,
                    onValueChange = { criteria = it },
                    label = { Text("Daily completion goal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 14, 21, 30).forEach { preset ->
                        FilterChip(
                            selected = durationText == preset.toString(),
                            onClick = { durationText = preset.toString() },
                            label = { Text("${preset}d") }
                        )
                    }
                }
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it },
                    label = { Text("Duration (days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ChallengeCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Text(if (coverPath == null) "Optional Cover Photo" else "Cover Photo Added")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onCreate(
                        PersonalChallenge(
                            title = title.trim(),
                            description = description.trim(),
                            category = category,
                            durationDays = durationText.toIntOrNull()?.coerceIn(3, 365) ?: 21,
                            startDateKey = todayKey,
                            dailyCriteria = criteria.trim().ifBlank { "Complete once daily" },
                            coverPhotoPath = coverPath
                        )
                    )
                },
                modifier = Modifier.testTag("confirm_create_challenge_button")
            ) {
                Text("Start Challenge")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
