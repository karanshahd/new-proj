package com.example.data.yearbook

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.DailyEntry
import com.example.data.challenges.ChallengeStatus
import com.example.data.challenges.PersonalChallengesState
import com.example.data.languages.DailyLanguagesState
import com.example.data.nutrition.NutritionJournalState
import com.example.data.scrapbook.ScrapbookWorkspaceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import kotlin.math.roundToInt

enum class YearbookSectionId(val title: String, val privateByDefault: Boolean = false) {
    COVER("Cover"),
    AT_A_GLANCE("Year at a Glance"),
    EMOTIONAL_JOURNEY("Emotional Journey"),
    HEALTH_NOURISHMENT("Health & Nourishment"),
    HABITS_CHALLENGES("Habits & Challenges"),
    LANGUAGES_LEARNING("Languages & Learning"),
    PLACES_MEMORIES("Places & Photo Highlights"),
    FINANCIAL_OVERVIEW("Financial Milestones", privateByDefault = true),
    REFLECTIONS("Personal Reflections")
}

data class YearbookCustomization(
    val year: Int = LocalDate.now().year,
    val subtitle: String = "A private anthology of days lived",
    val sectionOrder: List<YearbookSectionId> = YearbookSectionId.entries,
    val hiddenSections: Set<YearbookSectionId> = setOf(YearbookSectionId.FINANCIAL_OVERVIEW),
    val includeFinancialSection: Boolean = false,
    val excludedPhotoPaths: Set<String> = emptySet(),
    val reflectionLearned: String = "",
    val reflectionProudOf: String = "",
    val reflectionLeaveBehind: String = "",
    val reflectionNextYear: String = ""
) {
    fun visibleSections(): List<YearbookSectionId> {
        val ordered = (sectionOrder + YearbookSectionId.entries).distinct()
        return ordered.filter { sec ->
            if (sec == YearbookSectionId.FINANCIAL_OVERVIEW && !includeFinancialSection) return@filter false
            sec !in hiddenSections
        }
    }
}

data class YearbookMemoryPhoto(
    val dateKey: String,
    val path: String,
    val caption: String
)

data class YearbookEdition(
    val year: Int,
    val recordedDays: Int,
    val journalEntriesCount: Int,
    val scrapbookPagesCount: Int,
    val totalWordsWritten: Int,
    val avgMood: Double?,
    val topMoodLabel: String?,
    val happiestDateKey: String?,
    val happiestHighlight: String?,
    val avgSleepHours: Double?,
    val totalSteps: Long,
    val totalExerciseMinutes: Long,
    val avgWaterLiters: Double?,
    val mealsLoggedCount: Int,
    val habitCompletions: Int,
    val challengesCompleted: Int,
    val challengeCheckIns: Int,
    val languageWordsMastered: Int,
    val languagePracticeDays: Int,
    val uniquePlacesCount: Int,
    val topPlaces: List<String>,
    val totalSpending: Double?,
    val photoMemories: List<YearbookMemoryPhoto>,
    val customization: YearbookCustomization
)

