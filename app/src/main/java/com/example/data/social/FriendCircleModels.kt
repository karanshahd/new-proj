package com.example.data.social

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.HabitItem
import com.example.data.UserProfile
import com.example.data.challenges.PersonalChallengesState
import com.example.data.languages.DailyLanguagesState
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

data class FriendSharePrivacy(
    val shareLifeScore: Boolean = true,
    val shareHabitsPct: Boolean = true,
    val shareStreak: Boolean = true,
    val shareSteps: Boolean = true,
    val shareSleep: Boolean = true,
    val shareChallenges: Boolean = true,
    val shareLanguageStreak: Boolean = true
)

data class FriendDashboardSnapshot(
    val friendId: String = UUID.randomUUID().toString().take(12),
    val displayName: String = "Friend",
    val avatarEmoji: String = "🌿",
    val tagline: String = "",
    val updatedDateKey: String = DateUtils.todayKey(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val lifeScore: Int? = null,
    val habitCompletionPct: Int? = null,
    val activeStreakDays: Int? = null,
    val avgDailySteps: Int? = null,
    val avgSleepHours: Double? = null,
    val challengesCompleted: Int? = null,
    val languageStreakDays: Int? = null
)

data class FriendCircleState(
    val myCircleId: String = UUID.randomUUID().toString().take(12),
    val myDisplayName: String = "",
    val myAvatarEmoji: String = "🌿",
    val myTagline: String = "",
    val privacy: FriendSharePrivacy = FriendSharePrivacy(),
    val friends: List<FriendDashboardSnapshot> = emptyList()
)

enum class RankingMetric(val label: String, val unitLabel: String) {
    LIFE_SCORE("Life Score", "pts"),
    HABIT_CONSISTENCY("Habits", "%"),
    STREAK_DAYS("Streak", "days"),
    DAILY_STEPS("Avg Steps", "steps"),
    SLEEP_HOURS("Avg Sleep", "hrs"),
    CHALLENGES("Challenges", "done")
}

data class RankedCircleMember(
    val rank: Int,
    val snapshot: FriendDashboardSnapshot,
    val isMe: Boolean,
    val numericScore: Double?,
    val formattedValue: String
)

object FriendCircleCalculator {

    fun buildMySnapshot(
        state: FriendCircleState,
        todayKey: String,
        profile: UserProfile,
        entries: List<DailyEntry>,
        habits: List<HabitItem>,
        challenges: PersonalChallengesState,
        languages: DailyLanguagesState
    ): FriendDashboardSnapshot {
        val recent7Keys = (0 until 7).map { DateUtils.shiftDateKey(todayKey, -it) }.toSet()
        val recentEntries = entries.filter { it.dateKey in recent7Keys }
        val activeHabits = habits.filter { it.active }

        val avgMood = recentEntries.map { it.moodScore }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()
        val avgSleep = recentEntries.map { it.sleepHours }.filter { it > 0.0 }.takeIf { it.isNotEmpty() }?.average()
        val avgSteps = recentEntries.map { it.stepsCount }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()

        val habitPct = if (activeHabits.isNotEmpty() && recentEntries.isNotEmpty()) {
            val totalPossible = activeHabits.size * recentEntries.size
            val completed = recentEntries.sumOf { e ->
                e.completedHabitIds.count { id -> activeHabits.any { it.id == id } }
            }
            ((completed.toDouble() / totalPossible.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else null

        // Calculate real logging streak ending today or yesterday
        val loggedDates = entries.map { it.dateKey }.toSet()
        var streak = 0
        var cursor = runCatching { LocalDate.parse(todayKey) }.getOrElse { LocalDate.now() }
        if (cursor.toString() !in loggedDates) {
            cursor = cursor.minusDays(1)
        }
        while (cursor.toString() in loggedDates) {
            streak++
            cursor = cursor.minusDays(1)
        }

        // Composite 0..100 life score from real available metrics
        val components = mutableListOf<Double>()
        if (avgMood != null) components += (avgMood / 5.0).coerceIn(0.0, 1.0) * 100.0
        if (avgSleep != null && profile.sleepGoalHours > 0.0) {
            components += (avgSleep / profile.sleepGoalHours).coerceIn(0.0, 1.0) * 100.0
        }
        if (avgSteps != null && profile.stepsGoal > 0L) {
            components += (avgSteps.toDouble() / profile.stepsGoal.toDouble()).coerceIn(0.0, 1.0) * 100.0
        }
        if (habitPct != null) components += habitPct.toDouble()
        val lifeScore = components.takeIf { it.isNotEmpty() }?.average()?.roundToInt()?.coerceIn(0, 100)

        val completedChallenges = challenges.completedChallenges().size
        val langStreak = languages.currentStreakDays(todayKey)

        val resolvedName = state.myDisplayName.ifBlank { profile.displayName.ifBlank { "Me" } }
        val p = state.privacy

        return FriendDashboardSnapshot(
            friendId = state.myCircleId,
            displayName = resolvedName,
            avatarEmoji = state.myAvatarEmoji.ifBlank { "🌿" },
            tagline = state.myTagline,
            updatedDateKey = todayKey,
            updatedAtMillis = System.currentTimeMillis(),
            lifeScore = if (p.shareLifeScore) lifeScore else null,
            habitCompletionPct = if (p.shareHabitsPct) habitPct else null,
            activeStreakDays = if (p.shareStreak) streak else null,
            avgDailySteps = if (p.shareSteps) avgSteps else null,
            avgSleepHours = if (p.shareSleep) avgSleep?.let { (it * 10.0).roundToInt() / 10.0 } else null,
            challengesCompleted = if (p.shareChallenges) completedChallenges else null,
            languageStreakDays = if (p.shareLanguageStreak) langStreak else null
        )
    }

    fun rankCircle(
        me: FriendDashboardSnapshot,
        friends: List<FriendDashboardSnapshot>,
        metric: RankingMetric
    ): List<RankedCircleMember> {
        val everyone = listOf(me to true) + friends.filterNot { it.friendId == me.friendId }.map { it to false }
        val scored = everyone.map { (snap, isMe) ->
            val value: Double? = when (metric) {
                RankingMetric.LIFE_SCORE -> snap.lifeScore?.toDouble()
                RankingMetric.HABIT_CONSISTENCY -> snap.habitCompletionPct?.toDouble()
                RankingMetric.STREAK_DAYS -> snap.activeStreakDays?.toDouble()
                RankingMetric.DAILY_STEPS -> snap.avgDailySteps?.toDouble()
                RankingMetric.SLEEP_HOURS -> snap.avgSleepHours
                RankingMetric.CHALLENGES -> snap.challengesCompleted?.toDouble()
            }
            val label = when {
                value == null -> "Private"
                metric == RankingMetric.LIFE_SCORE -> "${value.roundToInt()} / 100"
                metric == RankingMetric.HABIT_CONSISTENCY -> "${value.roundToInt()}%"
                metric == RankingMetric.STREAK_DAYS -> "${value.roundToInt()}d"
                metric == RankingMetric.DAILY_STEPS -> String.format(Locale.US, "%,d", value.roundToInt())
                metric == RankingMetric.SLEEP_HOURS -> String.format(Locale.US, "%.1fh", value)
                metric == RankingMetric.CHALLENGES -> "${value.roundToInt()}"
                else -> "${value.roundToInt()}"
            }
            Triple(snap, isMe, value to label)
        }.sortedWith(
            compareByDescending<Triple<FriendDashboardSnapshot, Boolean, Pair<Double?, String>>> { it.third.first != null }
                .thenByDescending { it.third.first ?: -1.0 }
                .thenBy { it.first.displayName.lowercase(Locale.US) }
        )

        var currentRank = 0
        var lastScore: Double? = null
        return scored.mapIndexed { idx, (snap, isMe, pair) ->
            val score = pair.first
            val rank = if (score == null) {
                scored.size
            } else {
                if (lastScore == null || score != lastScore) {
                    currentRank = idx + 1
                    lastScore = score
                }
                currentRank
            }
            RankedCircleMember(
                rank = rank,
                snapshot = snap,
                isMe = isMe,
                numericScore = score,
                formattedValue = pair.second
            )
        }
    }
}

object FriendShareCodeCodec {
    private const val PREFIX = "DAYLEAF1:"

    fun encodeSnapshot(snapshot: FriendDashboardSnapshot): String {
        val json = JSONObject().apply {
            put("id", snapshot.friendId.take(24))
            put("n", snapshot.displayName.take(40))
            put("e", snapshot.avatarEmoji.take(8))
            if (snapshot.tagline.isNotBlank()) put("t", snapshot.tagline.take(80))
            put("d", snapshot.updatedDateKey.take(10))
            put("u", snapshot.updatedAtMillis)
            snapshot.lifeScore?.let { put("ls", it) }
            snapshot.habitCompletionPct?.let { put("hb", it) }
            snapshot.activeStreakDays?.let { put("st", it) }
            snapshot.avgDailySteps?.let { put("sp", it) }
            snapshot.avgSleepHours?.let { put("sl", it) }
            snapshot.challengesCompleted?.let { put("ch", it) }
            snapshot.languageStreakDays?.let { put("lg", it) }
        }.toString()
        val encoded = Base64.encodeToString(
            json.toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return "$PREFIX$encoded"
    }

    fun decodeSnapshot(rawInput: String): FriendDashboardSnapshot? {
        val idx = rawInput.indexOf(PREFIX)
        if (idx < 0) return null
        val payload = rawInput.substring(idx + PREFIX.length)
            .takeWhile { !it.isWhitespace() }
            .trim()
        if (payload.isEmpty() || payload.length > 2048) return null
        return runCatching {
            val bytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val o = JSONObject(String(bytes, StandardCharsets.UTF_8))
            val name = o.optString("n").trim().take(40)
            if (name.isEmpty()) return null
            val dateRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
            val dk = o.optString("d").takeIf { dateRegex.matches(it) } ?: DateUtils.todayKey()
            FriendDashboardSnapshot(
                friendId = o.optString("id").trim().take(24).ifBlank { UUID.randomUUID().toString().take(12) },
                displayName = name,
                avatarEmoji = o.optString("e", "🌿").trim().take(8).ifBlank { "🌿" },
                tagline = o.optString("t").trim().take(80),
                updatedDateKey = dk,
                updatedAtMillis = o.optLong("u", System.currentTimeMillis()),
                lifeScore = o.optNullableInt("ls", 0, 100),
                habitCompletionPct = o.optNullableInt("hb", 0, 100),
                activeStreakDays = o.optNullableInt("st", 0, 10000),
                avgDailySteps = o.optNullableInt("sp", 0, 200000),
                avgSleepHours = o.optNullableDouble("sl", 0.0, 24.0),
                challengesCompleted = o.optNullableInt("ch", 0, 10000),
                languageStreakDays = o.optNullableInt("lg", 0, 10000)
            )
        }.getOrNull()
    }

    private fun JSONObject.optNullableInt(key: String, min: Int, max: Int): Int? {
        if (!has(key) || isNull(key)) return null
        return optInt(key, -1).takeIf { it in min..max }
    }

    private fun JSONObject.optNullableDouble(key: String, min: Double, max: Double): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isNaN() || v.isInfinite() || v < min || v > max) null else v
    }
}

object QrCodeBitmapGenerator {
    fun generate(content: String, sizePx: Int = 512): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }.getOrNull()
}

object FriendCircleCodec {
    fun encode(state: FriendCircleState): String {
        val root = JSONObject().apply {
            put("myCircleId", state.myCircleId)
            put("myDisplayName", state.myDisplayName)
            put("myAvatarEmoji", state.myAvatarEmoji)
            put("myTagline", state.myTagline)
            put("privacy", JSONObject().apply {
                put("shareLifeScore", state.privacy.shareLifeScore)
                put("shareHabitsPct", state.privacy.shareHabitsPct)
                put("shareStreak", state.privacy.shareStreak)
                put("shareSteps", state.privacy.shareSteps)
                put("shareSleep", state.privacy.shareSleep)
                put("shareChallenges", state.privacy.shareChallenges)
                put("shareLanguageStreak", state.privacy.shareLanguageStreak)
            })
            val arr = JSONArray()
            state.friends.forEach { f ->
                arr.put(JSONObject().apply {
                    put("friendId", f.friendId)
                    put("displayName", f.displayName)
                    put("avatarEmoji", f.avatarEmoji)
                    put("tagline", f.tagline)
                    put("updatedDateKey", f.updatedDateKey)
                    put("updatedAtMillis", f.updatedAtMillis)
                    f.lifeScore?.let { put("lifeScore", it) }
                    f.habitCompletionPct?.let { put("habitCompletionPct", it) }
                    f.activeStreakDays?.let { put("activeStreakDays", it) }
                    f.avgDailySteps?.let { put("avgDailySteps", it) }
                    f.avgSleepHours?.let { put("avgSleepHours", it) }
                    f.challengesCompleted?.let { put("challengesCompleted", it) }
                    f.languageStreakDays?.let { put("languageStreakDays", it) }
                })
            }
            put("friends", arr)
        }
        return root.toString()
    }

    fun decode(raw: String?): FriendCircleState {
        if (raw.isNullOrBlank()) return FriendCircleState()
        return runCatching {
            val o = JSONObject(raw)
            val pObj = o.optJSONObject("privacy")
            val privacy = FriendSharePrivacy(
                shareLifeScore = pObj?.optBoolean("shareLifeScore", true) ?: true,
                shareHabitsPct = pObj?.optBoolean("shareHabitsPct", true) ?: true,
                shareStreak = pObj?.optBoolean("shareStreak", true) ?: true,
                shareSteps = pObj?.optBoolean("shareSteps", true) ?: true,
                shareSleep = pObj?.optBoolean("shareSleep", true) ?: true,
                shareChallenges = pObj?.optBoolean("shareChallenges", true) ?: true,
                shareLanguageStreak = pObj?.optBoolean("shareLanguageStreak", true) ?: true
            )
            val arr = o.optJSONArray("friends") ?: JSONArray()
            val friends = buildList {
                for (i in 0 until minOf(arr.length(), 100)) {
                    val f = arr.optJSONObject(i) ?: continue
                    val name = f.optString("displayName").trim()
                    if (name.isEmpty()) continue
                    add(
                        FriendDashboardSnapshot(
                            friendId = f.optString("friendId").ifBlank { UUID.randomUUID().toString().take(12) },
                            displayName = name,
                            avatarEmoji = f.optString("avatarEmoji", "🌿").ifBlank { "🌿" },
                            tagline = f.optString("tagline"),
                            updatedDateKey = f.optString("updatedDateKey").ifBlank { DateUtils.todayKey() },
                            updatedAtMillis = f.optLong("updatedAtMillis", System.currentTimeMillis()),
                            lifeScore = if (f.has("lifeScore") && !f.isNull("lifeScore")) f.optInt("lifeScore") else null,
                            habitCompletionPct = if (f.has("habitCompletionPct") && !f.isNull("habitCompletionPct")) f.optInt("habitCompletionPct") else null,
                            activeStreakDays = if (f.has("activeStreakDays") && !f.isNull("activeStreakDays")) f.optInt("activeStreakDays") else null,
                            avgDailySteps = if (f.has("avgDailySteps") && !f.isNull("avgDailySteps")) f.optInt("avgDailySteps") else null,
                            avgSleepHours = if (f.has("avgSleepHours") && !f.isNull("avgSleepHours")) f.optDouble("avgSleepHours") else null,
                            challengesCompleted = if (f.has("challengesCompleted") && !f.isNull("challengesCompleted")) f.optInt("challengesCompleted") else null,
                            languageStreakDays = if (f.has("languageStreakDays") && !f.isNull("languageStreakDays")) f.optInt("languageStreakDays") else null
                        )
                    )
                }
            }
            FriendCircleState(
                myCircleId = o.optString("myCircleId").ifBlank { UUID.randomUUID().toString().take(12) },
                myDisplayName = o.optString("myDisplayName"),
                myAvatarEmoji = o.optString("myAvatarEmoji", "🌿").ifBlank { "🌿" },
                myTagline = o.optString("myTagline"),
                privacy = privacy,
                friends = friends
            )
        }.getOrDefault(FriendCircleState())
    }
}
