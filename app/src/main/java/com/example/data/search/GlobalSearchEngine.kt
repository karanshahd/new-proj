package com.example.data.search

import com.example.data.CelebrationMilestone
import com.example.data.DailyEntry
import com.example.data.GoalItem
import com.example.data.HabitItem
import com.example.data.LifeExtensionsBundle
import com.example.data.LifeListItem
import com.example.data.SpendingCategory
import com.example.data.challenges.PersonalChallengesState
import com.example.data.languages.DailyLanguagesState
import com.example.data.languages.LanguageCatalog
import com.example.data.nutrition.NutritionJournalState
import com.example.data.scrapbook.ScrapbookWorkspaceState
import java.time.Month
import java.util.Locale
import kotlin.math.roundToInt

enum class SearchResultCategory(val label: String) {
    JOURNAL("Journal"),
    SCRAPBOOK("Scrapbook"),
    NUTRITION("Nutrition"),
    EXPENSES("Expenses"),
    CHALLENGES("Challenges"),
    HABITS_GOALS("Habits & Goals"),
    LANGUAGES("Languages"),
    PLACES("Places"),
    MEMORIES("Memories & Spaces")
}

data class GlobalSearchFilter(
    val category: SearchResultCategory? = null,
    val year: Int? = null,
    val month: Int? = null,
    val minMoodScore: Int? = null
)

data class GlobalSearchResult(
    val id: String,
    val category: SearchResultCategory,
    val title: String,
    val snippet: String,
    val dateKey: String? = null,
    val targetRoute: String = "journal",
    val relevance: Int = 10
)

/**
 * 100% offline, private full-text + deterministic natural-language search across every Dayleaf module.
 */
object GlobalSearchEngine {

    val suggestedQueries = listOf(
        "happy days",
        "restaurant expenses",
        "travel memories",
        "all habits completed",
        "sleep under 6 hours",
        "high protein meals"
    )

    fun search(
        rawQuery: String,
        filter: GlobalSearchFilter,
        entries: List<DailyEntry>,
        habits: List<HabitItem>,
        goals: List<GoalItem>,
        lifeLists: List<LifeListItem>,
        celebrations: List<CelebrationMilestone>,
        lifeExtensions: LifeExtensionsBundle,
        scrapbook: ScrapbookWorkspaceState,
        nutrition: NutritionJournalState,
        challenges: PersonalChallengesState,
        languages: DailyLanguagesState,
        currencySymbol: String
    ): List<GlobalSearchResult> {
        val query = rawQuery.trim()
        val lower = query.lowercase(Locale.getDefault())
        if (lower.isBlank() && filter == GlobalSearchFilter()) return emptyList()

        // Deterministic local natural-language intent detection
        val detectedMonth = filter.month ?: detectMonthNumber(lower)
        val detectedYear = filter.year ?: Regex("\\b(20[2-9][0-9])\\b").find(lower)?.groupValues?.get(1)?.toIntOrNull()
        val happyIntent = lower.contains("happy day") || lower.contains("happiest") || lower.contains("great mood")
        val lowSleepIntent = lower.contains("sleep under") || lower.contains("less sleep") || lower.contains("bad sleep")
        val allHabitsIntent = lower.contains("all habit") || lower.contains("every habit")
        val travelIntent = lower.contains("travel memor") || lower.contains("trips")
        val restaurantExpenseIntent = (lower.contains("restaurant") || lower.contains("dining") || lower.contains("food")) &&
            (lower.contains("expense") || lower.contains("spend") || lower.contains("spent"))
        val highProteinIntent = lower.contains("high protein") || lower.contains("protein meal")

        val tokens = lower
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in STOP_WORDS }

        val activeHabitsCount = habits.count { it.active }
        val results = mutableListOf<GlobalSearchResult>()

        fun matchesDate(dateKey: String?): Boolean {
            if (dateKey.isNullOrBlank()) return detectedYear == null && detectedMonth == null
            if (detectedYear != null && !dateKey.startsWith("$detectedYear-")) return false
            if (detectedMonth != null) {
                val mStr = detectedMonth.toString().padStart(2, '0')
                if (dateKey.length < 7 || dateKey.substring(5, 7) != mStr) return false
            }
            return true
        }

