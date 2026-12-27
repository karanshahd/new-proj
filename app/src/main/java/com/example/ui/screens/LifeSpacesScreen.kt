package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.FocusActivityType
import com.example.data.FocusSessionLog
import com.example.data.GoalItem
import com.example.data.HabitCategory
import com.example.data.HabitItem
import com.example.data.LifeExtensionsBundle
import com.example.data.MedicineItem
import com.example.data.PersonContactLog
import com.example.data.PersonRelationship
import com.example.data.RenewalCategory
import com.example.data.RenewalDocument
import com.example.data.RenewalUrgency
import com.example.data.TimeCapsuleLetter
import com.example.data.TripStory
import com.example.data.UserProfile
import com.example.ui.components.CalmEmptyStateCard
import com.example.ui.components.FirstUseHintBanner
import com.example.ui.components.rememberGentleHaptic
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

enum class LifeSpaceModule(val label: String) {
    FOCUS("Focus"),
    CAPSULES("Capsules"),
    PEOPLE("People"),
    TRIPS("Trips"),
    RENEWALS("Renewals"),
    ROUTINES("Routines")
}

@Composable
fun LifeSpacesScreen(
    initialModule: LifeSpaceModule = LifeSpaceModule.FOCUS,
    bundle: LifeExtensionsBundle,
    entries: List<DailyEntry>,
    profile: UserProfile,
    goals: List<GoalItem>,
    habits: List<HabitItem>,
    medicines: List<MedicineItem>,
    seenHints: Set<String>,
    gentleFeedbackEnabled: Boolean,
    onMarkHintSeen: (String) -> Unit,
    onSaveTimeCapsule: (TimeCapsuleLetter) -> Unit,
    onOpenTimeCapsule: (String) -> Unit,
    onDeleteTimeCapsule: (String) -> Unit,
    onSavePerson: (PersonContactLog) -> Unit,
    onLogHangout: (String, String) -> Unit,
    onDeletePerson: (String) -> Unit,
    onSaveTrip: (TripStory) -> Unit,
    onDeleteTrip: (String) -> Unit,
    onSaveRenewal: (RenewalDocument) -> Unit,
    onDeleteRenewal: (String) -> Unit,
    onCompleteFocusSession: (FocusActivityType, Int, String) -> Unit,
    onOpenDateInJournal: (String) -> Unit,
    onSaveGoal: (GoalItem) -> Unit,
    onToggleGoalActive: (GoalItem) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onLoadStarterGoals: () -> Unit,
    onAddHabit: (String, HabitCategory, String) -> Unit,
    onToggleHabitActive: (HabitItem) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onLoadStarterHabits: () -> Unit,
    onSaveMedicine: (MedicineItem) -> Unit,
    onToggleMedicineActive: (MedicineItem) -> Unit,
    onDeleteMedicine: (String) -> Unit,
    onLoadStarterMedicines: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var activeModule by rememberSaveable(initialModule) { mutableStateOf(initialModule) }
    val haptic = rememberGentleHaptic(gentleFeedbackEnabled)

    if (activeModule == LifeSpaceModule.ROUTINES) {
        Column(modifier = Modifier.fillMaxSize()) {
            SpacesHeaderAndTabs(
                activeModule = activeModule,
                onSelectModule = { activeModule = it },
                onOpenSettings = onOpenSettings
            )
            Box(modifier = Modifier.weight(1f)) {
                SetupRoutinesScreen(
                    goals = goals,
                    habits = habits,
                    medicines = medicines,
                    onSaveGoal = onSaveGoal,
                    onToggleGoalActive = onToggleGoalActive,
                    onDeleteGoal = onDeleteGoal,
                    onLoadStarterGoals = onLoadStarterGoals,
                    onAddHabit = onAddHabit,
                    onToggleHabitActive = onToggleHabitActive,
                    onDeleteHabit = onDeleteHabit,
                    onLoadStarterHabits = onLoadStarterHabits,
                    onSaveMedicine = onSaveMedicine,
                    onToggleMedicineActive = onToggleMedicineActive,
                    onDeleteMedicine = onDeleteMedicine,
                    onLoadStarterMedicines = onLoadStarterMedicines,
                    onOpenSettings = onOpenSettings
                )
            }
        }
        return
    }

    var showCreateCapsuleDialog by remember { mutableStateOf(false) }
    var readingCapsule by remember { mutableStateOf<TimeCapsuleLetter?>(null) }
    var showCreatePersonDialog by remember { mutableStateOf(false) }
    var showCreateTripDialog by remember { mutableStateOf(false) }
    var showCreateRenewalDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            SpacesHeaderAndTabs(
                activeModule = activeModule,
                onSelectModule = { activeModule = it },
                onOpenSettings = onOpenSettings
            )

            when (activeModule) {
                LifeSpaceModule.FOCUS -> FocusTimerModuleContent(
                    sessions = bundle.focusSessions,
                    seenHints = seenHints,
                    onMarkHintSeen = onMarkHintSeen,
                    onCompleteSession = { act, mins, note ->
                        haptic()
                        onCompleteFocusSession(act, mins, note)
                    }
                )

                LifeSpaceModule.CAPSULES -> TimeCapsulesModuleContent(
                    capsules = bundle.timeCapsules,
                    seenHints = seenHints,
                    onMarkHintSeen = onMarkHintSeen,
                    onCreateNew = { showCreateCapsuleDialog = true },
                    onOpenLetter = { letter ->
                        haptic()
                        onOpenTimeCapsule(letter.id)
                        readingCapsule = letter
                    },
                    onDeleteLetter = onDeleteTimeCapsule
                )

                LifeSpaceModule.PEOPLE -> PeopleLogModuleContent(
                    people = bundle.peopleLogs,
                    seenHints = seenHints,
                    onMarkHintSeen = onMarkHintSeen,
                    onCreateNew = { showCreatePersonDialog = true },
                    onLogHangout = { id ->
                        haptic()
                        onLogHangout(id, "")
                    },
                    onDeletePerson = onDeletePerson
                )

                LifeSpaceModule.TRIPS -> TripModeModuleContent(
                    trips = bundle.trips,
                    entries = entries,
                    currencySymbol = profile.currencySymbol.ifBlank { "₹" },
                    seenHints = seenHints,
                    onMarkHintSeen = onMarkHintSeen,
                    onCreateNew = { showCreateTripDialog = true },
                    onOpenDateInJournal = onOpenDateInJournal,
                    onDeleteTrip = onDeleteTrip
                )

                LifeSpaceModule.RENEWALS -> RenewalsModuleContent(
                    documents = bundle.renewalDocuments,
                    seenHints = seenHints,
                    onMarkHintSeen = onMarkHintSeen,
                    onCreateNew = { showCreateRenewalDialog = true },
                    onDeleteDocument = onDeleteRenewal
                )

                LifeSpaceModule.ROUTINES -> Unit
            }
        }
    }

    if (showCreateCapsuleDialog) {
        CreateTimeCapsuleDialog(
            onDismiss = { showCreateCapsuleDialog = false },
            onSave = { letter ->
                haptic()
                onSaveTimeCapsule(letter)
                showCreateCapsuleDialog = false
            }
        )
    }

    val openLetter = readingCapsule
    if (openLetter != null) {
        AlertDialog(
            onDismissRequest = { readingCapsule = null },
            icon = { Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(openLetter.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Written on ${DateUtils.formatShortDate(openLetter.createdDateKey)} • Unlocked ${DateUtils.formatShortDate(openLetter.unlockDateKey)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = openLetter.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                Button(onClick = { readingCapsule = null }) { Text("Close") }
            }
        )
    }

    if (showCreatePersonDialog) {
        CreatePersonDialog(
            onDismiss = { showCreatePersonDialog = false },
            onSave = { person ->
                haptic()
                onSavePerson(person)
                showCreatePersonDialog = false
            }
        )
    }

    if (showCreateTripDialog) {
        CreateTripDialog(
            onDismiss = { showCreateTripDialog = false },
            onSave = { trip ->
                haptic()
                onSaveTrip(trip)
                showCreateTripDialog = false
            }
        )
    }

    if (showCreateRenewalDialog) {
        CreateRenewalDialog(
            onDismiss = { showCreateRenewalDialog = false },
            onSave = { doc ->
                haptic()
                onSaveRenewal(doc)
                showCreateRenewalDialog = false
            }
        )
    }
}

@Composable
private fun SpacesHeaderAndTabs(
    activeModule: LifeSpaceModule,
    onSelectModule: (LifeSpaceModule) -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Life Spaces",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Focus, time capsules, people, trips, renewals & routines",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("spaces_open_settings")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Open Settings"
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LifeSpaceModule.entries.forEach { module ->
                val icon = when (module) {
                    LifeSpaceModule.FOCUS -> Icons.Rounded.Timer
                    LifeSpaceModule.CAPSULES -> Icons.Rounded.HourglassEmpty
                    LifeSpaceModule.PEOPLE -> Icons.Rounded.Groups
                    LifeSpaceModule.TRIPS -> Icons.Rounded.FlightTakeoff
                    LifeSpaceModule.RENEWALS -> Icons.Rounded.Description
                    LifeSpaceModule.ROUTINES -> Icons.Rounded.Tune
                }
                FilterChip(
                    selected = activeModule == module,
                    onClick = { onSelectModule(module) },
                    leadingIcon = {
                        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(module.label) },
                    modifier = Modifier.testTag("space_chip_${module.name.lowercase()}")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusTimerModuleContent(
    sessions: List<FocusSessionLog>,
    seenHints: Set<String>,
    onMarkHintSeen: (String) -> Unit,
    onCompleteSession: (FocusActivityType, Int, String) -> Unit
) {
    var selectedActivity by rememberSaveable { mutableStateOf(FocusActivityType.READING) }
    var targetMinutes by rememberSaveable { mutableIntStateOf(25) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(25 * 60) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var sessionNote by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
            if (remainingSeconds == 0) {
                isRunning = false
                onCompleteSession(selectedActivity, targetMinutes, sessionNote)
                sessionNote = ""
                remainingSeconds = targetMinutes * 60
            }
        }
    }

    val totalSec = (targetMinutes * 60).coerceAtLeast(60)
    val progress = 1f - (remainingSeconds.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    val minsPart = remainingSeconds / 60
    val secsPart = remainingSeconds % 60
    val elapsedMinutes = ((totalSec - remainingSeconds) / 60).coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FirstUseHintBanner(
                hintId = "spaces_focus_timer",
                seenHints = seenHints,
                title = "Auto-logged Focus Timer",
                body = "Time your reading, study, meditation, or deep work. Completed sessions automatically log minutes into today's journal.",
                onDismiss = onMarkHintSeen
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FocusActivityType.entries.forEach { act ->
                            FilterChip(
                                selected = selectedActivity == act,
                                onClick = {
                                    if (!isRunning) {
                                        selectedActivity = act
                                        targetMinutes = act.defaultMinutes
                                        remainingSeconds = act.defaultMinutes * 60
                                    }
                                },
                                label = { Text(act.label) },
                                modifier = Modifier.testTag("focus_act_${act.name.lowercase()}")
                            )
                        }
                    }

                    // Circular Countdown Ring
                    val ringTrack = MaterialTheme.colorScheme.surfaceContainerHigh
                    val ringFill = MaterialTheme.colorScheme.primary
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(188.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 12.dp.toPx()
                            val pad = stroke / 2f
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            drawArc(
                                color = ringTrack,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringFill,
                                startAngle = -90f,
                                sweepAngle = 360f * progress.coerceIn(0.01f, 1f),
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "%02d:%02d".format(minsPart, secsPart),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = selectedActivity.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Duration presets
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 25, 45, 60).forEach { preset ->
                            FilterChip(
                                selected = targetMinutes == preset,
                                onClick = {
                                    if (!isRunning) {
                                        targetMinutes = preset
                                        remainingSeconds = preset * 60
                                    }
                                },
                                label = { Text("${preset}m") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = sessionNote,
                        onValueChange = { sessionNote = it.take(120) },
                        label = { Text("Optional focus note (book, topic, or intention)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { isRunning = !isRunning },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("focus_timer_toggle")
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isRunning) "Pause" else "Start")
                        }
                        OutlinedButton(
                            onClick = {
                                isRunning = false
                                remainingSeconds = targetMinutes * 60
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("focus_timer_reset")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                        }
                        if (remainingSeconds < totalSec) {
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    onCompleteSession(selectedActivity, elapsedMinutes, sessionNote)
                                    sessionNote = ""
                                    remainingSeconds = targetMinutes * 60
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("focus_timer_log_now")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Log ${elapsedMinutes}m")
                            }
                        }
                    }
                }
            }
        }

        if (sessions.isNotEmpty()) {
            item {
                Text(
                    text = "Recent focus sessions (${sessions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(sessions.take(15), key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${log.resolvedActivity.label} • ${log.durationMinutes} min",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            val sub = buildString {
                                append(DateUtils.formatShortDate(log.dateKey))
                                if (log.note.isNotBlank()) append(" · ${log.note}")
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "+${log.durationMinutes}m",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeCapsulesModuleContent(
    capsules: List<TimeCapsuleLetter>,
    seenHints: Set<String>,
    onMarkHintSeen: (String) -> Unit,
    onCreateNew: () -> Unit,
    onOpenLetter: (TimeCapsuleLetter) -> Unit,
    onDeleteLetter: (String) -> Unit
) {
    val today = DateUtils.todayKey()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FirstUseHintBanner(
                hintId = "spaces_time_capsules",
                seenHints = seenHints,
                title = "Letters to your future self",
                body = "Seal a reflection or promise today and pick a future date to unlock it.",
                onDismiss = onMarkHintSeen
            )
        }

        if (capsules.isEmpty()) {
            item {
                CalmEmptyStateCard(
                    icon = Icons.Rounded.HourglassEmpty,
                    title = "No time capsule letters yet",
                    description = "Write a quiet note to your future self—a birthday wish, a goal check-in, or gratitude—and keep it sealed until your chosen date.",
                    actionLabel = "Write Time Capsule",
                    onAction = onCreateNew,
                    testTagPrefix = "empty_capsules"
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${capsules.size} sealed & unlocked letters",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = onCreateNew,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("add_capsule_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Letter")
                    }
                }
            }

            items(capsules, key = { it.id }) { letter ->
                val unlocked = letter.isUnlocked(today)
                val daysLeft = letter.daysUntilUnlock(today)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = unlocked) { onOpenLetter(letter) }
                        .testTag("capsule_card_${letter.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (unlocked) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                    contentDescription = if (unlocked) "Unlocked letter" else "Sealed letter",
                                    tint = if (unlocked) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = letter.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (unlocked) {
                                    "Ready to read • Unlocked ${DateUtils.formatShortDate(letter.unlockDateKey)}"
                                } else {
                                    "Sealed • Unlocks ${DateUtils.formatShortDate(letter.unlockDateKey)} (in $daysLeft days)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteLetter(letter.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete time capsule",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeopleLogModuleContent(
    people: List<PersonContactLog>,
    seenHints: Set<String>,
    onMarkHintSeen: (String) -> Unit,
    onCreateNew: () -> Unit,
    onLogHangout: (String) -> Unit,
    onDeletePerson: (String) -> Unit
) {
    val today = DateUtils.todayKey()
    var showOnlyDue by rememberSaveable { mutableStateOf(false) }
    val sorted = remember(people, showOnlyDue, today) {
        val base = if (showOnlyDue) people.filter { it.isDueForCatchUp(today) } else people
        base.sortedByDescending { it.daysSinceLastSeen(today) }
    }
    val dueCount = remember(people, today) { people.count { it.isDueForCatchUp(today) } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FirstUseHintBanner(
                hintId = "spaces_people_log",
                seenHints = seenHints,
                title = "Stay close to people who matter",
                body = "Log who you spent time with and set a gentle cadence so you know who is overdue for a catch-up.",
                onDismiss = onMarkHintSeen
            )
        }

        if (people.isEmpty()) {
            item {
                CalmEmptyStateCard(
                    icon = Icons.Rounded.Groups,
                    title = "Your People Log is quiet",
                    description = "Add close friends, family, or mentors to remember when you last connected and get gentle catch-up cues.",
                    actionLabel = "Add Person",
                    onAction = onCreateNew,
                    testTagPrefix = "empty_people"
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = showOnlyDue,
                        onClick = { showOnlyDue = !showOnlyDue },
                        label = { Text("Catch-up due ($dueCount)") }
                    )
                    Button(
                        onClick = onCreateNew,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("add_person_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Person")
                    }
                }
            }

            items(sorted, key = { it.id }) { person ->
                val daysAgo = person.daysSinceLastSeen(today)
                val due = person.isDueForCatchUp(today)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (due) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = person.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${person.resolvedRelationship.label} • Last seen ${if (daysAgo == 0) "today" else "$daysAgo days ago"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (due) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (due) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = "Catch up",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        if (person.notes.isNotBlank()) {
                            Text(
                                text = person.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onLogHangout(person.id) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("log_hangout_${person.id}")
                            ) {
                                Icon(Icons.Rounded.WavingHand, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Met today (${person.hangoutCount})")
                            }
                            IconButton(onClick = { onDeletePerson(person.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove person",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TripModeModuleContent(
    trips: List<TripStory>,
    entries: List<DailyEntry>,
    currencySymbol: String,
    seenHints: Set<String>,
    onMarkHintSeen: (String) -> Unit,
    onCreateNew: () -> Unit,
    onOpenDateInJournal: (String) -> Unit,
    onDeleteTrip: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FirstUseHintBanner(
                hintId = "spaces_trip_mode",
                seenHints = seenHints,
                title = "Automatic Travel Stories",
                body = "Create a trip with start and end dates—Dayleaf automatically gathers your journal pages, photos, places visited, and trip spending.",
                onDismiss = onMarkHintSeen
            )
        }

        if (trips.isEmpty()) {
            item {
                CalmEmptyStateCard(
                    icon = Icons.Rounded.FlightTakeoff,
                    title = "No travel stories yet",
                    description = "Group your journal entries, photos, places visited, and trip expenses into one clean travel timeline.",
                    actionLabel = "Start a Trip Story",
                    onAction = onCreateNew,
                    testTagPrefix = "empty_trips"
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${trips.size} trips",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = onCreateNew,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("add_trip_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Trip")
                    }
                }
            }

            items(trips, key = { it.id }) { trip ->
                val matchingEntries = remember(trip, entries) {
                    entries.filter { trip.containsDate(it.dateKey) && it.hasAnyContent() }
                        .sortedBy { it.dateKey }
                }
                val photoCount = matchingEntries.count { it.photoPath.isNotBlank() }
                val placesCount = matchingEntries.sumOf { it.visitedPlaces.size }
                val totalSpend = matchingEntries.sumOf { it.totalSpending }
                var expanded by rememberSaveable(trip.id) { mutableStateOf(false) }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Text(trip.coverEmoji, fontSize = 26.sp)
                                Column {
                                    Text(
                                        text = trip.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = buildString {
                                            if (trip.destination.isNotBlank()) append("${trip.destination} • ")
                                            append("${DateUtils.formatShortDate(trip.startDateKey)} – ${DateUtils.formatShortDate(trip.endDateKey)}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteTrip(trip.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete trip",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TripStatChip("${matchingEntries.size} pages", Modifier.weight(1f))
                            TripStatChip("$photoCount photos", Modifier.weight(1f))
                            TripStatChip("$placesCount places", Modifier.weight(1f))
                            TripStatChip("$currencySymbol${"%.0f".format(totalSpend)}", Modifier.weight(1f))
                        }

                        if (trip.summaryNote.isNotBlank()) {
                            Text(
                                text = trip.summaryNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (matchingEntries.isEmpty()) {
                                    Text(
                                        text = "No journal pages fall inside these dates yet. Write a journal entry during your trip and it will appear here automatically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    matchingEntries.forEach { day ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenDateInJournal(day.dateKey) }
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = DateUtils.formatShortDate(day.dateKey),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                val snippet = day.diaryTitle.ifBlank { day.diaryText.ifBlank { day.journalText } }
                                                if (snippet.isNotBlank()) {
                                                    Text(
                                                        text = snippet,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (day.visitedPlaces.isNotEmpty()) {
                                                    Text(
                                                        text = "Places: ${day.visitedPlaces.joinToString { it.name }}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun TripStatChip(label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun RenewalsModuleContent(
    documents: List<RenewalDocument>,
    seenHints: Set<String>,
    onMarkHintSeen: (String) -> Unit,
    onCreateNew: () -> Unit,
    onDeleteDocument: (String) -> Unit
) {
    val today = DateUtils.todayKey()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FirstUseHintBanner(
                hintId = "spaces_renewals",
                seenHints = seenHints,
                title = "Document & Renewal Tracker",
                body = "Keep expiry dates for passports, insurance, driver's licences, warranties, and visas neatly tracked offline.",
                onDismiss = onMarkHintSeen
            )
        }

        if (documents.isEmpty()) {
            item {
                CalmEmptyStateCard(
                    icon = Icons.Rounded.Description,
                    title = "No renewal reminders yet",
                    description = "Add your passport, car insurance, licence, or product warranty expiry dates so nothing sneaks up on you.",
                    actionLabel = "Add Document Renewal",
                    onAction = onCreateNew,
                    testTagPrefix = "empty_renewals"
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val urgentCount = documents.count { it.urgency(today) != RenewalUrgency.ACTIVE }
                    Text(
                        text = "${documents.size} documents • $urgentCount needing attention",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = onCreateNew,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("add_renewal_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add")
                    }
                }
            }

            items(documents, key = { it.id }) { doc ->
                val urgency = doc.urgency(today)
                val days = doc.daysUntilExpiry(today)
                val badgeBg = when (urgency) {
                    RenewalUrgency.EXPIRED -> MaterialTheme.colorScheme.errorContainer
                    RenewalUrgency.DUE_SOON -> MaterialTheme.colorScheme.tertiaryContainer
                    RenewalUrgency.ACTIVE -> MaterialTheme.colorScheme.primaryContainer
                }
                val badgeFg = when (urgency) {
                    RenewalUrgency.EXPIRED -> MaterialTheme.colorScheme.onErrorContainer
                    RenewalUrgency.DUE_SOON -> MaterialTheme.colorScheme.onTertiaryContainer
                    RenewalUrgency.ACTIVE -> MaterialTheme.colorScheme.onPrimaryContainer
                }
                val badgeText = when {
                    days < 0 -> "Expired ${-days}d ago"
                    days == 0 -> "Expires today"
                    else -> "In ${days}d"
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = doc.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    append(doc.resolvedCategory.label)
                                    if (doc.issuer.isNotBlank()) append(" · ${doc.issuer}")
                                    if (doc.lastFourChars.isNotBlank()) append(" (••${doc.lastFourChars})")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Expires ${DateUtils.formatShortDate(doc.expiryDateKey)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(shape = CircleShape, color = badgeBg) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteDocument(doc.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete document renewal",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateTimeCapsuleDialog(
    onDismiss: () -> Unit,
    onSave: (TimeCapsuleLetter) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var offsetDays by remember { mutableIntStateOf(30) }
    val unlockDate = DateUtils.shiftDateKey(DateUtils.todayKey(), offsetDays)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seal a Time Capsule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Letter title") },
                    placeholder = { Text("Dear Future Me…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it.take(5000) },
                    label = { Text("Your message") },
                    minLines = 4,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Unlock on ${DateUtils.formatShortDate(unlockDate)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7 to "1w", 30 to "1m", 90 to "3m", 180 to "6m", 365 to "1y").forEach { (days, lbl) ->
                        FilterChip(
                            selected = offsetDays == days,
                            onClick = { offsetDays = days },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        TimeCapsuleLetter(
                            title = title.ifBlank { "Letter to Future Me" },
                            body = body,
                            unlockDateKey = unlockDate
                        )
                    )
                },
                enabled = body.isNotBlank()
            ) { Text("Seal Letter") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatePersonDialog(
    onDismiss: () -> Unit,
    onSave: (PersonContactLog) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf(PersonRelationship.FRIEND) }
    var cadenceText by remember { mutableStateOf("21") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to People Log") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PersonRelationship.entries.forEach { rel ->
                        FilterChip(
                            selected = relation == rel,
                            onClick = { relation = rel },
                            label = { Text(rel.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = cadenceText,
                    onValueChange = { cadenceText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Catch up every (days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("Shared memories or topics to ask about") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        PersonContactLog(
                            name = name,
                            relationship = relation.name,
                            catchUpEveryDays = (cadenceText.toIntOrNull() ?: 21).coerceIn(1, 365),
                            notes = notes
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreateTripDialog(
    onDismiss: () -> Unit,
    onSave: (TripStory) -> Unit
) {
    val today = DateUtils.todayKey()
    var name by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(DateUtils.shiftDateKey(today, 3)) }
    var note by remember { mutableStateOf("") }
    val dateRegex = remember { Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$") }
    val datesValid = dateRegex.matches(startDate) && dateRegex.matches(endDate) && endDate >= startDate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Trip Story") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text("Trip title") },
                    placeholder = { Text("Autumn Kyoto Trip") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it.take(80) },
                    label = { Text("Destination") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it.take(10) },
                        label = { Text("Start (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it.take(10) },
                        label = { Text("End (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Summary / highlights") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        TripStory(
                            name = name,
                            destination = destination,
                            startDateKey = startDate,
                            endDateKey = endDate,
                            summaryNote = note
                        )
                    )
                },
                enabled = name.isNotBlank() && datesValid
            ) { Text("Create Trip") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateRenewalDialog(
    onDismiss: () -> Unit,
    onSave: (RenewalDocument) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(RenewalCategory.PASSPORT) }
    var issuer by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf(DateUtils.shiftDateKey(DateUtils.todayKey(), 180)) }
    var remindDays by remember { mutableStateOf("30") }
    val dateRegex = remember { Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Track Document Renewal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Document or policy name") },
                    placeholder = { Text("Passport / Car Insurance") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RenewalCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = issuer,
                    onValueChange = { issuer = it.take(80) },
                    label = { Text("Issuer / provider (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = expiryDate,
                        onValueChange = { expiryDate = it.take(10) },
                        label = { Text("Expiry (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = remindDays,
                        onValueChange = { remindDays = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Alert days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        RenewalDocument(
                            title = title,
                            category = category.name,
                            issuer = issuer,
                            expiryDateKey = expiryDate,
                            remindDaysBefore = (remindDays.toIntOrNull() ?: 30).coerceIn(1, 365)
                        )
                    )
                },
                enabled = title.isNotBlank() && dateRegex.matches(expiryDate)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