object YearbookEngine {
    fun compile(
        year: Int,
        entries: List<DailyEntry>,
        scrapbook: ScrapbookWorkspaceState,
        nutrition: NutritionJournalState,
        challenges: PersonalChallengesState,
        languages: DailyLanguagesState,
        customization: YearbookCustomization
    ): YearbookEdition {
        val prefix = "$year-"
        val yearEntries = entries.filter { it.dateKey.startsWith(prefix) }
        val journalEntries = yearEntries.filter {
            it.journalText.isNotBlank() || it.gratitudeText.isNotBlank() || it.highlightText.isNotBlank() || it.hasDiaryOrInk
        }
        val yearScrapbookPages = scrapbook.pages.filter { it.dateKey.startsWith(prefix) }

        val wordsWritten = yearEntries.sumOf { e ->
            listOf(e.journalText, e.gratitudeText, e.highlightText, e.diaryText)
                .sumOf { text -> text.trim().split(Regex("\\s+")).count { it.isNotBlank() } }
        }

        val moodEntries = yearEntries.filter { it.moodScore > 0L }
        val avgMood = moodEntries.takeIf { it.isNotEmpty() }?.map { it.moodScore.toDouble() }?.average()
        val topMoodLabel = moodEntries
            .mapNotNull { it.moodLabel.takeIf { l -> l.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        val happiest = moodEntries
            .sortedWith(compareByDescending<DailyEntry> { it.moodScore }.thenByDescending { it.highlightText.length + it.gratitudeText.length })
            .firstOrNull()

        val sleepVals = yearEntries.map { it.sleepHours }.filter { it > 0.0 }
        val waterVals = yearEntries.map { it.waterGlasses * 0.25 }.filter { it > 0.0 }

        val mealsLogged = nutrition.logs.count { it.dateKey.startsWith(prefix) }
        val habitCompletions = yearEntries.sumOf { it.completedHabitIds.size }
        val completedChallenges = challenges.challenges.count {
            it.status == ChallengeStatus.COMPLETED && (it.completedDateKeys.any { d -> d.startsWith(prefix) } || it.startDateKey.startsWith(prefix))
        }
        val challengeCheckIns = challenges.challenges.sumOf { c -> c.completedDateKeys.count { it.startsWith(prefix) } }

        val wordsMastered = languages.wordsMasteredCount()
        val langPracticeDays = languages.lessonLogs.map { it.dateKey }.distinct().count { it.startsWith(prefix) }

        val allPlaces = yearEntries.flatMap { it.visitedPlaces }.filter { it.name.isNotBlank() }
        val topPlaces = allPlaces.groupingBy { it.name.trim() }.eachCount()
            .entries.sortedByDescending { it.value }.take(5).map { "${it.key} (${it.value}×)" }

        val spendTotal = yearEntries.sumOf { it.totalSpending }.takeIf { it > 0.0 }

        val entryPhotos = yearEntries.filter { it.photoPath.isNotBlank() }.map {
            YearbookMemoryPhoto(
                dateKey = it.dateKey,
                path = it.photoPath,
                caption = it.photoCaption.ifBlank { it.highlightText.ifBlank { it.dateKey } }
            )
        }
        val scrapPhotos = yearScrapbookPages.flatMap { page ->
            page.elements.filter { it.photoPath.isNotBlank() }.map { el ->
                YearbookMemoryPhoto(
                    dateKey = page.dateKey,
                    path = el.photoPath,
                    caption = el.caption.ifBlank { page.title }
                )
            }
        }
        val photos = (entryPhotos + scrapPhotos)
            .distinctBy { it.path }
            .filterNot { it.path in customization.excludedPhotoPaths }
            .take(18)

        return YearbookEdition(
            year = year,
            recordedDays = yearEntries.size,
            journalEntriesCount = journalEntries.size,
            scrapbookPagesCount = yearScrapbookPages.size,
            totalWordsWritten = wordsWritten,
            avgMood = avgMood,
            topMoodLabel = topMoodLabel,
            happiestDateKey = happiest?.dateKey,
            happiestHighlight = happiest?.let {
                it.highlightText.ifBlank { it.gratitudeText.ifBlank { it.diaryTitle.ifBlank { it.moodLabel } } }
            },
            avgSleepHours = sleepVals.takeIf { it.isNotEmpty() }?.average(),
            totalSteps = yearEntries.sumOf { it.stepsCount },
            totalExerciseMinutes = yearEntries.sumOf { it.exerciseMinutes },
            avgWaterLiters = waterVals.takeIf { it.isNotEmpty() }?.average(),
            mealsLoggedCount = mealsLogged,
            habitCompletions = habitCompletions,
            challengesCompleted = completedChallenges,
            challengeCheckIns = challengeCheckIns,
            languageWordsMastered = wordsMastered,
            languagePracticeDays = langPracticeDays,
            uniquePlacesCount = allPlaces.map { it.name.trim().lowercase() }.distinct().size,
            topPlaces = topPlaces,
            totalSpending = spendTotal,
            photoMemories = photos,
            customization = customization
        )
    }
}

object YearbookCodec {
    fun encode(custom: YearbookCustomization): String {
        return JSONObject()
            .put("year", custom.year)
            .put("subtitle", custom.subtitle)
            .put("sectionOrder", JSONArray().apply { custom.sectionOrder.forEach { put(it.name) } })
            .put("hiddenSections", JSONArray().apply { custom.hiddenSections.forEach { put(it.name) } })
            .put("includeFinancialSection", custom.includeFinancialSection)
            .put("excludedPhotoPaths", JSONArray().apply { custom.excludedPhotoPaths.forEach { put(it) } })
            .put("reflectionLearned", custom.reflectionLearned)
            .put("reflectionProudOf", custom.reflectionProudOf)
            .put("reflectionLeaveBehind", custom.reflectionLeaveBehind)
            .put("reflectionNextYear", custom.reflectionNextYear)
            .toString()
    }

    fun decode(raw: String?): YearbookCustomization {
        if (raw.isNullOrBlank()) return YearbookCustomization()
        return runCatching {
            val o = JSONObject(raw)
            val order = mutableListOf<YearbookSectionId>()
            val oArr = o.optJSONArray("sectionOrder")
            if (oArr != null) {
                for (i in 0 until oArr.length()) {
                    runCatching { YearbookSectionId.valueOf(oArr.optString(i)) }.getOrNull()?.let { order += it }
                }
            }
            val hidden = mutableSetOf<YearbookSectionId>()
            val hArr = o.optJSONArray("hiddenSections")
            if (hArr != null) {
                for (i in 0 until hArr.length()) {
                    runCatching { YearbookSectionId.valueOf(hArr.optString(i)) }.getOrNull()?.let { hidden += it }
                }
            }
            val excluded = mutableSetOf<String>()
            val eArr = o.optJSONArray("excludedPhotoPaths")
            if (eArr != null) {
                for (i in 0 until eArr.length()) {
                    eArr.optString(i).takeIf { it.isNotBlank() }?.let { excluded += it }
                }
            }
            YearbookCustomization(
                year = o.optInt("year", LocalDate.now().year),
                subtitle = o.optString("subtitle", "A private anthology of days lived"),
                sectionOrder = if (order.isEmpty()) YearbookSectionId.entries else (order + YearbookSectionId.entries).distinct(),
                hiddenSections = hidden,
                includeFinancialSection = o.optBoolean("includeFinancialSection", false),
                excludedPhotoPaths = excluded,
                reflectionLearned = o.optString("reflectionLearned", ""),
                reflectionProudOf = o.optString("reflectionProudOf", ""),
                reflectionLeaveBehind = o.optString("reflectionLeaveBehind", ""),
                reflectionNextYear = o.optString("reflectionNextYear", "")
            )
        }.getOrDefault(YearbookCustomization())
    }
}

object YearbookExporter {
    suspend fun exportFullPdf(
        context: Context,
        edition: YearbookEdition,
        currencySymbol: String
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val doc = PdfDocument()
            val sections = edition.customization.visibleSections()
            sections.forEachIndexed { index, section ->
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, index + 1).create()
                val page = doc.startPage(pageInfo)
                drawSectionCanvas(page.canvas, 595f, 842f, edition, section, currencySymbol)
                doc.finishPage(page)
            }
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val out = File(dir, "my_year_with_dayleaf_${edition.year}.pdf")
            FileOutputStream(out).use { fos -> doc.writeTo(fos) }
            doc.close()
            out
        }.getOrNull()
    }