        fun matchesTokens(text: String): Boolean {
            if (tokens.isEmpty()) return true
            val hay = text.lowercase(Locale.getDefault())
            return tokens.all { hay.contains(it) } || tokens.any { it.length >= 4 && hay.contains(it) }
        }

        // 1. Journal, Mood, Sleep, Habits, Voice memos, Photos
        if (filter.category == null || filter.category == SearchResultCategory.JOURNAL) {
            entries.forEach { entry ->
                if (!matchesDate(entry.dateKey)) return@forEach
                if (filter.minMoodScore != null && entry.moodScore < filter.minMoodScore) return@forEach

                val specialHit = when {
                    happyIntent -> entry.moodScore >= 4L
                    lowSleepIntent -> entry.sleepHours in 0.1..5.99
                    allHabitsIntent -> activeHabitsCount > 0 && entry.completedHabitIds.size >= activeHabitsCount
                    else -> false
                }

                val combined = buildString {
                    append(entry.dateKey).append(" ")
                    append(entry.moodLabel).append(" ").append(entry.moodTags.joinToString(" ")).append(" ")
                    append(entry.journalText).append(" ").append(entry.gratitudeText).append(" ")
                    append(entry.highlightText).append(" ").append(entry.diaryTitle).append(" ")
                    append(entry.diaryText).append(" ").append(entry.bookTitle).append(" ")
                    append(entry.photoCaption).append(" ")
                    append(entry.voiceMemos.joinToString(" ") { it.title })
                }

                if (specialHit || (!happyIntent && !lowSleepIntent && !allHabitsIntent && !restaurantExpenseIntent && !highProteinIntent && matchesTokens(combined))) {
                    val title = when {
                        entry.diaryTitle.isNotBlank() -> entry.diaryTitle
                        happyIntent -> "${entry.moodEmoji.ifBlank { "😊" }} ${entry.moodLabel.ifBlank { "Good Day" }} • ${entry.dateKey}"
                        lowSleepIntent -> "Sleep ${"%.1f".format(entry.sleepHours)}h • ${entry.dateKey}"
                        allHabitsIntent -> "All ${entry.completedHabitIds.size} Habits Done • ${entry.dateKey}"
                        else -> "Journal • ${entry.dateKey}"
                    }
                    val snippet = entry.highlightText.ifBlank {
                        entry.journalText.ifBlank {
                            entry.diaryText.ifBlank {
                                entry.gratitudeText.ifBlank { entry.moodLabel.ifBlank { "Recorded daily check-in" } }
                            }
                        }
                    }.take(120)
                    results += GlobalSearchResult(
                        id = "entry_${entry.dateKey}",
                        category = SearchResultCategory.JOURNAL,
                        title = title,
                        snippet = snippet,
                        dateKey = entry.dateKey,
                        targetRoute = "journal",
                        relevance = if (specialHit) 95 else 75
                    )
                }
            }
        }

        // 2. Scrapbook pages
        if (filter.category == null || filter.category == SearchResultCategory.SCRAPBOOK) {
            scrapbook.pages.forEach { page ->
                if (!matchesDate(page.dateKey)) return@forEach
                val text = page.searchableText()
                if (travelIntent && (text.contains("travel", true) || text.contains("trip", true)) ||
                    (!happyIntent && !lowSleepIntent && !allHabitsIntent && !restaurantExpenseIntent && !highProteinIntent && matchesTokens("$text ${page.dateKey}"))
                ) {
                    results += GlobalSearchResult(
                        id = "scrap_${page.id}",
                        category = SearchResultCategory.SCRAPBOOK,
                        title = page.title.ifBlank { "Scrapbook Page • ${page.dateKey}" },
                        snippet = text.ifBlank { "${page.elements.size} elements on canvas" }.take(120),
                        dateKey = page.dateKey,
                        targetRoute = "scrapbook",
                        relevance = 85
                    )
                }
            }
        }

