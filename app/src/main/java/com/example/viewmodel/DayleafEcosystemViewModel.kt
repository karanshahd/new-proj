package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.challenges.ChallengeCategory
import com.example.data.challenges.ChallengeCodec
import com.example.data.challenges.ChallengeStatus
import com.example.data.challenges.PersonalChallenge
import com.example.data.challenges.PersonalChallengesState
import com.example.data.languages.DailyLanguagesCodec
import com.example.data.languages.DailyLanguagesState
import com.example.data.languages.LanguageEnrollment
import com.example.data.languages.LanguageLessonLog
import com.example.data.languages.SpacedRepetitionSm2
import com.example.data.languages.VocabItem
import com.example.data.local.DayleafDao
import com.example.data.nutrition.CustomRecipe
import com.example.data.nutrition.FoodItem
import com.example.data.nutrition.MealLogEntry
import com.example.data.nutrition.NutritionCodec
import com.example.data.nutrition.NutritionJournalState
import com.example.data.nutrition.NutritionTargets
import com.example.data.nutrition.SavedMealTemplate
import com.example.data.finance.RecurringSubscription
import com.example.data.finance.SubscriptionsCodec
import com.example.data.finance.SubscriptionsState
import com.example.data.scrapbook.ScrapbookCodec
import com.example.data.scrapbook.ScrapbookCollection
import com.example.data.scrapbook.ScrapbookPage
import com.example.data.scrapbook.ScrapbookTemplates
import com.example.data.scrapbook.ScrapbookWorkspaceState
import com.example.data.social.FriendCircleCodec
import com.example.data.social.FriendCircleState
import com.example.data.social.FriendDashboardSnapshot
import com.example.data.social.FriendSharePrivacy
import com.example.data.yearbook.YearbookCodec
import com.example.data.yearbook.YearbookCustomization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray

/**
 * Modular ViewModel backing Dayleaf's expanded personal ecosystem:
 * Digital Scrapbook, Daily Languages, Nutrition Journal, Personal Challenges,
 * Annual Yearbook customization, and Offline Global Search history.
 *
 * Persisted cleanly via DayleafDatabase's existing reactive `life_modules` SQLite table.
 */
