package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.HabitItem
import com.example.data.UserProfile
import com.example.data.challenges.PersonalChallengesState
import com.example.data.languages.DailyLanguagesState
import com.example.data.social.FriendCircleCalculator
import com.example.data.social.FriendCircleState
import com.example.data.social.FriendDashboardSnapshot
import com.example.data.social.FriendShareCodeCodec
import com.example.data.social.FriendSharePrivacy
import com.example.data.social.QrCodeBitmapGenerator
import com.example.data.social.RankingMetric
import com.example.ui.components.SmartCameraScannerDialog
import com.example.ui.components.SmartScannerMode
import java.util.Locale

private val AvatarEmojiOptions = listOf("🌿", "🌻", "🦊", "🌊", "🏔️", "✨", "📚", "🏃", "🧘", "☕")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendCircleScreen(
    todayKey: String,
    profile: UserProfile,
    entries: List<DailyEntry>,
    habits: List<HabitItem>,
    challenges: PersonalChallengesState,
    languages: DailyLanguagesState,
    state: FriendCircleState,
    onUpdateMyProfile: (displayName: String, emoji: String, tagline: String, privacy: FriendSharePrivacy) -> Unit,
    onUpsertFriend: (FriendDashboardSnapshot) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedMetric by remember { mutableStateOf(RankingMetric.LIFE_SCORE) }
    var showQrScanner by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var inspectingSnapshot by remember { mutableStateOf<FriendDashboardSnapshot?>(null) }

    val mySnapshot = remember(state, todayKey, profile, entries, habits, challenges, languages) {
        FriendCircleCalculator.buildMySnapshot(
            state = state,
            todayKey = todayKey,
            profile = profile,
            entries = entries,
            habits = habits,
            challenges = challenges,
            languages = languages
        )
    }

    val shareCode = remember(mySnapshot) { FriendShareCodeCodec.encodeSnapshot(mySnapshot) }
    val qrBitmap = remember(shareCode) { QrCodeBitmapGenerator.generate(shareCode, 540) }
    val rankedMembers = remember(mySnapshot, state.friends, selectedMetric) {
        FriendCircleCalculator.rankCircle(mySnapshot, state.friends, selectedMetric)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Friend Circle & Rankings", fontWeight = FontWeight.SemiBold)
                        Text(
                            "${state.friends.size} friend${if (state.friends.size == 1) "" else "s"} connected via snapshots",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("friends_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showQrScanner = true },
                        modifier = Modifier.testTag("friends_scan_qr_top_button")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan friend QR code")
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
                    text = { Text("Rankings") },
                    modifier = Modifier.testTag("friends_tab_rankings")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Dashboards (${state.friends.size})") },
                    modifier = Modifier.testTag("friends_tab_dashboards")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Share Mine") },
                    modifier = Modifier.testTag("friends_tab_share")
                )
            }

            when (selectedTab) {
                0 -> RankingsTab(
                    selectedMetric = selectedMetric,
                    onSelectMetric = { selectedMetric = it },
                    rankedMembers = rankedMembers,
                    hasFriends = state.friends.isNotEmpty(),
                    onInspectMember = { inspectingSnapshot = it },
                    onScanFriendQr = { showQrScanner = true },
                    onPasteCode = { showPasteDialog = true },
                    onGoToShare = { selectedTab = 2 }
                )

                1 -> FriendDashboardsTab(
                    friends = state.friends,
                    onInspect = { inspectingSnapshot = it },
                    onRemove = onRemoveFriend,
                    onScanFriendQr = { showQrScanner = true },
                    onPasteCode = { showPasteDialog = true }
                )

                else -> ShareMyDashboardTab(
                    state = state,
                    mySnapshot = mySnapshot,
                    shareCode = shareCode,
                    qrBitmap = qrBitmap,
                    onUpdateMyProfile = onUpdateMyProfile,
                    onCopyCode = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Dayleaf Dashboard Snapshot", shareCode))
                        onNotify("Dashboard snapshot code copied!")
                    },
                    onShareCode = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Check out my Dayleaf dashboard snapshot! Paste or scan this code inside Dayleaf → Friend Circle:\n\n$shareCode"
                            )
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Dayleaf Dashboard"))
                    }
                )
            }
        }
    }

    if (showQrScanner) {
        SmartCameraScannerDialog(
            mode = SmartScannerMode.FRIEND_QR,
            onDismiss = { showQrScanner = false },
            onBarcodeDetected = { raw ->
                showQrScanner = false
                val decoded = FriendShareCodeCodec.decodeSnapshot(raw)
                if (decoded != null) {
                    onUpsertFriend(decoded)
                    onNotify("Updated ${decoded.displayName}'s dashboard in your circle!")
                } else {
                    onNotify("That QR/code isn't a valid Dayleaf snapshot.")
                }
            }
        )
    }

    if (showPasteDialog) {
        var codeText by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Import Friend Dashboard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste the DAYLEAF1:... snapshot code your friend shared with you to view their dashboard and add them to your rankings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = codeText,
                        onValueChange = {
                            codeText = it
                            errorMsg = null
                        },
                        label = { Text("Friend share code") },
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paste_friend_code_input")
                    )
                    errorMsg?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = codeText.trim().isNotEmpty(),
                    onClick = {
                        val decoded = FriendShareCodeCodec.decodeSnapshot(codeText.trim())
                        if (decoded != null) {
                            onUpsertFriend(decoded)
                            onNotify("Added ${decoded.displayName} to your Friend Circle!")
                            showPasteDialog = false
                        } else {
                            errorMsg = "Couldn't read a valid Dayleaf snapshot code. Ask your friend to copy it again."
                        }
                    },
                    modifier = Modifier.testTag("confirm_paste_friend_code_button")
                ) {
                    Text("Add / Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") }
            }
        )
    }

    val inspected = inspectingSnapshot
    if (inspected != null) {
        FriendDashboardDetailDialog(
            snapshot = inspected,
            isMe = inspected.friendId == mySnapshot.friendId,
            onDismiss = { inspectingSnapshot = null }
        )
    }
}

