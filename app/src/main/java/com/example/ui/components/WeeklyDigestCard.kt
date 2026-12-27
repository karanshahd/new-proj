package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CorrelationInsight
import com.example.data.CorrelationTone
import com.example.data.WeeklyDigestSummary
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.abs

@Composable
fun WeeklyDigestCard(
    digest: WeeklyDigestSummary,
    onOpenDateInJournal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_digest_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoGraph,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Weekly Digest & Patterns",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Last 7 days vs prior week • ${digest.loggedDaysLast7}/7 logged",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (digest.bestDayDateKey != null && digest.bestDaySummary.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onOpenDateInJournal(digest.bestDayDateKey) }
                            .testTag("weekly_digest_best_day_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = digest.bestDaySummary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 4-column 7-day comparison strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DigestDeltaPill(
                    label = "Mood",
                    value = if (digest.avgMoodLast7 > 0.0) "${"%.1f".format(digest.avgMoodLast7)}" else "—",
                    deltaText = digest.moodDelta?.let {
                        "${if (it >= 0) "+" else ""}${"%.1f".format(it)}"
                    },
                    isPositive = (digest.moodDelta ?: 0.0) >= 0.0,
                    modifier = Modifier.weight(1f)
                )
                DigestDeltaPill(
                    label = "Sleep",
                    value = if (digest.avgSleepLast7 > 0.0) "${"%.1f".format(digest.avgSleepLast7)}h" else "—",
                    deltaText = digest.sleepDelta?.let {
                        "${if (it >= 0) "+" else ""}${"%.1f".format(it)}h"
                    },
                    isPositive = (digest.sleepDelta ?: 0.0) >= 0.0,
                    modifier = Modifier.weight(1f)
                )
                DigestDeltaPill(
                    label = "Steps",
                    value = if (digest.avgStepsLast7 > 0) {
                        if (digest.avgStepsLast7 >= 1000) "${"%.1f".format(digest.avgStepsLast7 / 1000.0)}k"
                        else "${digest.avgStepsLast7}"
                    } else "—",
                    deltaText = digest.stepsDelta?.let { d ->
                        val sign = if (d >= 0) "+" else "-"
                        val absVal = abs(d)
                        if (absVal >= 1000) "$sign${"%.1f".format(absVal / 1000.0)}k" else "$sign$absVal"
                    },
                    isPositive = (digest.stepsDelta ?: 0) >= 0,
                    modifier = Modifier.weight(1f)
                )
                DigestDeltaPill(
                    label = "Habits",
                    value = "${digest.habitRateLast7}%",
                    deltaText = digest.habitDelta?.let { "${if (it >= 0) "+" else ""}$it%" },
                    isPositive = (digest.habitDelta ?: 0) >= 0,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Personal Correlations
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Insights,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "PERSONAL CORRELATIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (digest.correlations.isEmpty()) {
                val remaining = (4 - digest.totalLoggedEntries).coerceAtLeast(1)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (digest.totalLoggedEntries < 4) {
                            "Log $remaining more day${if (remaining == 1) "" else "s"} with mood, sleep, steps, or weather to uncover your personal patterns automatically."
                        } else {
                            "Your metrics are balanced so far! Keep logging sleep, steps, mood, and weather to reveal stronger correlations."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    digest.correlations.forEach { corr ->
                        CorrelationRow(insight = corr)
                    }
                }
            }
        }
    }
}

@Composable
private fun DigestDeltaPill(
    label: String,
    value: String,
    deltaText: String?,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (deltaText != null) {
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    maxLines = 1
                )
            } else {
                Text(
                    text = "7d avg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CorrelationRow(insight: CorrelationInsight) {
    val badgeBg = when (insight.tone) {
        CorrelationTone.POSITIVE -> MaterialTheme.colorScheme.primaryContainer
        CorrelationTone.CAUTION -> MaterialTheme.colorScheme.errorContainer
        CorrelationTone.NEUTRAL -> MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeFg = when (insight.tone) {
        CorrelationTone.POSITIVE -> MaterialTheme.colorScheme.onPrimaryContainer
        CorrelationTone.CAUTION -> MaterialTheme.colorScheme.onErrorContainer
        CorrelationTone.NEUTRAL -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = insight.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(shape = CircleShape, color = badgeBg) {
                    Text(
                        text = insight.deltaChip,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = insight.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = insight.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
