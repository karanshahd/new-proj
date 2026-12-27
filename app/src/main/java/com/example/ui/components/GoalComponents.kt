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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.GoalCategory
import com.example.data.GoalDayStatus
import com.example.data.GoalItem
import com.example.data.GoalPriority
import com.example.data.GoalRecurrence
import com.example.data.GoalScheduleEngine
import com.example.data.GoalTrackingType
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.UUID

fun goalPriorityColor(priority: GoalPriority): Color = when (priority) {
    GoalPriority.HIGH -> Color(0xFFB55D3D)
    GoalPriority.MEDIUM -> Color(0xFF3E7A56)
    GoalPriority.LOW -> Color(0xFF6B7B8C)
}

@Composable
fun GoalCheckInRow(
    status: GoalDayStatus,
    onToggle: () -> Unit,
    onAdjust: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val goal = status.goal
    val trackingType = GoalTrackingType.fromRaw(goal.trackingType)
    val priority = GoalPriority.fromRaw(goal.priority)
    val category = GoalCategory.fromRaw(goal.category)
    val isStepperGoal = trackingType != GoalTrackingType.CHECKBOX || status.targetValue > 1.0
    val step = goal.stepValue.coerceAtLeast(1.0)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (status.isCompleted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (status.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!isStepperGoal) Modifier.clickable(onClick = onToggle) else Modifier
            )
            .testTag("goal_checkin_${goal.id}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier.testTag("goal_toggle_${goal.id}")
                ) {
                    Icon(
                        imageVector = if (status.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (status.isCompleted) "Completed ${goal.title}" else "Mark ${goal.title} done",
                        tint = if (status.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(goalPriorityColor(priority))
                        )
                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${category.label} • ${GoalScheduleEngine.formatScheduleSummary(goal)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isStepperGoal) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onAdjust(-step) },
                            enabled = status.todayValue > 0.0,
                            modifier = Modifier.testTag("goal_minus_${goal.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Decrease ${goal.title}",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onAdjust(step) },
                            modifier = Modifier.testTag("goal_plus_${goal.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add progress to ${goal.title}",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isStepperGoal || status.periodLabel != "today") {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${GoalScheduleEngine.formatProgressValue(status.periodValue, goal)} / ${GoalScheduleEngine.formatProgressValue(status.targetValue, goal)} ${status.periodLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (status.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (status.periodLabel != "today" && status.todayValue > 0.0) {
                        Text(
                            text = "+${GoalScheduleEngine.formatProgressValue(status.todayValue, goal)} today",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { status.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalEditorDialog(
    initialGoal: GoalItem? = null,
    onDismiss: () -> Unit,
    onSave: (GoalItem) -> Unit
) {
    var title by remember { mutableStateOf(initialGoal?.title.orEmpty()) }
    var description by remember { mutableStateOf(initialGoal?.description.orEmpty()) }
    var category by remember { mutableStateOf(GoalCategory.fromRaw(initialGoal?.category ?: GoalCategory.PERSONAL.name)) }
    var priority by remember { mutableStateOf(GoalPriority.fromRaw(initialGoal?.priority ?: GoalPriority.MEDIUM.name)) }
    var recurrence by remember { mutableStateOf(GoalRecurrence.fromRaw(initialGoal?.recurrence ?: GoalRecurrence.DAILY.name)) }
    var intervalDays by remember { mutableIntStateOf(initialGoal?.intervalDays?.coerceAtLeast(1) ?: 1) }
    var daysOfWeek by remember {
        mutableStateOf(initialGoal?.daysOfWeek?.ifEmpty { listOf(2, 4, 6) } ?: listOf(2, 4, 6))
    }
    var daysOfMonth by remember {
        mutableStateOf(initialGoal?.daysOfMonth?.ifEmpty { listOf(1) } ?: listOf(1))
    }
    var includeLastDayOfMonth by remember { mutableStateOf(initialGoal?.includeLastDayOfMonth ?: false) }
    var monthsOfYear by remember {
        mutableStateOf(initialGoal?.monthsOfYear?.ifEmpty { listOf(3, 6, 9, 12) } ?: listOf(3, 6, 9, 12))
    }
    var restrictSpecificMonthsByDay by remember {
        mutableStateOf(
            initialGoal != null &&
                GoalRecurrence.fromRaw(initialGoal.recurrence) == GoalRecurrence.SPECIFIC_MONTHS &&
                (initialGoal.daysOfMonth.isNotEmpty() || initialGoal.includeLastDayOfMonth)
        )
    }
    var trackingType by remember { mutableStateOf(GoalTrackingType.fromRaw(initialGoal?.trackingType ?: GoalTrackingType.CHECKBOX.name)) }
    var targetInput by remember {
        mutableStateOf(GoalScheduleEngine.formatCleanNumber(initialGoal?.targetValue ?: 1.0))
    }
    var stepInput by remember {
        mutableStateOf(GoalScheduleEngine.formatCleanNumber(initialGoal?.stepValue ?: 1.0))
    }
    var unitInput by remember { mutableStateOf(initialGoal?.unit.orEmpty()) }

    val parsedTarget = (targetInput.toDoubleOrNull() ?: 1.0).coerceIn(1.0, 100_000.0)
    val parsedStep = (stepInput.toDoubleOrNull() ?: 1.0).coerceIn(0.5, 10_000.0)

    val previewGoal = GoalItem(
        id = initialGoal?.id ?: UUID.randomUUID().toString(),
        title = title.trim().ifEmpty { "Untitled goal" },
        description = description.trim(),
        category = category.name,
        priority = priority.name,
        recurrence = recurrence.name,
        intervalDays = if (recurrence == GoalRecurrence.DAILY) intervalDays else 1,
        daysOfWeek = if (recurrence == GoalRecurrence.DAYS_OF_WEEK) daysOfWeek else emptyList(),
        daysOfMonth = when (recurrence) {
            GoalRecurrence.DAYS_OF_MONTH -> daysOfMonth
            GoalRecurrence.SPECIFIC_MONTHS -> if (restrictSpecificMonthsByDay) daysOfMonth else emptyList()
            else -> emptyList()
        },
        includeLastDayOfMonth = when (recurrence) {
            GoalRecurrence.DAYS_OF_MONTH -> includeLastDayOfMonth
            GoalRecurrence.SPECIFIC_MONTHS -> restrictSpecificMonthsByDay && includeLastDayOfMonth
            else -> false
        },
        monthsOfYear = if (recurrence == GoalRecurrence.SPECIFIC_MONTHS) monthsOfYear else emptyList(),
        trackingType = trackingType.name,
        targetValue = if (trackingType == GoalTrackingType.CHECKBOX &&
            recurrence != GoalRecurrence.WEEKLY &&
            recurrence != GoalRecurrence.MONTHLY &&
            recurrence != GoalRecurrence.SPECIFIC_MONTHS
        ) 1.0 else parsedTarget,
        stepValue = if (trackingType == GoalTrackingType.CHECKBOX) 1.0 else parsedStep,
        unit = if (trackingType == GoalTrackingType.DURATION) "min" else unitInput.trim(),
        startDateKey = initialGoal?.startDateKey ?: DateUtils.todayKey(),
        active = initialGoal?.active ?: true,
        createdAtMillis = initialGoal?.createdAtMillis ?: System.currentTimeMillis()
    )

    val canSave = title.isNotBlank() && when (recurrence) {
        GoalRecurrence.DAYS_OF_WEEK -> daysOfWeek.isNotEmpty()
        GoalRecurrence.DAYS_OF_MONTH -> daysOfMonth.isNotEmpty() || includeLastDayOfMonth
        GoalRecurrence.SPECIFIC_MONTHS -> monthsOfYear.isNotEmpty()
        else -> true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (initialGoal == null) "New Recurring Goal" else "Edit Goal")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Goal title") },
                    placeholder = { Text("e.g., Workout, Read 20 pages, Pay bills") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_dialog_title")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(160) },
                    label = { Text("Note or motivation (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category & Priority
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GoalCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Text("Priority", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) }
                        )
                    }
                }

                // Recurrence Grain Selector
                Text("Recurrence Schedule", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GoalRecurrence.entries.forEach { rec ->
                        FilterChip(
                            selected = recurrence == rec,
                            onClick = {
                                recurrence = rec
                                if ((rec == GoalRecurrence.WEEKLY || rec == GoalRecurrence.MONTHLY) && targetInput == "1") {
                                    targetInput = if (rec == GoalRecurrence.WEEKLY) "3" else "8"
                                }
                            },
                            label = { Text(rec.shortLabel) },
                            modifier = Modifier.testTag("goal_rec_${rec.name.lowercase()}")
                        )
                    }
                }

                // Recurrence-specific fine grain controls
                when (recurrence) {
                    GoalRecurrence.DAILY -> {
                        Text("Repeat interval", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(1 to "Every day", 2 to "Every 2d", 3 to "Every 3d", 4 to "Every 4d", 5 to "Every 5d").forEach { (days, label) ->
                                FilterChip(
                                    selected = intervalDays == days,
                                    onClick = { intervalDays = days },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    GoalRecurrence.WEEKLY -> {
                        Text(
                            text = "Appears in your daily check-in all week and sums your progress toward the weekly target.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    GoalRecurrence.DAYS_OF_WEEK -> {
                        Text("Pick days of the week", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val dayPairs = listOf(1 to "S", 2 to "M", 3 to "T", 4 to "W", 5 to "T", 6 to "F", 7 to "S")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            dayPairs.forEach { (dayNum, letter) ->
                                val selected = dayNum in daysOfWeek
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            daysOfWeek = if (selected) daysOfWeek - dayNum else (daysOfWeek + dayNum).sorted()
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssistChip(onClick = { daysOfWeek = listOf(2, 3, 4, 5, 6) }, label = { Text("Weekdays") })
                            AssistChip(onClick = { daysOfWeek = listOf(1, 7) }, label = { Text("Weekends") })
                            AssistChip(onClick = { daysOfWeek = listOf(2, 4, 6) }, label = { Text("M / W / F") })
                            AssistChip(onClick = { daysOfWeek = listOf(3, 5) }, label = { Text("Tu / Th") })
                        }
                    }

                    GoalRecurrence.MONTHLY -> {
                        Text(
                            text = "Appears in your daily check-in all month and tracks total monthly progress.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    GoalRecurrence.DAYS_OF_MONTH -> {
                        DayOfMonthSelector(
                            selectedDays = daysOfMonth,
                            includeLastDay = includeLastDayOfMonth,
                            onToggleDay = { d ->
                                daysOfMonth = if (d in daysOfMonth) daysOfMonth - d else (daysOfMonth + d).sorted()
                            },
                            onToggleLastDay = { includeLastDayOfMonth = !includeLastDayOfMonth },
                            onPreset = { presetDays, lastDay ->
                                daysOfMonth = presetDays
                                includeLastDayOfMonth = lastDay
                            }
                        )
                    }

                    GoalRecurrence.SPECIFIC_MONTHS -> {
                        Text("Pick months of the year", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            (1..12).forEach { m ->
                                val selected = m in monthsOfYear
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        monthsOfYear = if (selected) monthsOfYear - m else (monthsOfYear + m).sorted()
                                    },
                                    label = { Text(DateUtils.monthShortName(m - 1)) }
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssistChip(onClick = { monthsOfYear = listOf(3, 6, 9, 12) }, label = { Text("Quarterly") })
                            AssistChip(onClick = { monthsOfYear = listOf(1, 7) }, label = { Text("Half-Yearly") })
                            AssistChip(onClick = { monthsOfYear = listOf(1) }, label = { Text("Jan Only") })
                        }
                        FilterChip(
                            selected = restrictSpecificMonthsByDay,
                            onClick = { restrictSpecificMonthsByDay = !restrictSpecificMonthsByDay },
                            label = { Text(if (restrictSpecificMonthsByDay) "Specific day(s) in those months" else "Any day during selected months") }
                        )
                        if (restrictSpecificMonthsByDay) {
                            DayOfMonthSelector(
                                selectedDays = daysOfMonth,
                                includeLastDay = includeLastDayOfMonth,
                                onToggleDay = { d ->
                                    daysOfMonth = if (d in daysOfMonth) daysOfMonth - d else (daysOfMonth + d).sorted()
                                },
                                onToggleLastDay = { includeLastDayOfMonth = !includeLastDayOfMonth },
                                onPreset = { presetDays, lastDay ->
                                    daysOfMonth = presetDays
                                    includeLastDayOfMonth = lastDay
                                }
                            )
                        }
                    }
                }

                // Tracking Measurement Grain
                Text("How to track progress", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoalTrackingType.entries.forEach { t ->
                        FilterChip(
                            selected = trackingType == t,
                            onClick = {
                                trackingType = t
                                when (t) {
                                    GoalTrackingType.DURATION -> {
                                        if (targetInput == "1") targetInput = "30"
                                        stepInput = "15"
                                        unitInput = "min"
                                    }
                                    GoalTrackingType.COUNT -> {
                                        if (targetInput == "1") targetInput = "10"
                                        stepInput = "1"
                                    }
                                    GoalTrackingType.CHECKBOX -> {
                                        stepInput = "1"
                                        unitInput = ""
                                    }
                                }
                            },
                            label = { Text(t.label) }
                        )
                    }
                }

                val showTargetInputs = trackingType != GoalTrackingType.CHECKBOX ||
                    recurrence == GoalRecurrence.WEEKLY ||
                    recurrence == GoalRecurrence.MONTHLY ||
                    (recurrence == GoalRecurrence.SPECIFIC_MONTHS && !restrictSpecificMonthsByDay)

                if (showTargetInputs) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetInput,
                            onValueChange = { targetInput = it.filter { c -> c.isDigit() || c == '.' }.take(7) },
                            label = {
                                Text(
                                    when (trackingType) {
                                        GoalTrackingType.DURATION -> "Target (min)"
                                        GoalTrackingType.COUNT -> "Target"
                                        GoalTrackingType.CHECKBOX -> "Times / period"
                                    }
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        if (trackingType == GoalTrackingType.COUNT) {
                            OutlinedTextField(
                                value = unitInput,
                                onValueChange = { unitInput = it.take(20) },
                                label = { Text("Unit") },
                                placeholder = { Text("pages, km") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (trackingType != GoalTrackingType.CHECKBOX) {
                        Text("Tap increment (+step)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val presets = if (trackingType == GoalTrackingType.DURATION) listOf("5", "10", "15", "30") else listOf("1", "5", "10", "25")
                            presets.forEach { p ->
                                FilterChip(
                                    selected = stepInput == p,
                                    onClick = { stepInput = p },
                                    label = { Text("+$p${if (trackingType == GoalTrackingType.DURATION) "m" else ""}") }
                                )
                            }
                        }
                    }
                }

                // Live Preview Banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "SCHEDULE PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = GoalScheduleEngine.formatScheduleSummary(previewGoal),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSave) {
                        onSave(previewGoal.copy(title = title.trim()))
                    }
                },
                enabled = canSave,
                modifier = Modifier.testTag("goal_dialog_save")
            ) {
                Text(if (initialGoal == null) "Add Goal" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayOfMonthSelector(
    selectedDays: List<Int>,
    includeLastDay: Boolean,
    onToggleDay: (Int) -> Unit,
    onToggleLastDay: () -> Unit,
    onPreset: (List<Int>, Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Pick day(s) of the month", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AssistChip(onClick = { onPreset(listOf(1), false) }, label = { Text("1st") })
            AssistChip(onClick = { onPreset(listOf(1, 15), false) }, label = { Text("1st & 15th") })
            AssistChip(onClick = { onPreset(emptyList(), true) }, label = { Text("Last day") })
        }
        (1..31).chunked(7).forEach { rowDays ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowDays.forEach { d ->
                    val selected = d in selectedDays
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onToggleDay(d) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = d.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                repeat(7 - rowDays.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        FilterChip(
            selected = includeLastDay,
            onClick = onToggleLastDay,
            label = { Text("Also trigger on last day of month (28/30/31)") }
        )
    }
}