@Composable
private fun OfflineSyncNoticeBanner() {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                "Private Snapshot Mode: Rankings update whenever you or friends share/scan a fresh Dayleaf QR or code. Automatic live cloud syncing requires Firebase.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun RankingsTab(
    selectedMetric: RankingMetric,
    onSelectMetric: (RankingMetric) -> Unit,
    rankedMembers: List<com.example.data.social.RankedCircleMember>,
    hasFriends: Boolean,
    onInspectMember: (FriendDashboardSnapshot) -> Unit,
    onScanFriendQr: () -> Unit,
    onPasteCode: () -> Unit,
    onGoToShare: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item { OfflineSyncNoticeBanner() }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RankingMetric.entries) { metric ->
                    FilterChip(
                        selected = selectedMetric == metric,
                        onClick = { onSelectMetric(metric) },
                        label = { Text(metric.label) },
                        modifier = Modifier.testTag("rank_metric_${metric.name.lowercase()}")
                    )
                }
            }
        }

        items(rankedMembers, key = { "${it.snapshot.friendId}_${it.isMe}" }) { member ->
            val medal = when {
                member.numericScore == null -> "—"
                member.rank == 1 -> "🥇"
                member.rank == 2 -> "🥈"
                member.rank == 3 -> "🥉"
                else -> "#${member.rank}"
            }
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (member.isMe) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ),
                onClick = { onInspectMember(member.snapshot) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        medal,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(34.dp),
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(member.snapshot.avatarEmoji, fontSize = 22.sp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (member.isMe) "${member.snapshot.displayName} (You)" else member.snapshot.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Updated ${DateUtils.formatShortDate(member.snapshot.updatedDateKey)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = member.formattedValue,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = if (member.numericScore != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!hasFriends) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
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
                            "Start Your Friendly Leaderboard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Share your Dayleaf QR card or code with friends, then scan or paste theirs to view dashboards side-by-side and compare streaks & scores.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onScanFriendQr) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan QR")
                            }
                            FilledTonalButton(onClick = onPasteCode) {
                                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Paste Code")
                            }
                        }
                        TextButton(onClick = onGoToShare) {
                            Text("Show My Shareable QR Card")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(48.dp)) }
    }
}

