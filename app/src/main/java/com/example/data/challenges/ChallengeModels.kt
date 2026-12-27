package com.example.data.challenges

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class ChallengeCategory(val label: String) {
    FITNESS("Fitness"),
    READING("Reading"),
    LANGUAGE("Language"),
    JOURNALING("Journaling"),
    HYDRATION("Hydration"),
    SLEEP("Sleep"),
    FINANCE("Finance"),
    SCREEN_TIME("Screen Time"),
    PERSONAL_DEV("Personal Growth")
}

enum class ChallengeStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    ABANDONED("Archived")
}

data class PersonalChallenge(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val category: ChallengeCategory,
    val durationDays: Int = 21,
    val startDateKey: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val dailyCriteria: String = "Complete once daily",
    val status: ChallengeStatus = ChallengeStatus.ACTIVE,
    val reminderEnabled: Boolean = true,
    val coverPhotoPath: String? = null,
    val completedDateKeys: Set<String> = emptySet(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    val completedDaysCount: Int get() = completedDateKeys.size

    val progressFraction: Float
        get() = (completedDaysCount.toFloat() / durationDays.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    val remainingDays: Int get() = (durationDays - completedDaysCount).coerceAtLeast(0)

    /**
     * Missing a day NEVER invalidates a challenge — streak counts consecutive completed days up to
     * today or yesterday, while overall progress keeps accumulating toward durationDays.
     */
    fun currentStreak(todayKey: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)): Int {
        if (completedDateKeys.isEmpty()) return 0
        val today = runCatching { LocalDate.parse(todayKey) }.getOrElse { LocalDate.now() }
        var cursor = if (completedDateKeys.contains(todayKey)) today else today.minusDays(1)
        var streak = 0
        while (completedDateKeys.contains(cursor.format(DateTimeFormatter.ISO_LOCAL_DATE))) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun bestStreak(): Int {
        if (completedDateKeys.isEmpty()) return 0
        val dates = completedDateKeys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.sorted()
        if (dates.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until dates.size) {
            if (ChronoUnit.DAYS.between(dates[i - 1], dates[i]) == 1L) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return best
    }

    fun unlockedMilestones(): List<Int> {
        val milestones = listOf(3, 7, 14, 21, 30, durationDays).distinct().sorted()
        return milestones.filter { completedDaysCount >= it }
    }
}

data class ChallengeTemplate(
    val id: String,
    val title: String,
    val description: String,
    val category: ChallengeCategory,
    val durationDays: Int,
    val dailyCriteria: String
)

data class EarnedChallengeBadge(
    val id: String,
    val title: String,
    val subtitle: String
)

data class PersonalChallengesState(
    val challenges: List<PersonalChallenge> = emptyList()
) {
    fun activeChallenges(): List<PersonalChallenge> = challenges.filter { it.status == ChallengeStatus.ACTIVE }
    fun completedChallenges(): List<PersonalChallenge> = challenges.filter { it.status == ChallengeStatus.COMPLETED }

    fun longestStreakRecord(): Int = challenges.maxOfOrNull { it.bestStreak() } ?: 0

    fun totalCheckIns(): Int = challenges.sumOf { it.completedDaysCount }

    fun earnedBadges(): List<EarnedChallengeBadge> {
        val badges = mutableListOf<EarnedChallengeBadge>()
        val completed = completedChallenges().size
        val bestStreak = longestStreakRecord()
        val totalDays = totalCheckIns()
        if (totalDays >= 1) badges += EarnedChallengeBadge("first_step", "First Step", "Logged your first challenge day")
        if (bestStreak >= 7) badges += EarnedChallengeBadge("week_spark", "7-Day Rhythm", "Built a 7-day consecutive streak")
        if (bestStreak >= 21) badges += EarnedChallengeBadge("habit_forge", "21-Day Builder", "Sustained a 21-day streak")
        if (completed >= 1) badges += EarnedChallengeBadge("finisher", "Challenge Finisher", "Completed $completed personal challenge${if (completed == 1) "" else "s"}")
        if (completed >= 3) badges += EarnedChallengeBadge("triple_crown", "Consistent Achiever", "Completed 3+ personal challenges")
        if (challenges.map { it.category }.distinct().size >= 3 && totalDays >= 10) {
            badges += EarnedChallengeBadge("renaissance", "Well-Rounded", "Active across 3+ life categories")
        }
        return badges
    }
}

object ChallengeTemplates {
    val presets: List<ChallengeTemplate> = listOf(
        ChallengeTemplate(
            id = "tpl_hydrate_14",
            title = "14-Day Mindful Hydration",
            description = "Reach your daily water target steadily for two weeks.",
            category = ChallengeCategory.HYDRATION,
            durationDays = 14,
            dailyCriteria = "Drink at least 2.0 L of water"
        ),
        ChallengeTemplate(
            id = "tpl_journal_21",
            title = "21 Days of Evening Reflection",
            description = "Close each day with a short journal entry or scrapbook note.",
            category = ChallengeCategory.JOURNALING,
            durationDays = 21,
            dailyCriteria = "Write at least 3 honest lines"
        ),
        ChallengeTemplate(
            id = "tpl_language_30",
            title = "30-Day Language Sprint",
            description = "Spend 5–10 minutes learning and reviewing vocabulary daily.",
            category = ChallengeCategory.LANGUAGE,
            durationDays = 30,
            dailyCriteria = "Complete a Daily Languages review or quiz"
        ),
        ChallengeTemplate(
            id = "tpl_read_14",
            title = "14-Day Reading Ritual",
            description = "Swap evening scrolling for 15 minutes with a book.",
            category = ChallengeCategory.READING,
            durationDays = 14,
            dailyCriteria = "Read 15+ minutes"
        ),
        ChallengeTemplate(
            id = "tpl_walk_21",
            title = "21-Day Movement Streak",
            description = "Get outside for a brisk walk, stretch, or workout every day.",
            category = ChallengeCategory.FITNESS,
            durationDays = 21,
            dailyCriteria = "20+ minutes of intentional movement"
        ),
        ChallengeTemplate(
            id = "tpl_sleep_7",
            title = "7-Day Restful Sleep Reset",
            description = "Wind down calmly and protect 7.5+ hours of restorative sleep.",
            category = ChallengeCategory.SLEEP,
            durationDays = 7,
            dailyCriteria = "In bed on time, 7.5h+ sleep"
        ),
        ChallengeTemplate(
            id = "tpl_screen_7",
            title = "7-Day Calm Screen Evenings",
            description = "Keep recreational phone use gentle after 9 PM.",
            category = ChallengeCategory.SCREEN_TIME,
            durationDays = 7,
            dailyCriteria = "No mindless scrolling after 9 PM"
        ),
        ChallengeTemplate(
            id = "tpl_no_impulse_14",
            title = "14-Day Mindful Spending",
            description = "Log expenses consciously and skip impulse purchases.",
            category = ChallengeCategory.FINANCE,
            durationDays = 14,
            dailyCriteria = "Zero unplanned impulse buys"
        )
    )
}

object ChallengeCodec {
    fun encode(state: PersonalChallengesState): String {
        val root = JSONObject()
        val arr = JSONArray()
        state.challenges.forEach { c ->
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("title", c.title)
                    .put("description", c.description)
                    .put("category", c.category.name)
                    .put("durationDays", c.durationDays)
                    .put("startDateKey", c.startDateKey)
                    .put("dailyCriteria", c.dailyCriteria)
                    .put("status", c.status.name)
                    .put("reminderEnabled", c.reminderEnabled)
                    .put("coverPhotoPath", c.coverPhotoPath ?: JSONObject.NULL)
                    .put("updatedAtEpochMs", c.updatedAtEpochMs)
                    .put("completedDateKeys", JSONArray().apply { c.completedDateKeys.sorted().forEach { put(it) } })
            )
        }
        root.put("challenges", arr)
        return root.toString()
    }

    fun decode(raw: String?): PersonalChallengesState {
        if (raw.isNullOrBlank()) return PersonalChallengesState()
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("challenges") ?: return PersonalChallengesState()
            val list = mutableListOf<PersonalChallenge>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val dates = mutableSetOf<String>()
                val dArr = o.optJSONArray("completedDateKeys")
                if (dArr != null) {
                    for (j in 0 until dArr.length()) {
                        dArr.optString(j).takeIf { it.isNotBlank() }?.let { dates += it }
                    }
                }
                list += PersonalChallenge(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    title = o.optString("title"),
                    description = o.optString("description", ""),
                    category = runCatching { ChallengeCategory.valueOf(o.optString("category")) }
                        .getOrDefault(ChallengeCategory.PERSONAL_DEV),
                    durationDays = o.optInt("durationDays", 21).coerceAtLeast(1),
                    startDateKey = o.optString("startDateKey", LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)),
                    dailyCriteria = o.optString("dailyCriteria", "Complete once daily"),
                    status = runCatching { ChallengeStatus.valueOf(o.optString("status")) }
                        .getOrDefault(ChallengeStatus.ACTIVE),
                    reminderEnabled = o.optBoolean("reminderEnabled", true),
                    coverPhotoPath = o.optString("coverPhotoPath").takeIf { it.isNotBlank() && it != "null" },
                    completedDateKeys = dates,
                    updatedAtEpochMs = o.optLong("updatedAtEpochMs", System.currentTimeMillis())
                )
            }
            PersonalChallengesState(challenges = list)
        }.getOrDefault(PersonalChallengesState())
    }
}