        // 3. Expenses
        if (filter.category == null || filter.category == SearchResultCategory.EXPENSES) {
            entries.forEach { entry ->
                if (!matchesDate(entry.dateKey)) return@forEach
                entry.expenses.forEach { exp ->
                    val cat = SpendingCategory.fromRaw(exp.category)
                    val isFoodHit = restaurantExpenseIntent && (cat == SpendingCategory.FOOD || exp.note.contains("restaurant", true) || exp.note.contains("cafe", true))
                    val text = "${cat.label} ${exp.note} ${entry.spendingNote}"
                    if (isFoodHit || (!happyIntent && !lowSleepIntent && !allHabitsIntent && !highProteinIntent && matchesTokens(text))) {
                        results += GlobalSearchResult(
                            id = "exp_${exp.id}",
                            category = SearchResultCategory.EXPENSES,
                            title = "$currencySymbol${exp.amount.roundToInt()} • ${cat.shortLabel}",
                            snippet = exp.note.ifBlank { entry.dateKey },
                            dateKey = entry.dateKey,
                            targetRoute = "journal",
                            relevance = if (isFoodHit) 92 else 70
                        )
                    }
                }
            }
        }

        // 4. Nutrition & Recipes
        if (filter.category == null || filter.category == SearchResultCategory.NUTRITION) {
            nutrition.logs.forEach { log ->
                if (!matchesDate(log.dateKey)) return@forEach
                val proteinHit = highProteinIntent && (log.proteinG ?: 0.0) >= 20.0
                if (proteinHit || (!happyIntent && !lowSleepIntent && !allHabitsIntent && !restaurantExpenseIntent && matchesTokens("${log.foodName} ${log.slot.label} ${log.notes}"))) {
                    results += GlobalSearchResult(
                        id = "meal_${log.id}",
                        category = SearchResultCategory.NUTRITION,
                        title = "${log.foodName} (${log.slot.shortLabel})",
                        snippet = "${log.dateKey} • ${log.proteinG?.let { "Protein ${it.roundToInt()}g" } ?: log.servingDescription}",
                        dateKey = log.dateKey,
                        targetRoute = "nutrition",
                        relevance = if (proteinHit) 92 else 74
                    )
                }
            }
            nutrition.recipes.forEach { r ->
                if (!happyIntent && !lowSleepIntent && !allHabitsIntent && matchesTokens("${r.title} ${r.instructions} ${r.ingredients.joinToString(" ") { it.name }}")) {
                    results += GlobalSearchResult(
                        id = "rec_${r.id}",
                        category = SearchResultCategory.NUTRITION,
                        title = "Recipe: ${r.title}",
                        snippet = "${r.ingredients.size} ingredients • ${r.servingsCount} servings",
                        targetRoute = "nutrition",
                        relevance = 78
                    )
                }
            }
        }

        // 5. Challenges
        if (filter.category == null || filter.category == SearchResultCategory.CHALLENGES) {
            challenges.challenges.forEach { c ->
                if (matchesTokens("${c.title} ${c.description} ${c.category.label} ${c.dailyCriteria}")) {
                    results += GlobalSearchResult(
                        id = "chal_${c.id}",
                        category = SearchResultCategory.CHALLENGES,
                        title = c.title,
                        snippet = "${c.completedDaysCount}/${c.durationDays} days • ${c.status.label}",
                        targetRoute = "challenges",
                        relevance = 82
                    )
                }
            }
        }

        // 6. Habits & Goals
        if (filter.category == null || filter.category == SearchResultCategory.HABITS_GOALS) {
            habits.forEach { h ->
                if (matchesTokens("${h.name} ${h.category} ${h.cue}")) {
                    results += GlobalSearchResult(
                        id = "hab_${h.id}",
                        category = SearchResultCategory.HABITS_GOALS,
                        title = "Habit: ${h.name}",
                        snippet = h.cue.ifBlank { h.category },
                        targetRoute = "journal",
                        relevance = 72
                    )
                }
            }
            goals.forEach { g ->
                if (matchesTokens("${g.title} ${g.description} ${g.category}")) {
                    results += GlobalSearchResult(
                        id = "goal_${g.id}",
                        category = SearchResultCategory.HABITS_GOALS,
                        title = "Goal: ${g.title}",
                        snippet = g.description.ifBlank { "${g.targetValue.roundToInt()} ${g.unit}" },
                        targetRoute = "profile",
                        relevance = 74
                    )
                }
            }
        }