@Composable
private fun FriendDashboardsTab(
    friends: List<FriendDashboardSnapshot>,
    onInspect: (FriendDashboardSnapshot) -> Unit,
    onRemove: (String) -> Unit,
    onScanFriendQr: () -> Unit,
    onPasteCode: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onScanFriendQr,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("friends_scan_qr_button")
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan QR")
                }
                OutlinedButton(
                    onClick = onPasteCode,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("friends_paste_code_button")
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paste Code")
                }
            }
        }

        if (friends.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text("No friends added yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Scan a friend's Dayleaf QR card or paste their shared code to inspect their wellness dashboard here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(friends, key = { it.friendId }) { friend ->
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    onClick = { onInspect(friend) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(friend.avatarEmoji, fontSize = 26.sp)
                                Column {
                                    Text(friend.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        friend.tagline.ifBlank { "Snapshot from ${DateUtils.formatShortDate(friend.updatedDateKey)}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onRemove(friend.friendId) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove friend")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniStat("Score", friend.lifeScore?.let { "$it" } ?: "—")
                            MiniStat("Habits", friend.habitCompletionPct?.let { "$it%" } ?: "—")
                            MiniStat("Streak", friend.activeStreakDays?.let { "${it}d" } ?: "—")
                            MiniStat("Steps", friend.avgDailySteps?.let { String.format(Locale.US, "%,d", it) } ?: "—")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareMyDashboardTab(
    state: FriendCircleState,
    mySnapshot: FriendDashboardSnapshot,
    shareCode: String,
    qrBitmap: android.graphics.Bitmap?,
    onUpdateMyProfile: (String, String, String, FriendSharePrivacy) -> Unit,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit
) {
    var displayName by remember(state.myDisplayName, mySnapshot.displayName) {
        mutableStateOf(state.myDisplayName.ifBlank { mySnapshot.displayName })
    }
    var emoji by remember(state.myAvatarEmoji) { mutableStateOf(state.myAvatarEmoji.ifBlank { "🌿" }) }
    var tagline by remember(state.myTagline) { mutableStateOf(state.myTagline) }
    var privacy by remember(state.privacy) { mutableStateOf(state.privacy) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "${mySnapshot.avatarEmoji} ${mySnapshot.displayName}'s Card",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (qrBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Your shareable Dayleaf dashboard QR code",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Text(
                        "Friends can scan this QR code or paste your snapshot code. Diary entries, photos, and financial details are never shared.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onShareCode,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_my_dashboard_code_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Code")
                        }
                        OutlinedButton(
                            onClick = onCopyCode,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_my_dashboard_code_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Card Profile & Privacy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = {
                            displayName = it
                            onUpdateMyProfile(it, emoji, tagline, privacy)
                        },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tagline,
                        onValueChange = {
                            tagline = it
                            onUpdateMyProfile(displayName, emoji, it, privacy)
                        },
                        label = { Text("Short Status / Motto (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AvatarEmojiOptions) { itemEmoji ->
                            FilterChip(
                                selected = emoji == itemEmoji,
                                onClick = {
                                    emoji = itemEmoji
                                    onUpdateMyProfile(displayName, itemEmoji, tagline, privacy)
                                },
                                label = { Text(itemEmoji, fontSize = 18.sp) }
                            )
                        }
                    }

                    PrivacySwitchRow("Share Life Score", privacy.shareLifeScore) { checked ->
                        privacy = privacy.copy(shareLifeScore = checked)
                        onUpdateMyProfile(displayName, emoji, tagline, privacy)
                    }
                    PrivacySwitchRow("Share Habit Consistency %", privacy.shareHabitsPct) { checked ->
                        privacy = privacy.copy(shareHabitsPct = checked)
                        onUpdateMyProfile(displayName, emoji, tagline, privacy)
                    }
                    PrivacySwitchRow("Share Active Logging Streak", privacy.shareStreak) { checked ->
                        privacy = privacy.copy(shareStreak = checked)
                        onUpdateMyProfile(displayName, emoji, tagline, privacy)
                    }
                    PrivacySwitchRow("Share 7-Day Avg Steps", privacy.shareSteps) { checked ->
                        privacy = privacy.copy(shareSteps = checked)
                        onUpdateMyProfile(displayName, emoji, tagline, privacy)
                    }
                    PrivacySwitchRow("Share 7-Day Avg Sleep", privacy.shareSleep) { checked ->
                        privacy = privacy.copy(shareSleep = checked)
                        onUpdateMyProfile(displayName, emoji, tagline, privacy)
                    }
                    PrivacySwitchRow("Share Completed Challenges", privacy.shareChallenges) { checked ->
                        privacy = privacy.copy(shareChallenges = checked)
                        onUpdateMyProfile(displayName, emoji, tagline, privacy)
                    }
                    PrivacySwitchRow("Share Language Streak", privacy.shareLanguageStreak) { checked ->
                        privacy = privacy.copy(shareLanguageStreak = checked)
                        onUpdateMyProfile(displayName, emoji, tagline, privacy)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(48.dp)) }
    }
}

@Composable
private fun PrivacySwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FriendDashboardDetailDialog(
    snapshot: FriendDashboardSnapshot,
    isMe: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(snapshot.avatarEmoji, fontSize = 26.sp)
                Column {
                    Text(if (isMe) "${snapshot.displayName} (You)" else snapshot.displayName)
                    Text(
                        "Snapshot • ${DateUtils.formatShortDate(snapshot.updatedDateKey)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (snapshot.tagline.isNotBlank()) {
                    Text("\"${snapshot.tagline}\"", style = MaterialTheme.typography.bodyMedium)
                }
                DetailMetricRow("Life Score", snapshot.lifeScore?.let { "$it / 100" } ?: "Private")
                DetailMetricRow("7-Day Habits", snapshot.habitCompletionPct?.let { "$it%" } ?: "Private")
                DetailMetricRow("Active Streak", snapshot.activeStreakDays?.let { "$it days" } ?: "Private")
                DetailMetricRow("Avg Daily Steps", snapshot.avgDailySteps?.let { String.format(Locale.US, "%,d", it) } ?: "Private")
                DetailMetricRow("Avg Sleep", snapshot.avgSleepHours?.let { String.format(Locale.US, "%.1f hrs", it) } ?: "Private")
                DetailMetricRow("Challenges Completed", snapshot.challengesCompleted?.let { "$it" } ?: "Private")
                DetailMetricRow("Language Streak", snapshot.languageStreakDays?.let { "$it days" } ?: "Private")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun DetailMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
