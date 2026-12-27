package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.SpendingCategory
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MoodGood
import com.example.ui.theme.MoodLow
import com.example.ui.theme.MoodRadiant
import com.example.ui.theme.MoodRough
import com.example.ui.theme.MoodSteady
import kotlin.math.abs
import kotlin.math.roundToLong

fun moodColorFor(score: Long): Color = when (score) {
    5L -> MoodRadiant
    4L -> MoodGood
    3L -> MoodSteady
    2L -> MoodLow
    1L -> MoodRough
    else -> Color.Gray
}

fun moodLabelFor(score: Long): String = when (score) {
    5L -> "Radiant"
    4L -> "Good"
    3L -> "Steady"
    2L -> "Low"
    1L -> "Rough"
    else -> "Not logged"
}

fun spendingCategoryColor(category: SpendingCategory): Color = when (category) {
    SpendingCategory.FOOD -> Color(0xFFB55D3D)       // Terracotta Clay
    SpendingCategory.GROCERIES -> Color(0xFF3E7A56)  // Botanical Leaf
    SpendingCategory.TRANSPORT -> Color(0xFF456D8E)  // Slate Blue
    SpendingCategory.BILLS -> Color(0xFF7B5B8D)      // Dusk Plum
    SpendingCategory.SHOPPING -> Color(0xFFC2822E)   // Warm Ochre
    SpendingCategory.HEALTH -> Color(0xFF2F7E74)     // Eucalyptus Teal
    SpendingCategory.FUN -> Color(0xFFC95A72)        // Rose Clay
    SpendingCategory.OTHER -> Color(0xFF7A7268)      // Warm Stone
}

fun formatCurrency(
    amount: Double,
    symbol: String = "₹",
    showDecimals: Boolean = false
): String {
    val cleanSym = symbol.ifBlank { "₹" }
    val negative = amount < 0
    val absVal = abs(amount)
    val prefix = if (negative) "-$cleanSym" else cleanSym

    val whole = if (showDecimals) absVal.toLong() else absVal.roundToLong()
    val formattedWhole = if (cleanSym == "₹") {
        formatIndianInteger(whole)
    } else {
        "%,d".format(whole)
    }

    return if (showDecimals) {
        val decimals = ((absVal - whole) * 100.0).roundToLong().coerceIn(0L, 99L)
        "$prefix$formattedWhole.%02d".format(decimals)
    } else {
        "$prefix$formattedWhole"
    }
}

fun formatCompactCurrency(amount: Double, symbol: String = "₹"): String {
    val cleanSym = symbol.ifBlank { "₹" }
    val absVal = abs(amount)
    return when {
        absVal >= 100_000.0 && cleanSym == "₹" -> "$cleanSym${"%.1f".format(absVal / 100_000.0)}L"
        absVal >= 1_000.0 -> {
            val k = absVal / 1_000.0
            if (k >= 10.0) "$cleanSym${k.roundToLong()}k" else "$cleanSym${"%.1f".format(k)}k"
        }
        else -> "$cleanSym${absVal.roundToLong()}"
    }
}

private fun formatIndianInteger(value: Long): String {
    val digits = value.toString()
    if (digits.length <= 3) return digits
    val lastThree = digits.takeLast(3)
    val remaining = digits.dropLast(3)
    val grouped = StringBuilder()
    var rem = remaining
    while (rem.length > 2) {
        grouped.insert(0, ",${rem.takeLast(2)}")
        rem = rem.dropLast(2)
    }
    if (rem.isNotEmpty()) {
        grouped.insert(0, rem)
    }
    return "$grouped,$lastThree"
}

@Composable
fun JournalPromptCard(
    chapterNumber: String,
    title: String,
    promptSubtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
    expanded: Boolean = true,
    onToggleExpand: (() -> Unit)? = null,
    headerTestTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onToggleExpand != null) {
                            Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onToggleExpand)
                                .then(if (headerTestTag != null) Modifier.testTag(headerTestTag) else Modifier)
                                .padding(vertical = 4.dp)
                        } else {
                            Modifier.padding(vertical = 4.dp)
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = chapterNumber.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!trailingBadge.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = trailingBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (onToggleExpand != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = promptSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    content()
                }
            }
        }
    }
}

@Composable
fun FivePointScaleSelector(
    label: String,
    selectedValue: Long,
    labels: List<Pair<Long, String>>,
    onSelect: (Long) -> Unit,
    accentColorProvider: ((Long) -> Color)? = null,
    testTagPrefix: String = "scale"
) {
    val defaultAccent = MaterialTheme.colorScheme.primary
    val colorFor: (Long) -> Color = accentColorProvider ?: { defaultAccent }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            val currentLabel = labels.firstOrNull { it.first == selectedValue }?.second ?: "Tap to log"
            Text(
                text = currentLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (selectedValue > 0) colorFor(selectedValue) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            labels.forEach { (value, text) ->
                val selected = selectedValue == value
                val accent = colorFor(value)
                val bg by animateColorAsState(
                    targetValue = if (selected) accent else MaterialTheme.colorScheme.surface,
                    label = "scaleBg"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "scaleFg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .border(
                            width = 1.dp,
                            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelect(if (selected) 0L else value) }
                        .testTag("${testTagPrefix}_$value")
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = value.toString(),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = fg,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = fg,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MetricStepperRow(
    label: String,
    valueText: String,
    supportingText: String? = null,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean = true,
    canIncrement: Boolean = true,
    testTagPrefix: String = "stepper"
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!supportingText.isNullOrBlank()) {
                    Text(
                        text = supportingText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    modifier = Modifier.testTag("${testTagPrefix}_minus")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease $label",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                IconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    modifier = Modifier.testTag("${testTagPrefix}_plus")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase $label",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

fun formatDurationMinutes(minutes: Long): String {
    if (minutes <= 0L) return "0m"
    val hrs = minutes / 60
    val mins = minutes % 60
    return when {
        hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
        hrs > 0 -> "${hrs}h"
        else -> "${mins}m"
    }
}