        // 7. Languages Vocabulary
        if (filter.category == null || filter.category == SearchResultCategory.LANGUAGES) {
            val enrolledCodes = languages.enrollments.map { it.languageCode }.toSet()
            val vocabPool = enrolledCodes.flatMap { LanguageCatalog.vocabFor(it) } + languages.customWords
            vocabPool.forEach { v ->
                if (matchesTokens("${v.word} ${v.translation} ${v.phonetic} ${v.exampleSentence} ${v.category}")) {
                    results += GlobalSearchResult(
                        id = "vocab_${v.id}",
                        category = SearchResultCategory.LANGUAGES,
                        title = "${v.word} — ${v.translation}",
                        snippet = "${v.phonetic} • ${v.exampleSentence}",
                        targetRoute = "languages",
                        relevance = 80
                    )
                }
            }
        }

        // 8. Places
        if (filter.category == null || filter.category == SearchResultCategory.PLACES) {
            entries.forEach { entry ->
                if (!matchesDate(entry.dateKey)) return@forEach
                entry.visitedPlaces.forEach { place ->
                    if (travelIntent || matchesTokens("${place.name} ${place.areaLabel} ${place.note} ${place.resolvedCategory.label}")) {
                        results += GlobalSearchResult(
                            id = "place_${place.id}",
                            category = SearchResultCategory.PLACES,
                            title = place.name,
                            snippet = "${entry.dateKey} • ${place.areaLabel.ifBlank { place.resolvedCategory.label }}",
                            dateKey = entry.dateKey,
                            targetRoute = "journal",
                            relevance = if (travelIntent) 90 else 73
                        )
                    }
                }
            }
        }

        // 9. Memories, Life Lists, Celebrations, Trips, Capsules, People
        if (filter.category == null || filter.category == SearchResultCategory.MEMORIES) {
            lifeExtensions.trips.forEach { trip ->
                if (travelIntent || matchesTokens("${trip.name} ${trip.destination} ${trip.summaryNote}")) {
                    results += GlobalSearchResult(
                        id = "trip_${trip.id}",
                        category = SearchResultCategory.MEMORIES,
                        title = "Trip: ${trip.name}",
                        snippet = "${trip.destination} • ${trip.startDateKey} → ${trip.endDateKey}",
                        dateKey = trip.startDateKey,
                        targetRoute = "spaces",
                        relevance = if (travelIntent) 96 else 76
                    )
                }
            }
            celebrations.forEach { c ->
                if (matchesTokens("${c.title} ${c.note} ${c.type}")) {
                    results += GlobalSearchResult(
                        id = "cel_${c.id}",
                        category = SearchResultCategory.MEMORIES,
                        title = "Celebration: ${c.title}",
                        snippet = "${c.dateKey} • ${c.note.ifBlank { c.type }}",
                        dateKey = c.dateKey,
                        targetRoute = "lists",
                        relevance = 72
                    )
                }
            }
            lifeLists.forEach { item ->
                if (matchesTokens("${item.title} ${item.subtitle} ${item.note}")) {
                    results += GlobalSearchResult(
                        id = "list_${item.id}",
                        category = SearchResultCategory.MEMORIES,
                        title = item.title,
                        snippet = item.subtitle.ifBlank { item.note.ifBlank { item.category } },
                        targetRoute = "lists",
                        relevance = 68
                    )
                }
            }
        }

        return results.sortedByDescending { it.relevance }.take(80)
    }

    private fun detectMonthNumber(query: String): Int? {
        Month.entries.forEach { m ->
            val full = m.name.lowercase(Locale.US)
            val short = full.take(3)
            if (Regex("\\b($full|$short)\\b").containsMatchIn(query)) return m.value
        }
        return null
    }

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "were", "when", "what",
        "show", "find", "my", "all", "days", "day", "in", "on", "of", "to", "me"
    )
}
