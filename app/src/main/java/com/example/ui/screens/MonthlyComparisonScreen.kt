package com.example.ui.screens

import com.example.ui.components.DayleafPageHeader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DailyEntry
import com.example.data.challenges.PersonalChallengesState
import com.example.data.comparison.ComparisonDomain
import com.example.data.comparison.ComparisonMetricRow
import com.example.data.comparison.ComparisonMode
import com.example.data.comparison.MonthlyComparisonEngine
import com.example.data.comparison.MonthlyReportPdfExporter
import com.example.data.languages.DailyLanguagesState
import com.example.data.nutrition.NutritionJournalState
import com.example.data.scrapbook.ScrapbookAssetHelper
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MonthlyComparisonScreen(
    entries: List<DailyEntry>,
    nutritionState: NutritionJournalState,
    challengesState: PersonalChallengesState,
    languagesState: DailyLanguagesState,
    currencySymbol: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val available = remember(entries) { MonthlyComparisonEngine.availableMonths(entries) }
    var mode by remember { mutableStateOf(ComparisonMode.CURRENT_VS_PREVIOUS) }
    var selectedPrimary by remember { mutableStateOf(YearMonth.now()) }
    var selectedSecondary by remember { mutableStateOf(YearMonth.now().minusMonths(1)) }
    var selectedDomain by remember { mutableStateOf<ComparisonDomain?>(null) }

    val resolvedPrimary = when (mode) {
        ComparisonMode.CURRENT_VS_PREVIOUS -> YearMonth.now()
        else -> selectedPrimary
    }
    val resolvedSecondary = when (mode) {
        ComparisonMode.CURRENT_VS_PREVIOUS -> YearMonth.now().minusMonths(1)
        ComparisonMode.SAME_MONTH_ACROSS_YEARS -> selectedPrimary.minusYears(1)
        ComparisonMode.ANY_TWO_MONTHS -> selectedSecondary
    }

    val report = remember(
        resolvedPrimary, resolvedSecondary, entries, nutritionState, challengesState, languagesState, currencySymbol
    ) {
        MonthlyComparisonEngine.buildReport(
            primaryMonth = resolvedPrimary,
            secondaryMonth = resolvedSecondary,
            entries = entries,
            nutritionState = nutritionState,
            challengesState = challengesState,
            languagesState = languagesState,
            currencySymbol = currencySymbol
        )
    }

    val visibleMetrics = remember(report, selectedDomain) {
        if (selectedDomain == null) report.metrics else report.metrics.filter { it.domain == selectedDomain }
    }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMM yy", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            DayleafPageHeader(
                eyebrow = "INSIGHTS",
                title = "Your month in perspective",
                subtitle = "Compare patterns across your everyday life."
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${report.primaryLabel} vs ${report.secondaryLabel}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${report.primaryEntryDays} vs ${report.secondaryEntryDays} recorded days",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        scope.launch {
                            val pdf = MonthlyReportPdfExporter.exportPdf(context, report)
                            if (pdf != null) {
                                ScrapbookAssetHelper.shareFile(context, pdf, "application/pdf", "Share Monthly Comparison PDF")
                            }
                        }
                    },
                    modifier = Modifier.testTag("export_monthly_comparison_pdf")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("PDF")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ComparisonMode.entries) { candidate ->
                    FilterChip(
                        selected = mode == candidate,
                        onClick = { mode = candidate },
                        label = { Text(candidate.label) }
                    )
                }
            }
        }

        if (mode != ComparisonMode.CURRENT_VS_PREVIOUS) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Primary Month", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(available) { ym ->
                            FilterChip(
                                selected = selectedPrimary == ym,
                                onClick = { selectedPrimary = ym },
                                label = { Text(ym.format(monthFormatter)) }
                            )
                        }
                    }
                    if (mode == ComparisonMode.ANY_TWO_MONTHS) {
                        Text("Compare Against", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(available) { ym ->
                                FilterChip(
                                    selected = selectedSecondary == ym,
                                    onClick = { selectedSecondary = ym },
                                    label = { Text(ym.format(monthFormatter)) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedDomain == null,
                        onClick = { selectedDomain = null },
                        label = { Text("All Areas") }
                    )
                }
                items(ComparisonDomain.entries) { domain ->
                    FilterChip(
                        selected = selectedDomain == domain,
                        onClick = { selectedDomain = domain },
                        label = { Text(domain.label) }
                    )
                }
            }
        }

        item {
            ComparisonVisualChartCard(
                primaryLabel = report.primaryLabel,
                secondaryLabel = report.secondaryLabel,
                metrics = visibleMetrics.filter { it.primaryValue != null || it.secondaryValue != null }.take(5)
            )
        }

        if (report.primaryTopSpendCategory != null || report.secondaryTopSpendCategory != null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Top Spending Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${report.primaryLabel}: ${report.primaryTopSpendCategory ?: "No data"}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            "${report.secondaryLabel}: ${report.secondaryTopSpendCategory ?: "No data"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(visibleMetrics, key = { it.id }) { row ->
            ComparisonMetricCard(
                row = row,
                primaryLabel = report.primaryLabel,
                secondaryLabel = report.secondaryLabel
            )
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ComparisonVisualChartCard(
    primaryLabel: String,
    secondaryLabel: String,
    metrics: List<ComparisonMetricRow>
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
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
                Text("Side-by-Side Comparison", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "$primaryLabel • $secondaryLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (metrics.isEmpty()) {
                Text(
                    "Log entries in either month to see visual side-by-side comparison bars.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                metrics.forEach { m ->
                    val maxVal = maxOf(m.primaryValue ?: 0.0, m.secondaryValue ?: 0.0).coerceAtLeast(1.0)
                    val pFrac = ((m.primaryValue ?: 0.0) / maxVal).toFloat().coerceIn(0f, 1f)
                    val sFrac = ((m.secondaryValue ?: 0.0) / maxVal).toFloat().coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(m.label, style = MaterialTheme.typography.labelMedium)
                            Text(m.formatDelta(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                        ) {
                            val h = 6.dp.toPx()
                            drawRoundRect(
                                color = primaryColor,
                                topLeft = Offset(0f, 0f),
                                size = Size((size.width * pFrac).coerceAtLeast(if (m.primaryValue != null) 8f else 0f), h),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            drawRoundRect(
                                color = secondaryColor,
                                topLeft = Offset(0f, h + 3.dp.toPx()),
                                size = Size((size.width * sFrac).coerceAtLeast(if (m.secondaryValue != null) 8f else 0f), h),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonMetricCard(
    row: ComparisonMetricRow,
    primaryLabel: String,
    secondaryLabel: String
) {
    val badgeBg = when (row.isPositiveShift) {
        true -> MaterialTheme.colorScheme.primaryContainer
        false -> MaterialTheme.colorScheme.errorContainer
        null -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeFg = when (row.isPositiveShift) {
        true -> MaterialTheme.colorScheme.onPrimaryContainer
        false -> MaterialTheme.colorScheme.onErrorContainer
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(row.domain.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(row.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                    Text(
                        row.formatDelta(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(primaryLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(row.formatValue(row.primaryValue), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(secondaryLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(row.formatValue(row.secondaryValue), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
