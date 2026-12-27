package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.FinanceAccount
import com.example.data.FinanceAnalyticsEngine
import com.example.data.GoalDayStatus
import com.example.data.GoalItem
import com.example.data.HabitCategory
import com.example.data.HabitItem
import com.example.data.LocalMemoryPhotoImage
import com.example.data.MedicineItem
import com.example.data.MedicineScheduleHelper
import com.example.data.MedicineTimeOfDay
import com.example.data.MoodCatalog
import com.example.data.MoodOption
import com.example.data.AutoVisitStatus
import com.example.data.ParsedBankAlert
import com.example.data.PeriodFlow
import com.example.data.PlaceCategory
import com.example.data.SpendingCategory
import com.example.data.TrackerCatalog
import com.example.data.UserProfile
import com.example.data.calendar.CalendarEventItem
import com.example.data.environment.CycleStatusInfo
import com.example.data.health.HealthConnectStatus
import com.example.data.screen.ScreenTimeSummary
import androidx.compose.ui.text.style.TextDecoration
import kotlin.math.roundToInt

enum class JournalSheetType(val title: String, val subtitle: String) {
    MOOD("Mood, Energy & Calm", "Capture how your mind and body feel today"),
    SLEEP("Sleep & Rest", "Log duration and how restorative your sleep felt"),
    MOVEMENT("Steps, Workout & Heart", "Track daily movement or sync from Health Connect"),
    GOALS("Recurring Goals", "Check off or increment today's scheduled goals"),
    HABITS("Daily Habits", "Tap each habit you completed today"),
    MEDICINE("Medicines & Supplements", "Track doses due today and add recurring schedules"),
    AGENDA("Calendar & To-Do", "Fetch calendar meetings, reminders & check off daily tasks"),
    SPENDING("Spending, Banks & Cards", "Track expenses, bank balances, credit cards & alerts"),
    MIND("Reading & Deep Focus", "Record reading minutes, current book, and focus blocks"),
    SCREEN("Phone & PC Screen Time", "Phone usage stats + computer/laptop screen time"),
    PLACES("Places Visited", "1-tap GPS check-in or manual log for today's spots"),
    PHOTO("Photo Memory", "Attach a photo of the day and a short caption"),
    REFLECTION("Evening Reflection", "Daily prompt, highlight of the day, and gratitude"),
    CYCLE("Period & Cycle", "Dates, next predicted cycle, ovulation & fertile window")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JournalTileDetailSheet(
    sheetType: JournalSheetType,
    dateKey: String,
    draft: DailyEntry,
    profile: UserProfile,
    activeGoals: List<GoalDayStatus>,
    habits: List<HabitItem>,
    dueMedicines: List<MedicineItem>,
    allActiveMedicines: List<MedicineItem>,
    healthStatus: HealthConnectStatus,
    cycleStatus: CycleStatusInfo?,
    onUpdateDraft: ((DailyEntry) -> DailyEntry) -> Unit,
    onToggleMoodTag: (String) -> Unit,
    onToggleGoal: (GoalItem) -> Unit,
    onAdjustGoal: (GoalItem, Double) -> Unit,
    onOpenNewGoalDialog: () -> Unit,
    onToggleHabit: (String) -> Unit,
    onMarkAllHabits: () -> Unit,
    onToggleMedicine: (String) -> Unit,
    onMarkAllMedicines: () -> Unit,
    onOpenNewMedicineDialog: () -> Unit,
    onAddExpense: (Double, SpendingCategory, String) -> Unit,
    onRemoveExpense: (String) -> Unit,
    onSyncHealthToday: () -> Unit,
    onSetPeriodFlow: (PeriodFlow) -> Unit,
    onToggleCycleSymptom: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    allEntries: List<DailyEntry> = emptyList(),
    onJumpToDate: (String) -> Unit = {},
    calendarEvents: List<CalendarEventItem> = emptyList(),
    hasCalendarPermission: Boolean = false,
    onConnectCalendar: () -> Unit = {},
    onRefreshCalendar: () -> Unit = {},
    onAddTodo: (String, String) -> Unit = { _, _ -> },
    onToggleTodo: (String) -> Unit = {},
    onRemoveTodo: (String) -> Unit = {},
    onImportCalendarEventAsTodo: (CalendarEventItem) -> Unit = {},
    onImportAllCalendarEvents: () -> Unit = {},
    onImportEventAsCelebration: (CalendarEventItem) -> Unit = {},
    screenTimeSummary: ScreenTimeSummary = ScreenTimeSummary(),
    onRequestScreenTimeAccess: () -> Unit = {},
    onSyncScreenTimeFromPhone: () -> Unit = {},
    onDictateToReflection: () -> Unit = {},
    allMoods: List<MoodOption> = MoodCatalog.builtInMoods,
    onSelectMoodOption: (MoodOption) -> Unit = {},
    onAddCustomMood: (MoodOption) -> Unit = {},
    onDeleteCustomMood: (String) -> Unit = {},
    financeAccounts: List<FinanceAccount> = emptyList(),
    onSaveFinanceAccount: (FinanceAccount) -> Unit = {},
    onDeleteFinanceAccount: (String) -> Unit = {},
    onApplyParsedBankAlert: (ParsedBankAlert, String?) -> Unit = { _, _ -> },
    onAddExpenseWithAccount: ((Double, SpendingCategory, String, String?) -> Unit)? = null,
    isDetectingLocation: Boolean = false,
    autoDetectPlacesEnabled: Boolean = false,
    autoDetectMinDwellMinutes: Int = 15,
    autoVisitStatus: AutoVisitStatus = AutoVisitStatus(),
    onToggleAutoDetectPlaces: (Boolean) -> Unit = {},
    onSetAutoDetectMinDwell: (Int) -> Unit = {},
    onScanAutoVisitNow: () -> Unit = {},
    onCheckInCurrentLocationPlace: (PlaceCategory, String, Int) -> Unit = { _, _, _ -> },
    onAddManualPlace: (String, PlaceCategory, String, Int, String) -> Unit = { _, _, _, _, _ -> },
    onRemoveVisitedPlace: (String) -> Unit = {},
    onOpenSetupTab: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustomMoodDialog by remember { mutableStateOf(false) }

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sheetType.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = sheetType.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("journal_sheet_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close ${sheetType.title}")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (sheetType) {
                JournalSheetType.MOOD -> {
                    val energyLabels = listOf(1L to "Drained", 2L to "Low", 3L to "Okay", 4L to "High", 5L to "Vibrant")
                    val calmLabels = listOf(1L to "Tense", 2L to "Busy", 3L to "Steady", 4L to "Calm", 5L to "Serene")
                    val resolvedMood = MoodCatalog.resolveForEntry(draft, allMoods)
                    EmojiMoodPickerGrid(
                        allMoods = allMoods,
                        selectedMood = resolvedMood,
                        onSelectMood = onSelectMoodOption,
                        onAddCustomMoodClick = { showCustomMoodDialog = true },
                        onDeleteCustomMood = onDeleteCustomMood
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    FivePointScaleSelector(
                        label = "Energy",
                        selectedValue = draft.energyScore,
                        labels = energyLabels,
                        onSelect = { score -> onUpdateDraft { it.copy(energyScore = score) } },
                        testTagPrefix = "sheet_energy"
                    )
                    FivePointScaleSelector(
                        label = "Calmness",
                        selectedValue = draft.calmScore,
                        labels = calmLabels,
                        onSelect = { score -> onUpdateDraft { it.copy(calmScore = score) } },
                        testTagPrefix = "sheet_calm"
                    )
                    Text("What coloured your day?", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TrackerCatalog.moodTags.forEach { tag ->
                            FilterChip(
                                selected = tag in draft.moodTags,
                                onClick = { onToggleMoodTag(tag) },
                                label = { Text(tag) },
                                modifier = Modifier.testTag("sheet_mood_tag_${tag.lowercase()}")
                            )
                        }
                    }
                    if (showCustomMoodDialog) {
                        CustomMoodEditorDialog(
                            onDismiss = { showCustomMoodDialog = false },
                            onSave = { option ->
                                onAddCustomMood(option)
                                showCustomMoodDialog = false
                            }
                        )
                    }
                }

                JournalSheetType.SLEEP -> {
                    val sleepQualityLabels = listOf(1L to "Poor", 2L to "Restless", 3L to "Fair", 4L to "Good", 5L to "Deep")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        MoonSunSleepArc(
                            sleepHours = draft.sleepHours,
                            goalHours = profile.sleepGoalHours,
                            modifier = Modifier.size(140.dp, 86.dp)
                        )
                    }
                    MetricStepperRow(
                        label = "Hours slept",
                        valueText = "${"%.1f".format(draft.sleepHours)} h",
                        supportingText = "Goal: ${"%.1f".format(profile.sleepGoalHours)} hrs",
                        onDecrement = {
                            onUpdateDraft {
                                val next = ((it.sleepHours - 0.5) * 2.0).roundToInt() / 2.0
                                it.copy(sleepHours = next.coerceAtLeast(0.0))
                            }
                        },
                        onIncrement = {
                            onUpdateDraft {
                                val next = ((it.sleepHours + 0.5) * 2.0).roundToInt() / 2.0
                                it.copy(sleepHours = next.coerceAtMost(18.0))
                            }
                        },
                        canDecrement = draft.sleepHours > 0.0,
                        testTagPrefix = "sheet_sleep"
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5.5, 6.0, 6.5, 7.0, 7.5, 8.0, 8.5, 9.0).forEach { hrs ->
                            FilterChip(
                                selected = draft.sleepHours == hrs,
                                onClick = { onUpdateDraft { it.copy(sleepHours = hrs) } },
                                label = { Text("${if (hrs % 1.0 == 0.0) hrs.toInt() else hrs}h") }
                            )
                        }
                    }
                    FivePointScaleSelector(
                        label = "Sleep quality",
                        selectedValue = draft.sleepQuality,
                        labels = sleepQualityLabels,
                        onSelect = { score -> onUpdateDraft { it.copy(sleepQuality = score) } },
                        testTagPrefix = "sheet_sleep_quality"
                    )
                }

                JournalSheetType.MOVEMENT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FootstepsTrail(
                            steps = draft.stepsCount,
                            goal = profile.stepsGoal,
                            modifier = Modifier.size(160.dp, 40.dp)
                        )
                        FilledTonalButton(
                            onClick = onSyncHealthToday,
                            enabled = !healthStatus.isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync")
                        }
                    }
                    MetricStepperRow(
                        label = "Steps",
                        valueText = "%,d".format(draft.stepsCount),
                        supportingText = "Goal: %,d steps".format(profile.stepsGoal),
                        onDecrement = { onUpdateDraft { it.copy(stepsCount = (it.stepsCount - 500L).coerceAtLeast(0L)) } },
                        onIncrement = { onUpdateDraft { it.copy(stepsCount = (it.stepsCount + 500L).coerceAtMost(100_000L)) } },
                        canDecrement = draft.stepsCount > 0L,
                        testTagPrefix = "sheet_steps"
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3000L to "3k", 5000L to "5k", 8000L to "8k", 10000L to "10k", 12000L to "12k").forEach { (steps, label) ->
                            FilterChip(
                                selected = draft.stepsCount == steps,
                                onClick = { onUpdateDraft { it.copy(stepsCount = steps) } },
                                label = { Text(label) }
                            )
                        }
                    }
                    MetricStepperRow(
                        label = "Workout duration",
                        valueText = formatDurationMinutes(draft.exerciseMinutes),
                        supportingText = draft.exerciseType.ifBlank { "Choose workout type below" },
                        onDecrement = { onUpdateDraft { it.copy(exerciseMinutes = (it.exerciseMinutes - 10L).coerceAtLeast(0L)) } },
                        onIncrement = { onUpdateDraft { it.copy(exerciseMinutes = (it.exerciseMinutes + 10L).coerceAtMost(360L)) } },
                        canDecrement = draft.exerciseMinutes > 0L,
                        testTagPrefix = "sheet_exercise"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TrackerCatalog.exerciseTypes.forEach { type ->
                            FilterChip(
                                selected = draft.exerciseType == type,
                                onClick = {
                                    onUpdateDraft {
                                        it.copy(exerciseType = if (it.exerciseType == type) "" else type)
                                    }
                                },
                                label = { Text(type) }
                            )
                        }
                    }
                    var hrInput by remember(draft.restingHeartRate) {
                        mutableStateOf(if (draft.restingHeartRate > 0L) draft.restingHeartRate.toString() else "")
                    }
                    OutlinedTextField(
                        value = hrInput,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(3)
                            hrInput = clean
                            onUpdateDraft {
                                it.copy(restingHeartRate = clean.toLongOrNull()?.coerceIn(0L, 220L) ?: 0L)
                            }
                        },
                        label = { Text("Resting heart rate (bpm, optional)") },
                        placeholder = { Text("e.g. 62") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                JournalSheetType.GOALS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${activeGoals.count { it.isCompleted }} of ${activeGoals.size} scheduled for ${DateUtils.formatShortDate(dateKey)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = onOpenNewGoalDialog,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sheet_new_goal_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Goal")
                        }
                    }
                    if (activeGoals.isEmpty()) {
                        Text(
                            text = "No recurring goals are scheduled for this day yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeGoals.forEach { status ->
                                GoalCheckInRow(
                                    status = status,
                                    onToggle = { onToggleGoal(status.goal) },
                                    onAdjust = { delta -> onAdjustGoal(status.goal, delta) }
                                )
                            }
                        }
                    }
                }

                JournalSheetType.HABITS -> {
                    val activeHabits = habits.filter { it.active }
                    if (activeHabits.isEmpty()) {
                        Text(
                            text = "No active daily habits yet. Add habits in the Routines tab.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenSetupTab()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Manage Habits in Routines")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${draft.completedHabitIds.count { id -> activeHabits.any { it.id == id } }}/${activeHabits.size} completed",
                                style = MaterialTheme.typography.labelLarge
                            )
                            TextButton(
                                onClick = onMarkAllHabits,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Check all")
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeHabits.forEach { habit ->
                                val done = habit.id in draft.completedHabitIds
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clickable { onToggleHabit(habit.id) }
                                        .testTag("sheet_habit_${habit.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (done) "Completed" else "Not completed",
                                            tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(habit.name, style = MaterialTheme.typography.titleSmall)
                                            val meta = buildString {
                                                append(HabitCategory.fromRaw(habit.category).label)
                                                if (habit.cue.isNotBlank()) append(" • ${habit.cue}")
                                            }
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                JournalSheetType.MEDICINE -> {
                    var showAllMeds by remember { mutableStateOf(false) }
                    val visibleMeds = if (showAllMeds) allActiveMedicines else dueMedicines
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onOpenNewMedicineDialog,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sheet_add_medicine_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Medicine")
                        }
                        if (dueMedicines.isNotEmpty()) {
                            TextButton(
                                onClick = onMarkAllMedicines,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mark all due")
                            }
                        }
                    }

                    if (allActiveMedicines.size > dueMedicines.size) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !showAllMeds,
                                onClick = { showAllMeds = false },
                                label = { Text("Due today (${dueMedicines.size})") }
                            )
                            FilterChip(
                                selected = showAllMeds,
                                onClick = { showAllMeds = true },
                                label = { Text("All active (${allActiveMedicines.size})") }
                            )
                        }
                    }

                    if (visibleMeds.isEmpty()) {
                        Text(
                            text = if (allActiveMedicines.isEmpty()) {
                                "No medicines or supplements added yet. Tap Add Medicine above to set up a daily, weekday, weekly, or custom schedule."
                            } else {
                                "No medicines are scheduled for ${DateUtils.formatShortDate(dateKey)}."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            visibleMeds.forEach { med ->
                                val taken = med.id in draft.takenMedicineIds
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (taken) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (taken) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clickable { onToggleMedicine(med.id) }
                                        .testTag("sheet_med_${med.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (taken) Icons.Rounded.CheckCircle else Icons.Rounded.Medication,
                                            contentDescription = if (taken) "Taken" else "Not taken",
                                            tint = if (taken) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(med.name, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = buildString {
                                                    append(MedicineTimeOfDay.fromRaw(med.timeOfDay).label)
                                                    append(" • ")
                                                    append(MedicineScheduleHelper.formatFrequencySummary(med))
                                                    if (med.dosage.isNotBlank()) append(" • ${med.dosage}")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                JournalSheetType.SPENDING -> {
                    val financeOverview = remember(financeAccounts) {
                        FinanceAnalyticsEngine.compute(financeAccounts)
                    }
                    FinanceAccountsSection(
                        accounts = financeAccounts,
                        overview = financeOverview,
                        currencySymbol = profile.currencySymbol.ifBlank { "₹" },
                        onSaveAccount = onSaveFinanceAccount,
                        onDeleteAccount = onDeleteFinanceAccount,
                        onApplyParsedAlert = onApplyParsedBankAlert
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SpendingTrackerContent(
                        draft = draft,
                        profile = profile,
                        onAddExpense = onAddExpense,
                        onRemoveExpense = onRemoveExpense,
                        onUpdateSpendingNote = { note ->
                            onUpdateDraft { it.copy(spendingNote = note.take(120)) }
                        },
                        financeAccounts = financeAccounts,
                        onAddExpenseWithAccount = onAddExpenseWithAccount
                    )
                }

                JournalSheetType.MIND -> {
                    MetricStepperRow(
                        label = "Reading time",
                        valueText = formatDurationMinutes(draft.readingMinutes),
                        supportingText = "Goal: ${profile.readingGoalMinutes}m",
                        onDecrement = { onUpdateDraft { it.copy(readingMinutes = (it.readingMinutes - 10L).coerceAtLeast(0L)) } },
                        onIncrement = { onUpdateDraft { it.copy(readingMinutes = (it.readingMinutes + 10L).coerceAtMost(600L)) } },
                        canDecrement = draft.readingMinutes > 0L,
                        testTagPrefix = "sheet_reading"
                    )
                    OutlinedTextField(
                        value = draft.bookTitle,
                        onValueChange = { title -> onUpdateDraft { it.copy(bookTitle = title.take(100)) } },
                        label = { Text("Book or article title (optional)") },
                        placeholder = { Text("What are you reading?") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    MetricStepperRow(
                        label = "Deep focus work",
                        valueText = formatDurationMinutes(draft.focusMinutes),
                        supportingText = "Distraction-free study or creative blocks",
                        onDecrement = { onUpdateDraft { it.copy(focusMinutes = (it.focusMinutes - 15L).coerceAtLeast(0L)) } },
                        onIncrement = { onUpdateDraft { it.copy(focusMinutes = (it.focusMinutes + 15L).coerceAtMost(720L)) } },
                        canDecrement = draft.focusMinutes > 0L,
                        testTagPrefix = "sheet_focus"
                    )
                }

                JournalSheetType.SCREEN -> {
                    PhoneScreenTimeSyncCard(
                        dateKey = dateKey,
                        screenTimeSummary = screenTimeSummary,
                        onRequestUsageAccess = onRequestScreenTimeAccess,
                        onSyncScreenTimeFromPhone = onSyncScreenTimeFromPhone
                    )
                    MetricStepperRow(
                        label = "Phone screen time",
                        valueText = formatDurationMinutes(draft.screenTimeMinutes),
                        supportingText = "Daily limit: ${formatDurationMinutes(profile.screenTimeLimitMinutes)}",
                        onDecrement = { onUpdateDraft { it.copy(screenTimeMinutes = (it.screenTimeMinutes - 15L).coerceAtLeast(0L)) } },
                        onIncrement = { onUpdateDraft { it.copy(screenTimeMinutes = (it.screenTimeMinutes + 15L).coerceAtMost(1440L)) } },
                        canDecrement = draft.screenTimeMinutes > 0L,
                        testTagPrefix = "sheet_screen"
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60L to "1h", 120L to "2h", 180L to "3h", 240L to "4h", 300L to "5h").forEach { (mins, label) ->
                            AssistChip(
                                onClick = { onUpdateDraft { it.copy(screenTimeMinutes = mins) } },
                                label = { Text("Phone $label") }
                            )
                        }
                    }
                    ComputerScreenTimeSection(
                        draft = draft,
                        onUpdateComputerMinutes = { mins ->
                            onUpdateDraft { it.copy(computerScreenTimeMinutes = mins.coerceIn(0L, 1440L)) }
                        },
                        onSelectComputerCategory = { cat ->
                            onUpdateDraft { it.copy(computerScreenCategory = cat) }
                        }
                    )
                }

                JournalSheetType.PLACES -> {
                    PlacesVisitedSheetContent(
                        places = draft.visitedPlaces,
                        isDetectingLocation = isDetectingLocation,
                        autoDetectEnabled = autoDetectPlacesEnabled,
                        autoDetectMinDwellMinutes = autoDetectMinDwellMinutes,
                        autoVisitStatus = autoVisitStatus,
                        onToggleAutoDetectPlaces = onToggleAutoDetectPlaces,
                        onSetAutoDetectMinDwell = onSetAutoDetectMinDwell,
                        onScanAutoVisitNow = onScanAutoVisitNow,
                        onCheckInCurrentLocation = onCheckInCurrentLocationPlace,
                        onAddManualPlace = onAddManualPlace,
                        onRemovePlace = onRemoveVisitedPlace
                    )
                }

                JournalSheetType.REFLECTION -> {
                    val prompt = draft.promptQuestion.ifBlank { DateUtils.dailyPromptFor(dateKey) }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "DAILY PROMPT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    OutlinedTextField(
                        value = draft.journalText,
                        onValueChange = { txt -> onUpdateDraft { it.copy(journalText = txt.take(4000)) } },
                        label = { Text("Your reflection") },
                        placeholder = { Text("Write a few honest lines about today…") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sheet_reflection_input")
                    )
                    FilledTonalButton(
                        onClick = onDictateToReflection,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sheet_reflection_dictate_button")
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dictate Reflection (Speech-to-Text)")
                    }
                    OutlinedTextField(
                        value = draft.highlightText,
                        onValueChange = { txt -> onUpdateDraft { it.copy(highlightText = txt.take(300)) } },
                        label = { Text("Best moment / highlight") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.gratitudeText,
                        onValueChange = { txt -> onUpdateDraft { it.copy(gratitudeText = txt.take(300)) } },
                        label = { Text("One thing I'm grateful for") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                JournalSheetType.PHOTO -> {
                    if (draft.hasPhoto) {
                        LocalMemoryPhotoImage(
                            relativePath = draft.photoPath,
                            contentDescription = draft.photoCaption.ifBlank { "Photo memory for $dateKey" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onPickPhoto,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sheet_replace_photo_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Replace")
                            }
                            OutlinedButton(
                                onClick = onRemovePhoto,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sheet_remove_photo_button")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Remove", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Add a photo from today",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Saved privately inside Dayleaf and browsable in your Archive Photo Gallery.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FilledTonalButton(
                                    onClick = onPickPhoto,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("sheet_pick_photo_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Choose Photo")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft.photoCaption,
                        onValueChange = { txt -> onUpdateDraft { it.copy(photoCaption = txt.take(240)) } },
                        label = { Text("Caption / memory note") },
                        placeholder = { Text("What made this moment worth keeping?") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sheet_photo_caption_input")
                    )
                }

                JournalSheetType.AGENDA -> {
                    var newTaskTitle by remember { mutableStateOf("") }
                    var newTaskTime by remember { mutableStateOf("") }
                    val importedEventIds = remember(draft.dailyTodos) {
                        draft.dailyTodos.map { it.sourceCalendarEventId }.filter { it.isNotBlank() }.toSet()
                    }

                    // 1. Device Calendar Integration Section
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "Device Calendar (${DateUtils.formatShortDate(dateKey)})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (hasCalendarPermission) {
                                                "${calendarEvents.size} event${if (calendarEvents.size == 1) "" else "s"} found"
                                            } else {
                                                "Fetch meetings, reminders & birthdays"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (hasCalendarPermission) {
                                    IconButton(
                                        onClick = onRefreshCalendar,
                                        modifier = Modifier.testTag("sheet_refresh_calendar")
                                    ) {
                                        Icon(Icons.Rounded.Sync, contentDescription = "Refresh calendar")
                                    }
                                }
                            }

                            if (!hasCalendarPermission) {
                                Text(
                                    text = "Grant read-only calendar access to view your meetings, tasks, and birthdays here and pull them straight into Dayleaf.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FilledTonalButton(
                                    onClick = onConnectCalendar,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("sheet_connect_calendar_button")
                                ) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Connect Device Calendar")
                                }
                            } else if (calendarEvents.isEmpty()) {
                                Text(
                                    text = "No meetings or calendar reminders scheduled for ${DateUtils.formatShortDate(dateKey)}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val unimportedCount = calendarEvents.count { it.id !in importedEventIds }
                                if (unimportedCount > 0) {
                                    FilledTonalButton(
                                        onClick = onImportAllCalendarEvents,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("sheet_import_all_calendar_button")
                                    ) {
                                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Import All ($unimportedCount) to Daily Tracker")
                                    }
                                }
                                calendarEvents.forEach { ev ->
                                    val alreadyTracked = ev.id in importedEventIds
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (ev.looksLikeCelebration) Icons.Rounded.Celebration else Icons.Rounded.Event,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = ev.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append(ev.timeLabel)
                                                            if (ev.calendarName.isNotBlank()) append(" • ${ev.calendarName}")
                                                            if (ev.location.isNotBlank()) append(" • ${ev.location}")
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                AssistChip(
                                                    onClick = { if (!alreadyTracked) onImportCalendarEventAsTodo(ev) },
                                                    enabled = !alreadyTracked,
                                                    label = { Text(if (alreadyTracked) "In Tracker" else "+ Add to Tracker") },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = if (alreadyTracked) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                )
                                                if (ev.looksLikeCelebration) {
                                                    AssistChip(
                                                        onClick = { onImportEventAsCelebration(ev) },
                                                        label = { Text("+ Celebration") },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Celebration,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Daily To-Do & Reminder Tracker List
                    Text(
                        text = "Today's Tasks & Reminders (${draft.dailyTodos.count { it.completed }}/${draft.dailyTodos.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newTaskTitle,
                            onValueChange = { newTaskTitle = it.take(120) },
                            label = { Text("Add task or reminder") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_new_todo_input")
                        )
                        OutlinedTextField(
                            value = newTaskTime,
                            onValueChange = { newTaskTime = it.take(16) },
                            label = { Text("Time") },
                            placeholder = { Text("3 PM") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.width(88.dp)
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            val clean = newTaskTitle.trim()
                            if (clean.isNotEmpty()) {
                                onAddTodo(clean, newTaskTime.trim())
                                newTaskTitle = ""
                                newTaskTime = ""
                            }
                        },
                        enabled = newTaskTitle.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sheet_add_todo_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add to Daily Tracker")
                    }

                    if (draft.dailyTodos.isEmpty()) {
                        Text(
                            text = "No tasks tracked for this day yet. Import calendar meetings above or add your own to-dos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        draft.dailyTodos.forEach { todo ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (todo.completed) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleTodo(todo.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(onClick = { onToggleTodo(todo.id) }) {
                                        Icon(
                                            imageVector = if (todo.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (todo.completed) "Mark incomplete" else "Mark done",
                                            tint = if (todo.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = todo.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = if (todo.completed) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        if (todo.timeLabel.isNotBlank() || todo.sourceCalendarEventId.isNotBlank()) {
                                            Text(
                                                text = buildString {
                                                    if (todo.timeLabel.isNotBlank()) append(todo.timeLabel)
                                                    if (todo.sourceCalendarEventId.isNotBlank()) {
                                                        if (isNotEmpty()) append(" • ")
                                                        append("From Calendar")
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onRemoveTodo(todo.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove task",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                JournalSheetType.CYCLE -> {
                    CycleTrackingSection(
                        entry = draft,
                        cycleStatus = cycleStatus,
                        allEntries = allEntries,
                        onSetPeriodFlow = onSetPeriodFlow,
                        onToggleSymptom = onToggleCycleSymptom,
                        onJumpToDate = onJumpToDate
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("journal_sheet_done")
            ) {
                Text("Done")
            }
        }
    }
}
