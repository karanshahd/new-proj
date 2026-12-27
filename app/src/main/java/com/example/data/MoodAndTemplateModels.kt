package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class MoodOption(
    val id: String,
    val emoji: String,
    val label: String,
    val score: Long,
    val colorHex: String,
    val isCustom: Boolean = false
)

data class LifeScoreTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val emoji: String,
    val description: String = "",
    val weights: Map<ScoreMetricKey, Int> = ScoreMetricKey.defaultWeights,
    val suggestedMoodEmoji: String = "",
    val suggestedMoodLabel: String = "",
    val diaryPrompt: String = "",
    val isCustom: Boolean = false
)

data class DiaryColorPreset(
    val name: String,
    val hex: String
)

object MoodCatalog {
    val builtInMoods: List<MoodOption> = listOf(
        MoodOption(id = "happy", emoji = "😄", label = "Happy", score = 5L, colorHex = "#22C55E"),
        MoodOption(id = "grateful", emoji = "🥰", label = "Grateful", score = 5L, colorHex = "#EC4899"),
        MoodOption(id = "excited", emoji = "🤩", label = "Excited", score = 5L, colorHex = "#F59E0B"),
        MoodOption(id = "calm", emoji = "😌", label = "Calm", score = 4L, colorHex = "#14B8A6"),
        MoodOption(id = "okay", emoji = "😐", label = "Okay", score = 3L, colorHex = "#64748B"),
        MoodOption(id = "tired", emoji = "😴", label = "Tired", score = 2L, colorHex = "#6366F1"),
        MoodOption(id = "anxious", emoji = "😰", label = "Anxious", score = 2L, colorHex = "#8B5CF6"),
        MoodOption(id = "sad", emoji = "😢", label = "Sad", score = 2L, colorHex = "#3B82F6"),
        MoodOption(id = "angry", emoji = "😠", label = "Angry", score = 1L, colorHex = "#EF4444"),
        MoodOption(id = "sick", emoji = "🤒", label = "Sick", score = 1L, colorHex = "#F97316")
    )

    /** Five expressive emojis shown directly on the 2×2 Mood tile (no numbers). */
    val quickTileMoods: List<MoodOption> = listOf(
        builtInMoods[0], // 😄 Happy
        builtInMoods[3], // 😌 Calm
        builtInMoods[4], // 😐 Okay
        builtInMoods[7], // 😢 Sad
        builtInMoods[8]  // 😠 Angry
    )

    val customEmojiPalette: List<String> = listOf(
        "😄", "🥰", "🤩", "😎", "🥳", "😌", "😇", "🤗",
        "😐", "🤔", "😴", "🥱", "😰", "🤯", "😢", "😭",
        "😠", "🤬", "🤒", "🤕", "🤢", "🫠", "💪", "✨",
        "🌧️", "🔥", "🧘", "☕", "🎨", "❤️"
    )

    val customMoodColorHexes: List<String> = listOf(
        "#22C55E", "#14B8A6", "#0EA5E9", "#3B82F6",
        "#6366F1", "#8B5CF6", "#EC4899", "#EF4444",
        "#F97316", "#F59E0B", "#64748B", "#10B981"
    )

    fun emojiForLegacyScore(score: Long): String = when (score) {
        5L -> "😄"
        4L -> "😌"
        3L -> "😐"
        2L -> "😢"
        1L -> "😠"
        else -> "🙂"
    }

    fun labelForLegacyScore(score: Long): String = when (score) {
        5L -> "Happy"
        4L -> "Calm"
        3L -> "Okay"
        2L -> "Sad"
        1L -> "Angry"
        else -> "Not logged"
    }

    fun resolveForEntry(entry: DailyEntry, allMoods: List<MoodOption> = builtInMoods): MoodOption? {
        if (entry.moodEmoji.isNotBlank()) {
            val matched = allMoods.firstOrNull {
                it.emoji == entry.moodEmoji &&
                    (entry.moodLabel.isBlank() || it.label.equals(entry.moodLabel, ignoreCase = true))
            } ?: allMoods.firstOrNull { it.emoji == entry.moodEmoji }
            if (matched != null) return matched
            val fallbackScore = entry.moodScore.coerceIn(1L, 5L)
            return MoodOption(
                id = "inline_${entry.moodEmoji}",
                emoji = entry.moodEmoji,
                label = entry.moodLabel.ifBlank { labelForLegacyScore(fallbackScore) },
                score = fallbackScore,
                colorHex = colorHexForScore(fallbackScore),
                isCustom = true
            )
        }
        if (entry.moodScore in 1L..5L) {
            return when (entry.moodScore) {
                5L -> builtInMoods[0]
                4L -> builtInMoods[3]
                3L -> builtInMoods[4]
                2L -> builtInMoods[7]
                else -> builtInMoods[8]
            }
        }
        return null
    }

