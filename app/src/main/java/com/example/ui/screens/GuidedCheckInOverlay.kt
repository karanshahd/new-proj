package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.GoalDayStatus
import com.example.data.GoalItem
import com.example.data.HabitItem
import com.example.data.MedicineItem
import com.example.data.MoodCatalog
import com.example.data.MoodOption
import com.example.data.SpendingCategory
import com.example.data.TrackerCatalog
import com.example.data.UserProfile
import com.example.ui.components.EmojiMoodPickerGrid
import com.example.ui.components.FivePointScaleSelector
import com.example.ui.components.GoalCheckInRow
import com.example.ui.components.MetricStepperRow
import com.example.ui.components.SpendingTrackerContent
import com.example.ui.components.formatDurationMinutes
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidedCheckInOverlay(
    dateKey: String,
    draft: DailyEntry,
    profile: UserProfile,
    activeGoals: List<GoalDayStatus>,
    habits: List<HabitItem>,
    medicines: List<MedicineItem>,
    onUpdateDraft: ((DailyEntry) -> DailyEntry) -> Unit,
    onToggleGoal: (GoalItem) -> Unit,
    onAdjustGoal: (GoalItem, Double) -> Unit,
    onToggleHabit: (String) -> Unit,
    onToggleMedicine: (String) -> Unit,
    onToggleMoodTag: (String) -> Unit,
    onAddExpense: (Double, SpendingCategory, String) -> Unit,
    onRemoveExpense: (String) -> Unit,
    onFinishAndSave: () -> Unit,
    onDismiss: () -> Unit,
    allMoods: List<MoodOption> = MoodCatalog.builtInMoods,
    onSelectMoodOption: (MoodOption) -> Unit = {}
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val totalSteps = 7
    val activeHabits = remember(habits) { habits.filter { it.active } }
    val activeMeds = remember(medicines) { medicines.filter { it.active } }

    BackHandler {
        if (stepIndex > 0) stepIndex-- else onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "GUIDED CHECK-IN • ${stepIndex + 1} OF $totalSteps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = DateUtils.formatShortDate(dateKey),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("guided_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close guided check-in"
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { (stepIndex + 1).toFloat() / totalSteps.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedContent(
                targetState = stepIndex,
                label = "guidedStep",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (step) {
                        0 -> {
                            Text(
                                text = "How did your inner weather feel today?",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            EmojiMoodPickerGrid(
                                allMoods = allMoods,
                                selectedMood = MoodCatalog.resolveForEntry(draft, allMoods),
                                onSelectMood = onSelectMoodOption
                            )
                            val secondaryColor = MaterialTheme.colorScheme.secondary
                            val tertiaryColor = MaterialTheme.colorScheme.tertiary
                            FivePointScaleSelector(
                                label = "Energy",
                                selectedValue = draft.energyScore,
                                labels = listOf(1L to "Drained", 2L to "Low", 3L to "Okay", 4L to "High", 5L to "Vibrant"),
                                onSelect = { s -> onUpdateDraft { it.copy(energyScore = s) } },
                                accentColorProvider = { secondaryColor },
                                testTagPrefix = "guided_energy"
                            )
                            FivePointScaleSelector(
                                label = "Calm & Clarity",
                                selectedValue = draft.calmScore,
                                labels = listOf(1L to "Tense", 2L to "Busy", 3L to "Steady", 4L to "Calm", 5L to "Serene"),
                                onSelect = { s -> onUpdateDraft { it.copy(calmScore = s) } },
                                accentColorProvider = { tertiaryColor },
                                testTagPrefix = "guided_calm"
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TrackerCatalog.moodTags.forEach { tag ->
                                    FilterChip(
                                        selected = tag in draft.moodTags,
                                        onClick = { onToggleMoodTag(tag) },
                                        label = { Text(tag) }
                                    )
                                }
                            }
                        }

                        1 -> {
                            Text(
                                text = "How well did you sleep and hydrate?",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Sleep hours", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${"%.1f".format(draft.sleepHours)} hrs",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TrackerCatalog.sleepQuickPresets.forEach { hrs ->
                                    FilterChip(
                                        selected = draft.sleepHours == hrs,
                                        onClick = { onUpdateDraft { it.copy(sleepHours = hrs) } },
                                        label = { Text("${if (hrs % 1.0 == 0.0) hrs.toInt() else hrs}h") }
                                    )
                                }
                            }
                            Slider(
                                value = draft.sleepHours.toFloat().coerceIn(0f, 14f),
                                onValueChange = { raw ->
                                    val snapped = (raw * 2f).roundToInt() / 2.0
                                    onUpdateDraft { it.copy(sleepHours = snapped) }
                                },
                                valueRange = 0f..14f,
                                steps = 27
                            )
                            FivePointScaleSelector(
                                label = "Sleep quality",
                                selectedValue = draft.sleepQuality,
                                labels = listOf(1L to "Poor", 2L to "Fitful", 3L to "Fair", 4L to "Restful", 5L to "Deep"),
                                onSelect = { q -> onUpdateDraft { it.copy(sleepQuality = q) } }
                            )
                            MetricStepperRow(
                                label = "Water glasses",
                                valueText = "${draft.waterGlasses} / ${profile.waterGoalGlasses}",
                                onDecrement = { onUpdateDraft { it.copy(waterGlasses = (it.waterGlasses - 1L).coerceAtLeast(0L)) } },
                                onIncrement = { onUpdateDraft { it.copy(waterGlasses = (it.waterGlasses + 1L).coerceAtMost(30L)) } },
                                canDecrement = draft.waterGlasses > 0L
                            )
                        }

                        2 -> {
                            Text(
                                text = "How did you move your body?",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TrackerCatalog.exerciseTypes.forEach { ex ->
                                    val selected = draft.exerciseType.equals(ex, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateDraft {
                                                it.copy(
                                                    exerciseType = if (selected) "" else ex,
                                                    exerciseMinutes = if (!selected && it.exerciseMinutes == 0L && ex != "Rest") 30L else it.exerciseMinutes
                                                )
                                            }
                                        },
                                        label = { Text(ex) }
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TrackerCatalog.exerciseQuickMinutes.forEach { mins ->
                                    FilterChip(
                                        selected = draft.exerciseMinutes == mins,
                                        onClick = { onUpdateDraft { it.copy(exerciseMinutes = mins) } },
                                        label = { Text("${mins}m") }
                                    )
                                }
                            }
                            MetricStepperRow(
                                label = "Exercise minutes",
                                valueText = "${draft.exerciseMinutes} min",
                                onDecrement = { onUpdateDraft { it.copy(exerciseMinutes = (it.exerciseMinutes - 5L).coerceAtLeast(0L)) } },
                                onIncrement = { onUpdateDraft { it.copy(exerciseMinutes = (it.exerciseMinutes + 5L).coerceAtMost(600L)) } },
                                canDecrement = draft.exerciseMinutes > 0L
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TrackerCatalog.stepsQuickPresets.forEach { preset ->
                                    FilterChip(
                                        selected = draft.stepsCount == preset,
                                        onClick = { onUpdateDraft { it.copy(stepsCount = preset) } },
                                        label = { Text("${preset / 1000}k steps") }
                                    )
                                }
                            }
                            MetricStepperRow(
                                label = "Steps",
                                valueText = "%,d".format(draft.stepsCount),
                                supportingText = "Goal: ${"%,d".format(profile.stepsGoal)} steps",
                                onDecrement = { onUpdateDraft { it.copy(stepsCount = (it.stepsCount - 1000L).coerceAtLeast(0L)) } },
                                onIncrement = { onUpdateDraft { it.copy(stepsCount = (it.stepsCount + 1000L).coerceAtMost(200000L)) } },
                                canDecrement = draft.stepsCount > 0L
                            )
                        }

                        3 -> {
                            Text(
                                text = "Where did your attention go?",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TrackerCatalog.readingQuickMinutes.forEach { mins ->
                                    FilterChip(
                                        selected = draft.readingMinutes == mins,
                                        onClick = { onUpdateDraft { it.copy(readingMinutes = mins) } },
                                        label = { Text("${mins}m read") }
                                    )
                                }
                            }
                            MetricStepperRow(
                                label = "Reading",
                                valueText = "${draft.readingMinutes} min",
                                supportingText = "Goal: ${profile.readingGoalMinutes} min",
                                onDecrement = { onUpdateDraft { it.copy(readingMinutes = (it.readingMinutes - 5L).coerceAtLeast(0L)) } },
                                onIncrement = { onUpdateDraft { it.copy(readingMinutes = (it.readingMinutes + 5L).coerceAtMost(600L)) } },
                                canDecrement = draft.readingMinutes > 0L
                            )
                            OutlinedTextField(
                                value = draft.bookTitle,
                                onValueChange = { v -> onUpdateDraft { it.copy(bookTitle = v.take(120)) } },
                                label = { Text("Book or article") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TrackerCatalog.screenQuickMinutes.forEach { mins ->
                                    FilterChip(
                                        selected = draft.screenTimeMinutes == mins,
                                        onClick = { onUpdateDraft { it.copy(screenTimeMinutes = mins) } },
                                        label = { Text("${formatDurationMinutes(mins)} screen") }
                                    )
                                }
                            }
                            MetricStepperRow(
                                label = "Screen time",
                                valueText = formatDurationMinutes(draft.screenTimeMinutes),
                                supportingText = "Limit: ${formatDurationMinutes(profile.screenTimeLimitMinutes)}",
                                onDecrement = { onUpdateDraft { it.copy(screenTimeMinutes = (it.screenTimeMinutes - 15L).coerceAtLeast(0L)) } },
                                onIncrement = { onUpdateDraft { it.copy(screenTimeMinutes = (it.screenTimeMinutes + 15L).coerceAtMost(1440L)) } },
                                canDecrement = draft.screenTimeMinutes > 0L
                            )
                            MetricStepperRow(
                                label = "Deep focus",
                                valueText = formatDurationMinutes(draft.focusMinutes),
                                onDecrement = { onUpdateDraft { it.copy(focusMinutes = (it.focusMinutes - 15L).coerceAtLeast(0L)) } },
                                onIncrement = { onUpdateDraft { it.copy(focusMinutes = (it.focusMinutes + 15L).coerceAtMost(960L)) } },
                                canDecrement = draft.focusMinutes > 0L
                            )
                        }

                        4 -> {
                            Text(
                                text = "Check in on your recurring goals",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            if (activeGoals.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No goals are scheduled for this date. You can create daily, weekly, monthly, or custom goals anytime in Journal or Routines.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            } else {
                                activeGoals.forEach { status ->
                                    GoalCheckInRow(
                                        status = status,
                                        onToggle = { onToggleGoal(status.goal) },
                                        onAdjust = { delta -> onAdjustGoal(status.goal, delta) }
                                    )
                                }
                            }
                        }

                        5 -> {
                            Text(
                                text = "Habits, medicine & spending",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            if (activeHabits.isNotEmpty()) {
                                Text("Habits", style = MaterialTheme.typography.titleSmall)
                                activeHabits.forEach { habit ->
                                    val done = habit.id in draft.completedHabitIds
                                    GuidedCheckChip(
                                        label = habit.name,
                                        checked = done,
                                        onClick = { onToggleHabit(habit.id) }
                                    )
                                }
                            }
                            if (activeMeds.isNotEmpty()) {
                                Text("Medicine & Supplements", style = MaterialTheme.typography.titleSmall)
                                activeMeds.forEach { med ->
                                    val taken = med.id in draft.takenMedicineIds
                                    GuidedCheckChip(
                                        label = "${med.name} ${if (med.dosage.isNotBlank()) "(${med.dosage})" else ""}",
                                        checked = taken,
                                        onClick = { onToggleMedicine(med.id) }
                                    )
                                }
                            }
                            SpendingTrackerContent(
                                draft = draft,
                                profile = profile,
                                onAddExpense = onAddExpense,
                                onRemoveExpense = onRemoveExpense,
                                onUpdateSpendingNote = { note -> onUpdateDraft { it.copy(spendingNote = note) } }
                            )
                        }

                        else -> {
                            val prompt = draft.promptQuestion.ifBlank { DateUtils.dailyPromptFor(dateKey) }
                            Text(
                                text = "Close the page with a thought",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "“$prompt”",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            OutlinedTextField(
                                value = draft.journalText,
                                onValueChange = { v -> onUpdateDraft { it.copy(journalText = v.take(5000)) } },
                                label = { Text("Reflection") },
                                minLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draft.highlightText,
                                onValueChange = { v -> onUpdateDraft { it.copy(highlightText = v.take(300)) } },
                                label = { Text("Highlight of the day") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draft.gratitudeText,
                                onValueChange = { v -> onUpdateDraft { it.copy(gratitudeText = v.take(500)) } },
                                label = { Text("Grateful for") },
                                minLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Footer Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { if (stepIndex > 0) stepIndex-- else onDismiss() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("guided_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (stepIndex > 0) "Back" else "Cancel")
                }

                Button(
                    onClick = {
                        if (stepIndex < totalSteps - 1) {
                            stepIndex++
                        } else {
                            onFinishAndSave()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("guided_next_button")
                ) {
                    Text(if (stepIndex < totalSteps - 1) "Next Prompt" else "Finish & Save")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun GuidedCheckChip(
    label: String,
    checked: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, style = MaterialTheme.typography.titleSmall)
        }
    }
}
