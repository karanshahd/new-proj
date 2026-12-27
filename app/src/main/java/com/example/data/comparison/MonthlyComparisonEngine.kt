package com.example.data.comparison

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.DailyEntry
import com.example.data.SpendingCategory
import com.example.data.challenges.PersonalChallengesState
import com.example.data.languages.DailyLanguagesState
import com.example.data.nutrition.NutritionAnalytics
import com.example.data.nutrition.NutritionJournalState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ComparisonMode(val label: String) {
    CURRENT_VS_PREVIOUS("This vs Last Month"),
    ANY_TWO_MONTHS("Any Two Months"),
    SAME_MONTH_ACROSS_YEARS("Same Month Across Years")
}

enum class ComparisonDomain(val label: String) {
    HEALTH("Health"),
    WELLBEING("Wellbeing"),
    PRODUCTIVITY("Productivity"),
    FINANCIAL("Financial"),
    PERSONAL_DEV("Growth")
}

/**
 * Strictly nullable current/previous values so missing records render "No data" instead of "0".
 */
data class ComparisonMetricRow(
    val id: String,
    val domain: ComparisonDomain,
    val label: String,
    val unit: String,
    val primaryValue: Double?,
    val secondaryValue: Double?,
    val higherIsBetter: Boolean = true,
    val decimals: Int = 1,
    val prefix: String = ""
) {
    val percentChange: Double?
        get() {
            val a = primaryValue ?: return null
            val b = secondaryValue ?: return null
            if (abs(b) < 0.0001) return null
            return ((a - b) / abs(b)) * 100.0
        }

    fun formatValue(v: Double?): String {
        if (v == null) return "No data"
        val formatted = if (decimals == 0) v.roundToInt().toString() else "%.${decimals}f".format(Locale.US, v)
        return buildString {
            if (prefix.isNotBlank()) append(prefix)
            append(formatted)
            if (unit.isNotBlank()) append(" ").append(unit)
        }
    }

    fun formatDelta(): String {
        val pct = percentChange ?: return if (primaryValue != null && secondaryValue == null) "New" else "—"
        val sign = if (pct > 0) "+" else ""
        return "$sign${pct.roundToInt()}%"
    }

    val isPositiveShift: Boolean?
        get() {
            val a = primaryValue ?: return null
            val b = secondaryValue ?: return null
            if (abs(a - b) < 0.0001) return null
            return if (higherIsBetter) a > b else a < b
        }
}

data class MonthlyComparisonReport(
    val primaryMonth: YearMonth,
    val secondaryMonth: YearMonth,
    val primaryLabel: String,
    val secondaryLabel: String,
    val primaryEntryDays: Int,
    val secondaryEntryDays: Int,
    val metrics: List<ComparisonMetricRow>,
    val primaryTopSpendCategory: String?,
    val secondaryTopSpendCategory: String?
)

