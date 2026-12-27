package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CelebrationMilestone
import com.example.data.CelebrationType
import com.example.data.DateUtils
import com.example.data.UpcomingCelebration
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

fun celebrationIconFor(type: CelebrationType): ImageVector = when (type) {
    CelebrationType.BIRTHDAY -> Icons.Rounded.Cake
    CelebrationType.ANNIVERSARY -> Icons.Rounded.Favorite
    CelebrationType.LIFE_GOAL -> Icons.Rounded.Flag
    CelebrationType.ACHIEVEMENT -> Icons.Rounded.EmojiEvents
    CelebrationType.SPECIAL_DAY -> Icons.Rounded.Star
}

fun celebrationAccentFor(type: CelebrationType): Color = when (type) {
    CelebrationType.BIRTHDAY -> Color(0xFFEC4899)
    CelebrationType.ANNIVERSARY -> Color(0xFFE11D48)
    CelebrationType.LIFE_GOAL -> Color(0xFF7C3AED)
    CelebrationType.ACHIEVEMENT -> Color(0xFFD97706)
    CelebrationType.SPECIAL_DAY -> Color(0xFF0EA5E9)
}

@Composable
fun CelebrationBannerCard(
    upcomingCelebrations: List<UpcomingCelebration>,
    onCelebrateClick: () -> Unit,
    onOpenCelebrations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lead = upcomingCelebrations.firstOrNull() ?: return
    val type = CelebrationType.fromRaw(lead.milestone.type)
    val accent = celebrationAccentFor(type)
    val extraCount = (upcomingCelebrations.size - 1).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable { onOpenCelebrations() }
            .testTag("celebration_banner_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.22f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = celebrationIconFor(type),
                        contentDescription = type.label,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (lead.isToday) {
                        "CELEBRATING TODAY • ${type.shortLabel.uppercase()}"
                    } else if (lead.daysUntil == 1) {
                        "TOMORROW • ${type.shortLabel.uppercase()}"
                    } else {
                        "IN ${lead.daysUntil} DAYS • ${type.shortLabel.uppercase()}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = lead.milestone.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (extraCount > 0) {
                    Text(
                        text = "+$extraCount more upcoming celebration${if (extraCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onCelebrateClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("celebrate_burst_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Celebration,
                    contentDescription = "Celebrate with confetti",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (lead.isToday) "Yay!" else "Cheers",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val color: Color,
    val sizeDp: Float,
    val spinSpeed: Float,
    val originXFraction: Float
)

@Composable
fun ConfettiBurstOverlay(
    triggerNonce: Int,
    modifier: Modifier = Modifier
) {
    if (triggerNonce <= 0) return

    val progress = remember { Animatable(1f) }
    val particles = remember(triggerNonce) {
        val rng = Random(triggerNonce * 9973 + 42)
        val colors = listOf(
            Color(0xFFEC4899),
            Color(0xFFF59E0B),
            Color(0xFF10B981),
            Color(0xFF3B82F6),
            Color(0xFF8B5CF6),
            Color(0xFFEF4444),
            Color(0xFF14B8A6)
        )
        List(64) {
            ConfettiParticle(
                angleRad = (rng.nextFloat() * Math.PI.toFloat() * 1.15f) - (Math.PI.toFloat() * 0.075f),
                speed = 0.45f + rng.nextFloat() * 0.95f,
                color = colors[it % colors.size],
                sizeDp = 6f + rng.nextFloat() * 6f,
                spinSpeed = (rng.nextFloat() - 0.5f) * 720f,
                originXFraction = 0.2f + rng.nextFloat() * 0.6f
            )
        }
    }

    LaunchedEffect(triggerNonce) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1900, easing = LinearEasing)
        )
    }

    val t = progress.value
    if (t >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val alpha = if (t < 0.7f) 1f else ((1f - t) / 0.3f).coerceIn(0f, 1f)
        val gravity = size.height * 0.95f
        particles.forEach { p ->
            val startX = size.width * p.originXFraction
            val startY = size.height * 0.22f
            val vx = cos(p.angleRad) * size.width * 0.48f * p.speed
            val vy = -sin(p.angleRad) * size.height * 0.34f * p.speed
            val x = startX + vx * t
            val y = startY + vy * t + 0.5f * gravity * t * t
            val pxSize = p.sizeDp.dp.toPx()
            rotate(degrees = p.spinSpeed * t, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(x - pxSize / 2f, y - pxSize * 0.3f),
                    size = Size(pxSize, pxSize * 0.6f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CelebrationEditorDialog(
    initial: CelebrationMilestone?,
    onDismiss: () -> Unit,
    onSave: (CelebrationMilestone) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var selectedType by remember(initial) {
        mutableStateOf(
            if (initial != null) CelebrationType.fromRaw(initial.type) else CelebrationType.BIRTHDAY
        )
    }
    var dateKey by remember(initial) { mutableStateOf(initial?.dateKey ?: DateUtils.todayKey()) }
    var repeatsYearly by remember(initial) {
        mutableStateOf(initial?.repeatsYearly ?: selectedType.defaultRepeatsYearly)
    }
    var isAchieved by remember(initial) { mutableStateOf(initial?.isAchieved ?: false) }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }

    val dateValid = remember(dateKey) { Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey.trim()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Celebration or Milestone" else "Edit Milestone",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Type",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CelebrationType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = {
                                selectedType = t
                                if (initial == null) {
                                    repeatsYearly = t.defaultRepeatsYearly
                                }
                            },
                            label = { Text(t.shortLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = celebrationIconFor(t),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("Title (e.g. Mom's Birthday, Run Marathon)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("celebration_title_input")
                )

                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    isError = dateKey.isNotBlank() && !dateValid,
                    supportingText = {
                        Text(
                            if (dateValid) "Format OK • e.g. ${DateUtils.todayKey()}"
                            else "Use YYYY-MM-DD format"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("celebration_date_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Repeats every year",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Great for birthdays & anniversaries",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = repeatsYearly,
                        onCheckedChange = { repeatsYearly = it }
                    )
                }

                if (selectedType == CelebrationType.LIFE_GOAL || selectedType == CelebrationType.ACHIEVEMENT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Marked as achieved",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Earns +100 XP & confetti!",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isAchieved,
                            onCheckedChange = { isAchieved = it }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Memory, gift idea, or note (optional)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty() && dateValid) {
                        onSave(
                            (initial ?: CelebrationMilestone()).copy(
                                title = cleanTitle,
                                type = selectedType.name,
                                dateKey = dateKey.trim(),
                                repeatsYearly = repeatsYearly,
                                isAchieved = isAchieved,
                                note = note.trim()
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && dateValid,
                modifier = Modifier.testTag("save_celebration_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