    suspend fun exportSectionPng(
        context: Context,
        edition: YearbookEdition,
        section: YearbookSectionId,
        currencySymbol: String
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val w = 1080
            val h = 1520
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.save()
            canvas.scale(w / 595f, h / 842f)
            drawSectionCanvas(canvas, 595f, 842f, edition, section, currencySymbol)
            canvas.restore()

            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val out = File(dir, "dayleaf_yearbook_${edition.year}_${section.name.lowercase()}.png")
            FileOutputStream(out).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 95, fos) }
            bmp.recycle()
            out
        }.getOrNull()
    }

    private fun drawSectionCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        edition: YearbookEdition,
        section: YearbookSectionId,
        currencySymbol: String
    ) {
        canvas.drawColor(AndroidColor.parseColor("#FAF6EE"))
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE }
        canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 24f, 24f, cardPaint)

        val kickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#355E4B")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#1D2A24")
            textSize = 28f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#334039")
            textSize = 14f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#738079")
            textSize = 11f
        }

        canvas.drawText("MY YEAR WITH DAYLEAF • ${edition.year}", 60f, 82f, kickerPaint)
        canvas.drawText(section.title, 60f, 122f, titlePaint)

        val lines: List<String> = when (section) {
            YearbookSectionId.COVER -> listOf(
                edition.customization.subtitle,
                "",
                "${edition.recordedDays} days chronicled in ${edition.year}",
                "${edition.journalEntriesCount} journal & diary reflections",
                "${edition.scrapbookPagesCount} digital scrapbook pages",
                "${edition.photoMemories.size} visual memories preserved"
            )
            YearbookSectionId.AT_A_GLANCE -> listOf(
                "Recorded Days: ${edition.recordedDays}",
                "Journal Entries: ${edition.journalEntriesCount}",
                "Total Words Written: ${edition.totalWordsWritten}",
                "Scrapbook Pages: ${edition.scrapbookPagesCount}",
                "Habit Completions: ${edition.habitCompletions}",
                "Places Visited: ${edition.uniquePlacesCount} unique spots"
            )
            YearbookSectionId.EMOTIONAL_JOURNEY -> listOf(
                "Average Mood: ${edition.avgMood?.let { "${"%.1f".format(it)} / 5" } ?: "No mood ratings recorded"}",
                "Most Frequent Mood: ${edition.topMoodLabel ?: "Not recorded"}",
                "Brightest Day: ${edition.happiestDateKey ?: "—"}",
                "Highlight: ${edition.happiestHighlight?.take(120) ?: "No highlight recorded yet"}"
            )
            YearbookSectionId.HEALTH_NOURISHMENT -> listOf(
                "Average Sleep: ${edition.avgSleepHours?.let { "${"%.1f".format(it)} hrs" } ?: "No sleep data"}",
                "Total Steps Recorded: ${edition.totalSteps}",
                "Exercise Minutes: ${edition.totalExerciseMinutes} min",
                "Average Hydration: ${edition.avgWaterLiters?.let { "${"%.2f".format(it)} L/day" } ?: "No water data"}",
                "Nutrition Meals Logged: ${edition.mealsLoggedCount}"
            )
            YearbookSectionId.HABITS_CHALLENGES -> listOf(
                "Total Habit Check-Ins: ${edition.habitCompletions}",
                "Challenges Completed: ${edition.challengesCompleted}",
                "Challenge Check-In Days: ${edition.challengeCheckIns}"
            )
            YearbookSectionId.LANGUAGES_LEARNING -> listOf(
                "Vocabulary Mastered: ${edition.languageWordsMastered} words",
                "Language Practice Days: ${edition.languagePracticeDays} days"
            )
            YearbookSectionId.PLACES_MEMORIES -> buildList {
                add("Unique Places Visited: ${edition.uniquePlacesCount}")
                add("Top Visited Spots:")
                if (edition.topPlaces.isEmpty()) add("No places recorded in ${edition.year}.")
                else edition.topPlaces.forEach { add("• $it") }
            }
            YearbookSectionId.FINANCIAL_OVERVIEW -> listOf(
                "Private Financial Summary (Opt-in)",
                "Recorded Total Spending: ${edition.totalSpending?.let { "$currencySymbol${it.roundToInt()}" } ?: "No expenses recorded"}"
            )
            YearbookSectionId.REFLECTIONS -> listOf(
                "What I Learned:",
                edition.customization.reflectionLearned.ifBlank { "(Tap Edit Reflections in Dayleaf to write your note)" },
                "",
                "What I Am Proud Of:",
                edition.customization.reflectionProudOf.ifBlank { "—" },
                "",
                "Intentions for ${edition.year + 1}:",
                edition.customization.reflectionNextYear.ifBlank { "—" }
            )
        }

        var y = 175f
        lines.forEach { rawLine ->
            val words = rawLine.split(" ")
            var line = ""
            for (word in words) {
                val cand = if (line.isEmpty()) word else "$line $word"
                if (bodyPaint.measureText(cand) > width - 120f && line.isNotEmpty()) {
                    canvas.drawText(line, 60f, y, bodyPaint)
                    line = word
                    y += 22f
                } else {
                    line = cand
                }
            }
            canvas.drawText(line, 60f, y, bodyPaint)
            y += 26f
        }

        canvas.drawText("Compiled privately on-device by Dayleaf", 60f, height - 60f, mutedPaint)
    }
}