object MonthlyComparisonEngine {
    private val monthLabelFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())

    fun availableMonths(entries: List<DailyEntry>): List<YearMonth> {
        val fromEntries = entries.mapNotNull { entry ->
            runCatching { YearMonth.parse(entry.dateKey.take(7)) }.getOrNull()
        }
        val now = YearMonth.now()
        val defaults = listOf(now, now.minusMonths(1), now.minusMonths(2), now.minusYears(1))
        return (fromEntries + defaults).distinct().sortedDescending()
    }

    fun buildReport(
        primaryMonth: YearMonth,
        secondaryMonth: YearMonth,
        entries: List<DailyEntry>,
        nutritionState: NutritionJournalState,
        challengesState: PersonalChallengesState,
        languagesState: DailyLanguagesState,
        currencySymbol: String
    ): MonthlyComparisonReport {
        val primaryPrefix = monthPrefix(primaryMonth)
        val secondaryPrefix = monthPrefix(secondaryMonth)
        val pEntries = entries.filter { it.dateKey.startsWith(primaryPrefix) }
        val sEntries = entries.filter { it.dateKey.startsWith(secondaryPrefix) }

        val pNut = NutritionAnalytics.summarizeMonth(nutritionState.logs, primaryMonth)
        val sNut = NutritionAnalytics.summarizeMonth(nutritionState.logs, secondaryMonth)

        fun avgNonZero(list: List<DailyEntry>, selector: (DailyEntry) -> Double): Double? {
            val vals = list.map(selector).filter { it > 0.0 }
            return if (vals.isEmpty()) null else vals.average()
        }

        fun sumIfAnyEntries(list: List<DailyEntry>, selector: (DailyEntry) -> Double): Double? {
            if (list.isEmpty()) return null
            return list.sumOf(selector)
        }

        fun challengeCheckIns(prefix: String): Double? {
            if (challengesState.challenges.isEmpty()) return null
            return challengesState.challenges.sumOf { c -> c.completedDateKeys.count { it.startsWith(prefix) } }.toDouble()
        }

        fun languageSessions(prefix: String): Double? {
            if (languagesState.enrollments.isEmpty() && languagesState.lessonLogs.isEmpty()) return null
            val days = languagesState.lessonLogs.map { it.dateKey }.distinct().count { it.startsWith(prefix) }
            return days.toDouble()
        }

        fun topSpendCategory(list: List<DailyEntry>): String? {
            val allExp = list.flatMap { it.expenses }
            if (allExp.isEmpty()) return null
            val top = allExp.groupBy { SpendingCategory.fromRaw(it.category) }
                .maxByOrNull { (_, items) -> items.sumOf { it.amount } }
            return top?.key?.shortLabel
        }

        val rows = listOf(
            // Health
            ComparisonMetricRow(
                id = "sleep_avg",
                domain = ComparisonDomain.HEALTH,
                label = "Average Sleep",
                unit = "hrs",
                primaryValue = avgNonZero(pEntries) { it.sleepHours },
                secondaryValue = avgNonZero(sEntries) { it.sleepHours },
                higherIsBetter = true,
                decimals = 1
            ),
            ComparisonMetricRow(
                id = "steps_avg",
                domain = ComparisonDomain.HEALTH,
                label = "Average Daily Steps",
                unit = "steps",
                primaryValue = avgNonZero(pEntries) { it.stepsCount.toDouble() },
                secondaryValue = avgNonZero(sEntries) { it.stepsCount.toDouble() },
                higherIsBetter = true,
                decimals = 0
            ),
            ComparisonMetricRow(
                id = "exercise_total",
                domain = ComparisonDomain.HEALTH,
                label = "Active Exercise",
                unit = "min",
                primaryValue = sumIfAnyEntries(pEntries) { it.exerciseMinutes.toDouble() },
                secondaryValue = sumIfAnyEntries(sEntries) { it.exerciseMinutes.toDouble() },
                higherIsBetter = true,
                decimals = 0
            ),
            ComparisonMetricRow(
                id = "hydration_avg",
                domain = ComparisonDomain.HEALTH,
                label = "Average Hydration",
                unit = "L",
                primaryValue = avgNonZero(pEntries) { it.waterGlasses * 0.25 },
                secondaryValue = avgNonZero(sEntries) { it.waterGlasses * 0.25 },
                higherIsBetter = true,
                decimals = 2
            ),
            ComparisonMetricRow(
                id = "nutrition_days",
                domain = ComparisonDomain.HEALTH,
                label = "Nutrition Days Logged",
                unit = "days",
                primaryValue = if (nutritionState.logs.isEmpty()) null else pNut.daysLogged.toDouble(),
                secondaryValue = if (nutritionState.logs.isEmpty()) null else sNut.daysLogged.toDouble(),
                higherIsBetter = true,
                decimals = 0
            ),
            // Wellbeing
            ComparisonMetricRow(
                id = "mood_avg",
                domain = ComparisonDomain.WELLBEING,
                label = "Average Mood Score",
                unit = "/5",
                primaryValue = avgNonZero(pEntries) { it.moodScore.toDouble() },
                secondaryValue = avgNonZero(sEntries) { it.moodScore.toDouble() },
                higherIsBetter = true,
                decimals = 1
            ),
            ComparisonMetricRow(
                id = "energy_avg",
                domain = ComparisonDomain.WELLBEING,
                label = "Average Energy",
                unit = "/5",
                primaryValue = avgNonZero(pEntries) { it.energyScore.toDouble() },
                secondaryValue = avgNonZero(sEntries) { it.energyScore.toDouble() },
                higherIsBetter = true,
                decimals = 1
            ),
            ComparisonMetricRow(
                id = "journal_days",
                domain = ComparisonDomain.WELLBEING,
                label = "Journal & Reflection Days",
                unit = "days",
                primaryValue = if (pEntries.isEmpty()) null else pEntries.count {
                    it.journalText.isNotBlank() || it.gratitudeText.isNotBlank() || it.hasDiaryOrInk
                }.toDouble(),
                secondaryValue = if (sEntries.isEmpty()) null else sEntries.count {
                    it.journalText.isNotBlank() || it.gratitudeText.isNotBlank() || it.hasDiaryOrInk
                }.toDouble(),
                higherIsBetter = true,
                decimals = 0
            ),
            // Productivity
            ComparisonMetricRow(
                id = "habits_total",
                domain = ComparisonDomain.PRODUCTIVITY,
                label = "Habit Completions",
                unit = "done",
                primaryValue = sumIfAnyEntries(pEntries) { it.completedHabitIds.size.toDouble() },
                secondaryValue = sumIfAnyEntries(sEntries) { it.completedHabitIds.size.toDouble() },
                higherIsBetter = true,
                decimals = 0
            ),
            ComparisonMetricRow(
                id = "reading_total",
                domain = ComparisonDomain.PRODUCTIVITY,
                label = "Reading Time",
                unit = "min",
                primaryValue = sumIfAnyEntries(pEntries) { it.readingMinutes.toDouble() },
                secondaryValue = sumIfAnyEntries(sEntries) { it.readingMinutes.toDouble() },
                higherIsBetter = true,
                decimals = 0
            ),
            ComparisonMetricRow(
                id = "screen_avg",
                domain = ComparisonDomain.PRODUCTIVITY,
                label = "Average Screen Time",
                unit = "min",
                primaryValue = avgNonZero(pEntries) { it.totalScreenTimeMinutes.toDouble() },
                secondaryValue = avgNonZero(sEntries) { it.totalScreenTimeMinutes.toDouble() },
                higherIsBetter = false,
                decimals = 0
            ),
            // Financial
            ComparisonMetricRow(
                id = "spending_total",
                domain = ComparisonDomain.FINANCIAL,
                label = "Total Spending",
                unit = "",
                primaryValue = if (pEntries.none { it.totalSpending > 0.0 }) null else pEntries.sumOf { it.totalSpending },
                secondaryValue = if (sEntries.none { it.totalSpending > 0.0 }) null else sEntries.sumOf { it.totalSpending },
                higherIsBetter = false,
                decimals = 0,
                prefix = currencySymbol
            ),
            ComparisonMetricRow(
                id = "spending_avg_day",
                domain = ComparisonDomain.FINANCIAL,
                label = "Average Active Spend Day",
                unit = "",
                primaryValue = avgNonZero(pEntries) { it.totalSpending },
                secondaryValue = avgNonZero(sEntries) { it.totalSpending },
                higherIsBetter = false,
                decimals = 0,
                prefix = currencySymbol
            ),
            // Personal Development
            ComparisonMetricRow(
                id = "challenge_days",
                domain = ComparisonDomain.PERSONAL_DEV,
                label = "Challenge Check-Ins",
                unit = "days",
                primaryValue = challengeCheckIns(primaryPrefix),
                secondaryValue = challengeCheckIns(secondaryPrefix),
                higherIsBetter = true,
                decimals = 0
            ),
            ComparisonMetricRow(
                id = "language_days",
                domain = ComparisonDomain.PERSONAL_DEV,
                label = "Language Practice Days",
                unit = "days",
                primaryValue = languageSessions(primaryPrefix),
                secondaryValue = languageSessions(secondaryPrefix),
                higherIsBetter = true,
                decimals = 0
            ),
            ComparisonMetricRow(
                id = "places_visited",
                domain = ComparisonDomain.PERSONAL_DEV,
                label = "Places Visited",
                unit = "stops",
                primaryValue = sumIfAnyEntries(pEntries) { it.visitedPlaces.size.toDouble() },
                secondaryValue = sumIfAnyEntries(sEntries) { it.visitedPlaces.size.toDouble() },
                higherIsBetter = true,
                decimals = 0
            )
        )

        return MonthlyComparisonReport(
            primaryMonth = primaryMonth,
            secondaryMonth = secondaryMonth,
            primaryLabel = primaryMonth.format(monthLabelFormatter),
            secondaryLabel = secondaryMonth.format(monthLabelFormatter),
            primaryEntryDays = pEntries.size,
            secondaryEntryDays = sEntries.size,
            metrics = rows,
            primaryTopSpendCategory = topSpendCategory(pEntries),
            secondaryTopSpendCategory = topSpendCategory(sEntries)
        )
    }

    private fun monthPrefix(ym: YearMonth): String =
        "${ym.year}-${ym.monthValue.toString().padStart(2, '0')}-"
}