class DayleafEcosystemViewModel(
    private val dao: DayleafDao
) : ViewModel() {

    val scrapbookState: StateFlow<ScrapbookWorkspaceState> = dao.observeLifeModuleJson(KEY_SCRAPBOOK)
        .map { ScrapbookCodec.decode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScrapbookWorkspaceState())

    val languagesState: StateFlow<DailyLanguagesState> = dao.observeLifeModuleJson(KEY_LANGUAGES)
        .map { DailyLanguagesCodec.decode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DailyLanguagesState())

    val nutritionState: StateFlow<NutritionJournalState> = dao.observeLifeModuleJson(KEY_NUTRITION)
        .map { NutritionCodec.decode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NutritionJournalState())

    val challengesState: StateFlow<PersonalChallengesState> = dao.observeLifeModuleJson(KEY_CHALLENGES)
        .map { ChallengeCodec.decode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PersonalChallengesState())

    val yearbookCustomization: StateFlow<YearbookCustomization> = dao.observeLifeModuleJson(KEY_YEARBOOK)
        .map { YearbookCodec.decode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), YearbookCustomization())

    val recentSearches: StateFlow<List<String>> = dao.observeLifeModuleJson(KEY_SEARCH_HISTORY)
        .map { raw -> decodeStringList(raw) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val subscriptionsState: StateFlow<SubscriptionsState> = dao.observeLifeModuleJson(KEY_SUBSCRIPTIONS)
        .map { SubscriptionsCodec.decode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SubscriptionsState())

    val friendCircleState: StateFlow<FriendCircleState> = dao.observeLifeModuleJson(KEY_FRIEND_CIRCLE)
        .map { FriendCircleCodec.decode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FriendCircleState())

    // --- Digital Scrapbook ---

    fun upsertScrapbookPage(page: ScrapbookPage) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = scrapbookState.value
            val updatedPages = current.pages.filterNot { it.id == page.id } + page.copy(updatedAtMillis = System.currentTimeMillis())
            persistScrapbook(current.copy(pages = updatedPages))
            autoCheckInChallengeCategory(ChallengeCategory.JOURNALING, page.dateKey)
        }
    }

    fun deleteScrapbookPage(pageId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = scrapbookState.value
            persistScrapbook(current.copy(pages = current.pages.filterNot { it.id == pageId }))
        }
    }

    fun duplicateScrapbookPage(page: ScrapbookPage) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = scrapbookState.value
            val sameDateCount = current.pages.count { it.dateKey == page.dateKey }
            val copy = page.copy(
                id = java.util.UUID.randomUUID().toString(),
                pageOrder = sameDateCount,
                title = if (page.title.isBlank()) "Copy" else "${page.title} (Copy)",
                createdAtMillis = System.currentTimeMillis(),
                updatedAtMillis = System.currentTimeMillis()
            )
            persistScrapbook(current.copy(pages = current.pages + copy))
        }
    }

    fun reorderScrapbookDatePages(dateKey: String, pageId: String, direction: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = scrapbookState.value
            val datePages = current.pages.filter { it.dateKey == dateKey }.sortedBy { it.pageOrder }.toMutableList()
            val idx = datePages.indexOfFirst { it.id == pageId }
            val targetIdx = idx + direction
            if (idx !in datePages.indices || targetIdx !in datePages.indices) return@launch
            val item = datePages.removeAt(idx)
            datePages.add(targetIdx, item)
            val reindexed = datePages.mapIndexed { order, p -> p.copy(pageOrder = order) }
            val others = current.pages.filterNot { it.dateKey == dateKey }
            persistScrapbook(current.copy(pages = others + reindexed))
        }
    }

    fun addScrapbookCollection(collection: ScrapbookCollection) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = scrapbookState.value
            val updated = current.collections.filterNot { it.id == collection.id } + collection
            persistScrapbook(current.copy(collections = updated))
        }
    }

    fun deleteScrapbookCollection(collectionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = scrapbookState.value
            persistScrapbook(
                current.copy(
                    collections = current.collections.filterNot { it.id == collectionId },
                    pages = current.pages.map { p -> if (p.collectionId == collectionId) p.copy(collectionId = "") else p }
                )
            )
        }
    }

    fun setExplanationLanguage(language: String) {
        val clean = language.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = languagesState.value
            persistLanguages(current.copy(explanationLanguage = clean))
        }
    }

    fun duplicateClassicDiaryToScrapbook(entry: DailyEntry): ScrapbookPage {
        val copy = ScrapbookTemplates.duplicateFromDailyEntry(entry)
        upsertScrapbookPage(copy)
        return copy
    }

    private suspend fun persistScrapbook(state: ScrapbookWorkspaceState) {
        dao.upsertLifeModuleJson(KEY_SCRAPBOOK, ScrapbookCodec.encode(state))
    }

    // --- Daily Languages ---

    fun setActiveLanguage(languageCode: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = languagesState.value
            val enrollments = if (current.enrollments.any { it.languageCode == languageCode }) {
                current.enrollments
            } else {
                current.enrollments + LanguageEnrollment(languageCode = languageCode)
            }
            persistLanguages(current.copy(enrollments = enrollments, activeLanguageCode = languageCode))
        }
    }

    fun upsertLanguageEnrollment(enrollment: LanguageEnrollment, explanationLanguage: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = languagesState.value
            val updated = current.enrollments.filterNot { it.languageCode == enrollment.languageCode } + enrollment
            persistLanguages(
                current.copy(
                    explanationLanguage = explanationLanguage?.takeIf { it.isNotBlank() } ?: current.explanationLanguage,
                    enrollments = updated,
                    activeLanguageCode = enrollment.languageCode
                )
            )
        }
    }

    fun recordVocabReview(vocab: VocabItem, quality: Int, todayKey: String = DateUtils.todayKey()) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = languagesState.value
            val existing = current.vocabProgress.firstOrNull { it.vocabId == vocab.id }
            val nextProgress = SpacedRepetitionSm2.applyReview(existing, vocab, quality, todayKey)
            val updatedProgress = current.vocabProgress.filterNot { it.vocabId == vocab.id } + nextProgress
            persistLanguages(current.copy(vocabProgress = updatedProgress))
        }
    }

    fun recordLanguageLesson(
        languageCode: String,
        minutesSpent: Int,
        quizCorrect: Int,
        quizTotal: Int,
        wordsPracticed: Int,
        dateKey: String = DateUtils.todayKey()
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = languagesState.value
            val log = LanguageLessonLog(
                dateKey = dateKey,
                languageCode = languageCode,
                minutesSpent = minutesSpent.coerceAtLeast(1),
                quizCorrect = quizCorrect.coerceAtLeast(0),
                quizTotal = quizTotal.coerceAtLeast(0),
                wordsPracticed = wordsPracticed.coerceAtLeast(1)
            )
            persistLanguages(current.copy(lessonLogs = current.lessonLogs + log))
            autoCheckInChallengeCategory(ChallengeCategory.LANGUAGE, dateKey)
        }
    }

    private suspend fun persistLanguages(state: DailyLanguagesState) {
        dao.upsertLifeModuleJson(KEY_LANGUAGES, DailyLanguagesCodec.encode(state))
    }

    // --- Nutrition Journal ---

    fun logMeal(entry: MealLogEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = nutritionState.value
            persistNutrition(current.copy(logs = current.logs + entry))
        }
    }

    fun deleteMealLog(logId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = nutritionState.value
            persistNutrition(current.copy(logs = current.logs.filterNot { it.id == logId }))
        }
    }

    fun saveCustomFood(item: FoodItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = nutritionState.value
            val next = current.customFoods.filterNot { it.id == item.id } + item
            persistNutrition(current.copy(customFoods = next))
        }
    }

    fun toggleFavoriteFood(foodId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = nutritionState.value
            val nextFavs = if (foodId in current.favoriteFoodIds) current.favoriteFoodIds - foodId else current.favoriteFoodIds + foodId
            persistNutrition(current.copy(favoriteFoodIds = nextFavs))
        }
    }

    fun saveMealTemplate(template: SavedMealTemplate) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = nutritionState.value
            val next = current.savedMeals.filterNot { it.id == template.id } + template
            persistNutrition(current.copy(savedMeals = next))
        }
    }

    fun saveRecipe(recipe: CustomRecipe) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = nutritionState.value
            val next = current.recipes.filterNot { it.id == recipe.id } + recipe
            persistNutrition(current.copy(recipes = next))
        }
    }

    fun deleteRecipe(recipeId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = nutritionState.value
            persistNutrition(current.copy(recipes = current.recipes.filterNot { it.id == recipeId }))
        }
    }

    fun updateNutritionTargets(targets: NutritionTargets) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = nutritionState.value
            persistNutrition(current.copy(targets = targets))
        }
    }

    private suspend fun persistNutrition(state: NutritionJournalState) {
        dao.upsertLifeModuleJson(KEY_NUTRITION, NutritionCodec.encode(state))
    }

    // --- Personal Challenges ---

    fun createChallenge(challenge: PersonalChallenge) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = challengesState.value
            persistChallenges(current.copy(challenges = current.challenges + challenge))
        }
    }

    fun toggleChallengeCheckIn(challengeId: String, dateKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = challengesState.value
            val updated = current.challenges.map { ch ->
                if (ch.id != challengeId) return@map ch
                val nextDates = if (dateKey in ch.completedDateKeys) ch.completedDateKeys - dateKey else ch.completedDateKeys + dateKey
                val nextStatus = when {
                    nextDates.size >= ch.durationDays -> ChallengeStatus.COMPLETED
                    ch.status == ChallengeStatus.COMPLETED -> ChallengeStatus.ACTIVE
                    else -> ch.status
                }
                ch.copy(
                    completedDateKeys = nextDates,
                    status = nextStatus,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            }
            persistChallenges(current.copy(challenges = updated))
        }
    }

    fun updateChallengeStatus(challengeId: String, status: ChallengeStatus) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = challengesState.value
            val updated = current.challenges.map { ch ->
                if (ch.id == challengeId) ch.copy(status = status, updatedAtEpochMs = System.currentTimeMillis()) else ch
            }
            persistChallenges(current.copy(challenges = updated))
        }
    }

    fun deleteChallenge(challengeId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = challengesState.value
            persistChallenges(current.copy(challenges = current.challenges.filterNot { it.id == challengeId }))
        }
    }

    fun notifyCategoryActivity(category: ChallengeCategory, dateKey: String = DateUtils.todayKey()) {
        viewModelScope.launch(Dispatchers.IO) {
            autoCheckInChallengeCategory(category, dateKey)
        }
    }

    private suspend fun autoCheckInChallengeCategory(category: ChallengeCategory, dateKey: String) {
        val current = challengesState.value
        var changed = false
        val updated = current.challenges.map { ch ->
            if (ch.status == ChallengeStatus.ACTIVE && ch.category == category && dateKey !in ch.completedDateKeys) {
                changed = true
                val nextDates = ch.completedDateKeys + dateKey
                ch.copy(
                    completedDateKeys = nextDates,
                    status = if (nextDates.size >= ch.durationDays) ChallengeStatus.COMPLETED else ch.status,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            } else ch
        }
        if (changed) {
            persistChallenges(current.copy(challenges = updated))
        }
    }

    private suspend fun persistChallenges(state: PersonalChallengesState) {
        dao.upsertLifeModuleJson(KEY_CHALLENGES, ChallengeCodec.encode(state))
    }

    // --- Yearbook ---

    fun updateYearbookCustomization(customization: YearbookCustomization) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertLifeModuleJson(KEY_YEARBOOK, YearbookCodec.encode(customization))
        }
    }

    // --- Global Search History ---

    fun recordSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = (listOf(clean) + recentSearches.value.filterNot { it.equals(clean, ignoreCase = true) }).take(10)
            dao.upsertLifeModuleJson(KEY_SEARCH_HISTORY, JSONArray(updated).toString())
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertLifeModuleJson(KEY_SEARCH_HISTORY, "[]")
        }
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    // --- Subscriptions & Safe-to-Spend ---

    fun upsertSubscription(subscription: RecurringSubscription) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = subscriptionsState.value
            val updated = current.subscriptions.filterNot { it.id == subscription.id } + subscription
            dao.upsertLifeModuleJson(KEY_SUBSCRIPTIONS, SubscriptionsCodec.encode(current.copy(subscriptions = updated)))
        }
    }

    fun deleteSubscription(subscriptionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = subscriptionsState.value
            val updated = current.subscriptions.filterNot { it.id == subscriptionId }
            dao.upsertLifeModuleJson(KEY_SUBSCRIPTIONS, SubscriptionsCodec.encode(current.copy(subscriptions = updated)))
        }
    }

    fun markSubscriptionPaid(subscription: RecurringSubscription, todayKey: String = DateUtils.todayKey()) {
        viewModelScope.launch(Dispatchers.IO) {
            val nextDate = subscription.billingCycle.advanceDateKey(
                if (subscription.nextRenewalDateKey >= todayKey) subscription.nextRenewalDateKey else todayKey
            )
            val updatedItem = subscription.copy(
                lastPaidDateKey = todayKey,
                nextRenewalDateKey = nextDate
            )
            val current = subscriptionsState.value
            val updated = current.subscriptions.filterNot { it.id == subscription.id } + updatedItem
            dao.upsertLifeModuleJson(KEY_SUBSCRIPTIONS, SubscriptionsCodec.encode(current.copy(subscriptions = updated)))
        }
    }

    fun setMonthlyBudgetOverride(budget: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = subscriptionsState.value
            val next = current.copy(monthlyBudgetOverride = budget.takeIf { it > 0.0 })
            dao.upsertLifeModuleJson(KEY_SUBSCRIPTIONS, SubscriptionsCodec.encode(next))
        }
    }

    // --- Friend Circle & Rankings ---

    fun updateFriendCircleProfile(
        displayName: String,
        avatarEmoji: String,
        tagline: String,
        privacy: FriendSharePrivacy
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = friendCircleState.value
            val updated = current.copy(
                myDisplayName = displayName.trim().take(40),
                myAvatarEmoji = avatarEmoji.trim().take(8).ifBlank { "🌿" },
                myTagline = tagline.trim().take(80),
                privacy = privacy
            )
            dao.upsertLifeModuleJson(KEY_FRIEND_CIRCLE, FriendCircleCodec.encode(updated))
        }
    }

    fun upsertFriendSnapshot(snapshot: FriendDashboardSnapshot) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = friendCircleState.value
            val updatedFriends = current.friends.filterNot { it.friendId == snapshot.friendId } + snapshot
            dao.upsertLifeModuleJson(
                KEY_FRIEND_CIRCLE,
                FriendCircleCodec.encode(current.copy(friends = updatedFriends))
            )
        }
    }

    fun removeFriendSnapshot(friendId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = friendCircleState.value
            val updatedFriends = current.friends.filterNot { it.friendId == friendId }
            dao.upsertLifeModuleJson(
                KEY_FRIEND_CIRCLE,
                FriendCircleCodec.encode(current.copy(friends = updatedFriends))
            )
        }
    }

    companion object {
        const val KEY_SCRAPBOOK = "scrapbook_workspace"
        const val KEY_LANGUAGES = "daily_languages"
        const val KEY_NUTRITION = "nutrition_journal"
        const val KEY_CHALLENGES = "personal_challenges"
        const val KEY_YEARBOOK = "yearbook_editions"
        const val KEY_SEARCH_HISTORY = "search_history"
        const val KEY_SUBSCRIPTIONS = "subscriptions_budget"
        const val KEY_FRIEND_CIRCLE = "friend_circle"
    }
}