object ChallengeShareCardRenderer {
    suspend fun renderPng(context: Context, challenge: PersonalChallenge): File? = withContext(Dispatchers.IO) {
        runCatching {
            val width = 1080
            val height = 1350
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            // Warm editorial ivory background
            canvas.drawColor(AndroidColor.parseColor("#FAF6EF"))

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#FFFFFF")
            }
            canvas.drawRoundRect(RectF(64f, 64f, width - 64f, height - 64f), 48f, 48f, cardPaint)

            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#355E4B")
            }
            canvas.drawRoundRect(RectF(110f, 120f, 420f, 186f), 33f, 33f, accentPaint)

            val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.WHITE
                textSize = 32f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(challenge.category.label.uppercase(), 148f, 164f, pillText)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#1D2A24")
                textSize = 68f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            drawWrappedText(canvas, challenge.title, 110f, 310f, width - 220f, 82f, titlePaint)

            val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#355E4B")
                textSize = 132f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText("${challenge.completedDaysCount}/${challenge.durationDays}", 110f, 680f, statPaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#54645C")
                textSize = 38f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            canvas.drawText("Days Completed • Best Streak: ${challenge.bestStreak()} days", 110f, 752f, subPaint)

            // Progress bar
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#E6E0D4") }
            canvas.drawRoundRect(RectF(110f, 810f, width - 110f, 846f), 18f, 18f, trackPaint)
            val fillW = (width - 220f) * challenge.progressFraction
            canvas.drawRoundRect(RectF(110f, 810f, 110f + fillW.coerceAtLeast(36f), 846f), 18f, 18f, accentPaint)

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#7D8A83")
                textSize = 34f
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
            val badgeLine = if (challenge.status == ChallengeStatus.COMPLETED) {
                "Challenge Completed — Dayleaf"
            } else {
                "Personal Milestone — Dayleaf"
            }
            canvas.drawText(badgeLine, 110f, height - 140f, footerPaint)

            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val out = File(dir, "dayleaf_challenge_${challenge.id.take(8)}.png")
            FileOutputStream(out).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 95, fos) }
            bmp.recycle()
            out
        }.getOrNull()
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ) {
        val words = text.split(" ")
        var line = ""
        var y = startY
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, x, y, paint)
                line = word
                y += lineHeight
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty()) canvas.drawText(line, x, y, paint)
    }
}