object MonthlyReportPdfExporter {
    suspend fun exportPdf(context: Context, report: MonthlyComparisonReport): File? = withContext(Dispatchers.IO) {
        runCatching {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#1D2A24")
                textSize = 22f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#54645C")
                textSize = 11f
            }
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#355E4B")
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#222222")
                textSize = 11f
            }

            var y = 48f
            canvas.drawText("Dayleaf Monthly Comparison", 40f, y, titlePaint)
            y += 22f
            canvas.drawText("${report.primaryLabel} vs ${report.secondaryLabel}", 40f, y, subPaint)
            y += 16f
            canvas.drawText(
                "Recorded days: ${report.primaryEntryDays} vs ${report.secondaryEntryDays} (missing periods shown as 'No data')",
                40f,
                y,
                subPaint
            )
            y += 24f

            ComparisonDomain.entries.forEach { domain ->
                val domainRows = report.metrics.filter { it.domain == domain }
                if (y > 760f) return@forEach
                canvas.drawText(domain.label.uppercase(), 40f, y, headerPaint)
                y += 16f
                domainRows.forEach { row ->
                    if (y > 790f) return@forEach
                    canvas.drawText(row.label, 48f, y, bodyPaint)
                    canvas.drawText(row.formatValue(row.primaryValue), 270f, y, bodyPaint)
                    canvas.drawText(row.formatValue(row.secondaryValue), 390f, y, bodyPaint)
                    canvas.drawText(row.formatDelta(), 505f, y, bodyPaint)
                    y += 16f
                }
                y += 10f
            }

            doc.finishPage(page)
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val out = File(dir, "dayleaf_comparison_${report.primaryMonth}_${report.secondaryMonth}.pdf")
            FileOutputStream(out).use { fos -> doc.writeTo(fos) }
            doc.close()
            out
        }.getOrNull()
    }
}