    fun colorHexForScore(score: Long): String = when (score) {
        5L -> "#22C55E"
        4L -> "#14B8A6"
        3L -> "#64748B"
        2L -> "#3B82F6"
        1L -> "#EF4444"
        else -> "#64748B"
    }

    fun encodeCustomMoods(moods: List<MoodOption>): String {
        val arr = JSONArray()
        moods.take(30).forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("emoji", m.emoji)
                    put("label", m.label)
                    put("score", m.score.coerceIn(1L, 5L))
                    put("colorHex", m.colorHex)
                }
            )
        }
        return arr.toString()
    }

    fun decodeCustomMoods(rawJson: String): List<MoodOption> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until minOf(arr.length(), 30)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val emoji = obj.optString("emoji", "").trim().take(8)
                    val label = obj.optString("label", "").trim().take(28)
                    if (emoji.isEmpty() || label.isEmpty()) continue
                    add(
                        MoodOption(
                            id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
                            emoji = emoji,
                            label = label,
                            score = obj.optLong("score", 3L).coerceIn(1L, 5L),
                            colorHex = obj.optString("colorHex", "#6366F1").trim().take(12),
                            isCustom = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

object LifeScoreTemplateCatalog {
    val builtInTemplates: List<LifeScoreTemplate> = listOf(
        LifeScoreTemplate(
            id = "tpl_balanced",
            name = "Balanced Everyday",
            emoji = "🌿",
            description = "Well-rounded daily weights across mood, sleep, movement, and habits.",
            weights = ScoreMetricKey.defaultWeights,
            diaryPrompt = "What gave you steady energy and peace today?"
        ),
        LifeScoreTemplate(
            id = "tpl_workday",
            name = "Deep Workday",
            emoji = "💼",
            description = "Prioritizes focus, recurring goals, sleep, and daily habits.",
            weights = mapOf(
                ScoreMetricKey.MOOD to 2,
                ScoreMetricKey.SLEEP to 3,
                ScoreMetricKey.MOVEMENT to 2,
                ScoreMetricKey.HYDRATION to 2,
                ScoreMetricKey.HABITS to 3,
                ScoreMetricKey.GOALS to 4,
                ScoreMetricKey.MIND to 4,
                ScoreMetricKey.DISCIPLINE to 2
            ),
            diaryPrompt = "What was your biggest focus win or breakthrough today?"
        ),
        LifeScoreTemplate(
            id = "tpl_recovery",
            name = "Sick / Recovery Day",
            emoji = "🍵",
            description = "Gentle recovery mode — prioritizes sleep, water, and mood; pauses steps & goals.",
            weights = mapOf(
                ScoreMetricKey.MOOD to 3,
                ScoreMetricKey.SLEEP to 4,
                ScoreMetricKey.MOVEMENT to 0,
                ScoreMetricKey.HYDRATION to 4,
                ScoreMetricKey.HABITS to 1,
                ScoreMetricKey.GOALS to 0,
                ScoreMetricKey.MIND to 0,
                ScoreMetricKey.DISCIPLINE to 1
            ),
            suggestedMoodEmoji = "🤒",
            suggestedMoodLabel = "Sick",
            diaryPrompt = "How is your body feeling, and what helped you rest today?"
        ),
        LifeScoreTemplate(
            id = "tpl_travel",
            name = "Travel & Explore",
            emoji = "✈️",
            description = "Celebrates mood, walking steps, and rest while relaxing strict routines.",
            weights = mapOf(
                ScoreMetricKey.MOOD to 4,
                ScoreMetricKey.SLEEP to 2,
                ScoreMetricKey.MOVEMENT to 3,
                ScoreMetricKey.HYDRATION to 2,
                ScoreMetricKey.HABITS to 1,
                ScoreMetricKey.GOALS to 0,
                ScoreMetricKey.MIND to 1,
                ScoreMetricKey.DISCIPLINE to 1
            ),
            suggestedMoodEmoji = "🤩",
            suggestedMoodLabel = "Excited",
            diaryPrompt = "What place, person, or meal stood out most today?"
        ),
        LifeScoreTemplate(
            id = "tpl_fitness",
            name = "Fitness Push",
            emoji = "🏃",
            description = "Maximizes movement, sleep recovery, and hydration priorities.",
            weights = mapOf(
                ScoreMetricKey.MOOD to 2,
                ScoreMetricKey.SLEEP to 4,
                ScoreMetricKey.MOVEMENT to 4,
                ScoreMetricKey.HYDRATION to 4,
                ScoreMetricKey.HABITS to 3,
                ScoreMetricKey.GOALS to 2,
                ScoreMetricKey.MIND to 1,
                ScoreMetricKey.DISCIPLINE to 1
            ),
            diaryPrompt = "How did your body perform and recover during training today?"
        )
    )

    val templateEmojis: List<String> = listOf(
        "🌿", "💼", "🍵", "✈️", "🏃", "📚", "🎨", "🧘",
        "🎉", "🏡", "🌙", "🔥", "💡", "🎯", "🌱", "❤️"
    )

    fun encodeCustomTemplates(templates: List<LifeScoreTemplate>): String {
        val arr = JSONArray()
        templates.take(25).forEach { tpl ->
            arr.put(
                JSONObject().apply {
                    put("id", tpl.id)
                    put("name", tpl.name)
                    put("emoji", tpl.emoji)
                    put("description", tpl.description)
                    put("weightsCsv", ScoreMetricKey.encodeWeightsCsv(tpl.weights))
                    put("suggestedMoodEmoji", tpl.suggestedMoodEmoji)
                    put("suggestedMoodLabel", tpl.suggestedMoodLabel)
                    put("diaryPrompt", tpl.diaryPrompt)
                }
            )
        }
        return arr.toString()
    }

    fun decodeCustomTemplates(rawJson: String): List<LifeScoreTemplate> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until minOf(arr.length(), 25)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim().take(48)
                    if (name.isEmpty()) continue
                    add(
                        LifeScoreTemplate(
                            id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
                            name = name,
                            emoji = obj.optString("emoji", "✨").trim().ifBlank { "✨" }.take(8),
                            description = obj.optString("description", "").trim().take(120),
                            weights = ScoreMetricKey.parseWeightsCsv(obj.optString("weightsCsv", "")),
                            suggestedMoodEmoji = obj.optString("suggestedMoodEmoji", "").trim().take(8),
                            suggestedMoodLabel = obj.optString("suggestedMoodLabel", "").trim().take(28),
                            diaryPrompt = obj.optString("diaryPrompt", "").trim().take(180),
                            isCustom = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

object DiaryColorCatalog {
    val paperPresets: List<DiaryColorPreset> = listOf(
        DiaryColorPreset("Default", ""),
        DiaryColorPreset("Warm Cream", "#FFF9EC"),
        DiaryColorPreset("Sage Mist", "#EEF6EE"),
        DiaryColorPreset("Sky Wash", "#EDF5FC"),
        DiaryColorPreset("Lavender", "#F3EEFA"),
        DiaryColorPreset("Blush Rose", "#FDF0F3"),
        DiaryColorPreset("Honey Glow", "#FEF3E2"),
        DiaryColorPreset("Mint Breeze", "#EBF9F5"),
        DiaryColorPreset("Midnight", "#1E2430")
    )

    val inkPresets: List<DiaryColorPreset> = listOf(
        DiaryColorPreset("Default", ""),
        DiaryColorPreset("Charcoal", "#1F2937"),
        DiaryColorPreset("Forest", "#1B4332"),
        DiaryColorPreset("Cobalt", "#1D4ED8"),
        DiaryColorPreset("Plum", "#6D28D9"),
        DiaryColorPreset("Burgundy", "#9F1239"),
        DiaryColorPreset("Espresso", "#5C3A21"),
        DiaryColorPreset("Ivory", "#F8FAFC")
    )
}
