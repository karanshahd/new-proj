package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CategorySpendSummary
import com.example.data.DashboardBucket
import com.example.data.DashboardMetric
import com.example.data.DatedExpense
import com.example.data.DateUtils
import com.example.data.SpendingCategory
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun InteractiveMetricChartCard(
    buckets: List<DashboardBucket>,
    selectedMetric: DashboardMetric,
    currencySymbol: String,
    onSelectMetric: (DashboardMetric) -> Unit,
    onOpenDate: (String) -> Unit,
    onInspectMonth: (Int, Int) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val emptyBarColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val metricColor = when (selectedMetric) {
        DashboardMetric.SPENDING -> secondaryColor
        DashboardMetric.GOALS -> Color(0xFF2E7D6B)
        DashboardMetric.MOOD -> primaryColor
        DashboardMetric.ENERGY -> Color(0xFFC2822E)
        DashboardMetric.SLEEP -> Color(0xFF456D8E)
        DashboardMetric.STEPS -> Color(0xFF3E7A56)
        DashboardMetric.READING -> tertiaryColor
        DashboardMetric.SCREEN -> Color(0xFFC95A72)
        DashboardMetric.HABITS -> primaryColor
    }

    var selectedIndex by remember(buckets, selectedMetric) {
        val lastNonEmpty = buckets.indexOfLast { it.hasData }
        mutableIntStateOf(if (lastNonEmpty >= 0) lastNonEmpty else (buckets.lastIndex.coerceAtLeast(0)))
    }

    LaunchedEffect(buckets.size) {
        if (selectedIndex > buckets.lastIndex) {
            selectedIndex = buckets.lastIndex.coerceAtLeast(0)
        }
    }

    val selectedBucket = buckets.getOrNull(selectedIndex)
    val maxVal = remember(buckets, selectedMetric) {
        val rawMax = buckets.maxOfOrNull { it.value } ?: 0.0
        when (selectedMetric) {
            DashboardMetric.MOOD, DashboardMetric.ENERGY -> 5.0
            DashboardMetric.GOALS, DashboardMetric.HABITS -> 100.0
            DashboardMetric.SLEEP -> maxOf(10.0, rawMax)
            else -> if (rawMax <= 0.0) 1.0 else rawMax * 1.12
        }
    }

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
                Text(
                    text = "Interactive Explorer",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap any bar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Horizontal metric selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashboardMetric.entries.forEach { metric ->
                    FilterChip(
                        selected = metric == selectedMetric,
                        onClick = { onSelectMetric(metric) },
                        label = {
                            Text(
                                text = if (metric == DashboardMetric.SPENDING) "Spending ($currencySymbol)" else metric.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("chart_metric_${metric.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Selected Bucket Inspector Banner
            if (selectedBucket != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = metricColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedBucket.detailLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (selectedBucket.hasData) {
                                    formatMetricValue(selectedBucket.value, selectedMetric, currencySymbol)
                                } else {
                                    "No data logged"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = metricColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (selectedBucket.singleDateKey != null) {
                            TextButton(
                                onClick = { onOpenDate(selectedBucket.singleDateKey) },
                                modifier = Modifier.testTag("chart_open_day_button")
                            ) {
                                Text("Open Day")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        } else if (selectedBucket.yearMonth != null) {
                            val (yr, mo) = selectedBucket.yearMonth
                            TextButton(
                                onClick = { onInspectMonth(yr, mo) },
                                modifier = Modifier.testTag("chart_inspect_month_button")
                            ) {
                                Text("View Month")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Tappable Canvas Bar Chart
            if (buckets.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .pointerInput(buckets) {
                            detectTapGestures { offset ->
                                val count = buckets.size
                                if (count > 0 && size.width > 0) {
                                    val slotW = size.width.toFloat() / count.toFloat()
                                    val tappedIdx = (offset.x / slotW).toInt().coerceIn(0, count - 1)
                                    selectedIndex = tappedIdx
                                }
                            }
                        }
                        .testTag("dashboard_interactive_chart")
                ) {
                    val padTop = 10.dp.toPx()
                    val padBottom = 6.dp.toPx()
                    val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                    // 3 subtle horizontal guide lines
                    for (step in 0..2) {
                        val y = padTop + usableH * (step / 2f)
                        drawLine(
                            color = gridColor.copy(alpha = 0.7f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val count = buckets.size
                    val slotW = size.width / count.toFloat()
                    val gap = (slotW * 0.24f).coerceIn(2.dp.toPx(), 10.dp.toPx())
                    val barW = (slotW - gap).coerceAtLeast(3.dp.toPx())
                    val corner = CornerRadius(
                        x = (barW * 0.35f).coerceAtMost(8.dp.toPx()),
                        y = (barW * 0.35f).coerceAtMost(8.dp.toPx())
                    )

                    buckets.forEachIndexed { idx, bucket ->
                        val isSelected = idx == selectedIndex
                        val left = idx * slotW + gap / 2f

                        // Highlight column backdrop when selected
                        if (isSelected) {
                            drawRoundRect(
                                color = metricColor.copy(alpha = 0.10f),
                                topLeft = Offset(idx * slotW + 1.dp.toPx(), 0f),
                                size = Size((slotW - 2.dp.toPx()).coerceAtLeast(2f), size.height),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }

                        val fraction = if (bucket.hasData && maxVal > 0.0) {
                            (bucket.value / maxVal).toFloat().coerceIn(0.06f, 1f)
                        } else {
                            0.04f
                        }
                        val barH = usableH * fraction
                        val top = padTop + (usableH - barH)

                        val barColor = when {
                            !bucket.hasData -> emptyBarColor
                            isSelected -> metricColor
                            else -> metricColor.copy(alpha = 0.52f)
                        }

                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = corner
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Axis Labels (smart thinning when > 12 buckets)
                val labelStep = when {
                    buckets.size <= 12 -> 1
                    buckets.size <= 20 -> 2
                    else -> 5
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    buckets.forEachIndexed { idx, bucket ->
                        val show = idx == 0 || idx == buckets.lastIndex || idx == selectedIndex || idx % labelStep == 0
                        Text(
                            text = if (show) bucket.shortLabel else "",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (idx == selectedIndex) metricColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpendingBreakdownCard(
    totalSpending: Double,
    categorySpends: List<CategorySpendSummary>,
    recentExpenses: List<DatedExpense>,
    currencySymbol: String
) {
    var filterCategory by remember(categorySpends) { mutableStateOf<SpendingCategory?>(null) }
    val filteredExpenses = remember(recentExpenses, filterCategory) {
        if (filterCategory == null) recentExpenses
        else recentExpenses.filter { SpendingCategory.fromRaw(it.expense.category) == filterCategory }
    }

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
                Column {
                    Text(
                        text = "SPENDING BY CATEGORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Where your money went",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Text(
                    text = formatCurrency(totalSpending, currencySymbol),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (categorySpends.isEmpty() || totalSpending <= 0.0) {
                Text(
                    text = "No expenses recorded in this period. Log spending in your daily journal to see category breakdowns.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Stacked horizontal proportion bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(CircleShape)
                ) {
                    var startX = 0f
                    categorySpends.forEachIndexed { idx, summary ->
                        val ratio = (summary.totalAmount / totalSpending).toFloat().coerceIn(0f, 1f)
                        val segW = if (idx == categorySpends.lastIndex) {
                            (size.width - startX).coerceAtLeast(0f)
                        } else {
                            size.width * ratio
                        }
                        if (segW > 0f) {
                            drawRect(
                                color = spendingCategoryColor(summary.category),
                                topLeft = Offset(startX, 0f),
                                size = Size(segW, size.height)
                            )
                            startX += segW
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Interactive category filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterCategory == null,
                        onClick = { filterCategory = null },
                        label = { Text("All (${recentExpenses.size})") }
                    )
                    categorySpends.forEach { summary ->
                        val selected = filterCategory == summary.category
                        FilterChip(
                            selected = selected,
                            onClick = {
                                filterCategory = if (selected) null else summary.category
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(spendingCategoryColor(summary.category))
                                )
                            },
                            label = { Text("${summary.category.shortLabel} ${summary.sharePercent}%") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Category breakdown rows
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categorySpends.forEach { summary ->
                        val catColor = spendingCategoryColor(summary.category)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(catColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = summary.category.label,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${summary.itemCount} item${if (summary.itemCount == 1) "" else "s"} • ${summary.sharePercent}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = formatCurrency(summary.totalAmount, currencySymbol),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (filteredExpenses.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (filterCategory == null) {
                            "Recent expenses (${filteredExpenses.size})"
                        } else {
                            "${filterCategory!!.label} expenses (${filteredExpenses.size})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredExpenses.take(10).forEach { dated ->
                            ExpenseEntryRow(
                                expense = dated.expense,
                                currencySymbol = currencySymbol,
                                dateSubtitle = DateUtils.formatDayMonth(dated.dateKey)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun formatMetricValue(
    value: Double,
    metric: DashboardMetric,
    currencySymbol: String
): String = when (metric) {
    DashboardMetric.SPENDING -> formatCurrency(value, currencySymbol)
    DashboardMetric.GOALS -> "${value.roundToInt()}%"
    DashboardMetric.MOOD, DashboardMetric.ENERGY -> "${"%.1f".format(value)} / 5"
    DashboardMetric.SLEEP -> "${"%.1f".format(value)} hrs"
    DashboardMetric.STEPS -> "%,d steps".format(value.roundToInt())
    DashboardMetric.READING -> formatDurationMinutes(value.roundToInt().toLong())
    DashboardMetric.SCREEN -> formatDurationMinutes(value.roundToInt().toLong())
    DashboardMetric.HABITS -> "${value.roundToInt()}%"
}
