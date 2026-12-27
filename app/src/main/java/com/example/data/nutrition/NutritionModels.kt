package com.example.data.nutrition

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.roundToInt

enum class MealSlot(val label: String, val shortLabel: String) {
    BREAKFAST("Breakfast", "Breakfast"),
    LUNCH("Lunch", "Lunch"),
    DINNER("Dinner", "Dinner"),
    SNACK("Snack", "Snack"),
    BEVERAGE("Beverage", "Drink")
}

enum class NutritionObjective(
    val label: String,
    val description: String,
    val emphasizeCalories: Boolean
) {
    GENERAL_WELLBEING(
        label = "General Wellbeing",
        description = "Focus on balanced meals, hydration, fibre, and mindful eating without calorie pressure.",
        emphasizeCalories = false
    ),
    WEIGHT_MAINTENANCE(
        label = "Weight Maintenance",
        description = "Steady daily nourishment with gentle calorie and macronutrient awareness.",
        emphasizeCalories = true
    ),
    WEIGHT_MANAGEMENT(
        label = "Weight Management",
        description = "Structured calorie and protein targets with high-satiety whole foods.",
        emphasizeCalories = true
    ),
    FITNESS(
        label = "Fitness & Endurance",
        description = "Balanced carbohydrates, protein, and hydration to fuel active days.",
        emphasizeCalories = true
    ),
    MUSCLE_DEVELOPMENT(
        label = "Muscle Development",
        description = "Higher protein focus alongside steady energy intake for strength recovery.",
        emphasizeCalories = true
    )
}

/**
 * Nutrient fields are strictly nullable: null means the database or user did not provide that value.
 * UI must render "—" rather than fabricating 0.
 */
data class FoodItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val brand: String = "",
    val servingDescription: String = "1 serving",
    val servingGrams: Double? = null,
    val caloriesKcal: Double? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val fiberG: Double? = null,
    val sugarG: Double? = null,
    val sourceLabel: String = "Custom",
    val isEstimate: Boolean = false,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = true
)

data class MealLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val dateKey: String,
    val slot: MealSlot,
    val foodName: String,
    val servingDescription: String = "1 serving",
    val servings: Double = 1.0,
    val caloriesKcal: Double? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val fiberG: Double? = null,
    val sugarG: Double? = null,
    val sourceLabel: String = "Manual",
    val isEstimate: Boolean = false,
    val photoPath: String? = null,
    val notes: String = "",
    val loggedAtEpochMs: Long = System.currentTimeMillis()
)

data class RecipeIngredient(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val quantityLabel: String,
    val caloriesKcal: Double? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val fiberG: Double? = null,
    val sugarG: Double? = null
)

data class CustomRecipe(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val servingsCount: Int = 2,
    val prepNotes: String = "",
    val instructions: String = "",
    val photoPath: String? = null,
    val ingredients: List<RecipeIngredient> = emptyList(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    private fun perServing(selector: (RecipeIngredient) -> Double?): Double? {
        val values = ingredients.mapNotNull(selector)
        if (values.isEmpty()) return null
        val divisor = servingsCount.coerceAtLeast(1).toDouble()
        return values.sum() / divisor
    }

    val caloriesPerServing: Double? get() = perServing { it.caloriesKcal }
    val proteinPerServing: Double? get() = perServing { it.proteinG }
    val carbsPerServing: Double? get() = perServing { it.carbsG }
    val fatPerServing: Double? get() = perServing { it.fatG }
    val fiberPerServing: Double? get() = perServing { it.fiberG }
    val sugarPerServing: Double? get() = perServing { it.sugarG }
}

data class SavedMealTemplate(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val defaultSlot: MealSlot = MealSlot.LUNCH,
    val items: List<FoodItem> = emptyList()
)

data class NutritionTargets(
    val objective: NutritionObjective = NutritionObjective.GENERAL_WELLBEING,
    val showCaloriesOnDashboard: Boolean = false,
    val dailyCaloriesKcal: Int = 2000,
    val dailyProteinG: Int = 95,
    val dailyCarbsG: Int = 220,
    val dailyFatG: Int = 65,
    val dailyFiberG: Int = 28,
    val dailyWaterLiters: Double = 2.2
)

data class NutritionJournalState(
    val targets: NutritionTargets = NutritionTargets(),
    val logs: List<MealLogEntry> = emptyList(),
    val customFoods: List<FoodItem> = emptyList(),
    val favoriteFoodIds: Set<String> = emptySet(),
    val savedMeals: List<SavedMealTemplate> = emptyList(),
    val recipes: List<CustomRecipe> = emptyList()
) {
    fun logsForDate(dateKey: String): List<MealLogEntry> =
        logs.filter { it.dateKey == dateKey }.sortedBy { it.loggedAtEpochMs }

    fun summaryForDate(dateKey: String): DailyNutritionSummary =
        NutritionAnalytics.summarizeDay(dateKey, logsForDate(dateKey))
}

data class DailyNutritionSummary(
    val dateKey: String,
    val mealCount: Int,
    val caloriesKcal: Double?,
    val proteinG: Double?,
    val carbsG: Double?,
    val fatG: Double?,
    val fiberG: Double?,
    val sugarG: Double?,
    val slotCounts: Map<MealSlot, Int>
)

data class PeriodNutritionAnalytics(
    val daysLogged: Int,
    val totalMeals: Int,
    val avgCaloriesKcal: Double?,
    val avgProteinG: Double?,
    val avgCarbsG: Double?,
    val avgFatG: Double?,
    val avgFiberG: Double?,
    val dailyCaloriesSeries: List<Pair<String, Double?>>
)

object NutritionAnalytics {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun summarizeDay(dateKey: String, entries: List<MealLogEntry>): DailyNutritionSummary {
        fun sumNullable(selector: (MealLogEntry) -> Double?): Double? {
            val vals = entries.mapNotNull(selector)
            return if (vals.isEmpty()) null else vals.sum()
        }
        return DailyNutritionSummary(
            dateKey = dateKey,
            mealCount = entries.size,
            caloriesKcal = sumNullable { it.caloriesKcal },
            proteinG = sumNullable { it.proteinG },
            carbsG = sumNullable { it.carbsG },
            fatG = sumNullable { it.fatG },
            fiberG = sumNullable { it.fiberG },
            sugarG = sumNullable { it.sugarG },
            slotCounts = MealSlot.entries.associateWith { slot -> entries.count { it.slot == slot } }
        )
    }

    fun summarizeLastDays(
        logs: List<MealLogEntry>,
        endDateKey: String,
        dayCount: Int
    ): PeriodNutritionAnalytics {
        val endDate = runCatching { LocalDate.parse(endDateKey, dateFormatter) }.getOrElse { LocalDate.now() }
        val keys = (dayCount - 1 downTo 0).map { offset -> endDate.minusDays(offset.toLong()).format(dateFormatter) }
        val grouped = logs.groupBy { it.dateKey }
        val daySummaries = keys.map { key -> summarizeDay(key, grouped[key].orEmpty()) }
        val activeDays = daySummaries.filter { it.mealCount > 0 }
        fun avgOf(selector: (DailyNutritionSummary) -> Double?): Double? {
            val vals = activeDays.mapNotNull(selector)
            return if (vals.isEmpty()) null else vals.average()
        }
        return PeriodNutritionAnalytics(
            daysLogged = activeDays.size,
            totalMeals = activeDays.sumOf { it.mealCount },
            avgCaloriesKcal = avgOf { it.caloriesKcal },
            avgProteinG = avgOf { it.proteinG },
            avgCarbsG = avgOf { it.carbsG },
            avgFatG = avgOf { it.fatG },
            avgFiberG = avgOf { it.fiberG },
            dailyCaloriesSeries = daySummaries.map { it.dateKey to it.caloriesKcal }
        )
    }

    fun summarizeMonth(logs: List<MealLogEntry>, yearMonth: YearMonth): PeriodNutritionAnalytics {
        val prefix = "${yearMonth.year}-${yearMonth.monthValue.toString().padStart(2, '0')}-"
        val monthLogs = logs.filter { it.dateKey.startsWith(prefix) }
        val grouped = monthLogs.groupBy { it.dateKey }
        val keys = (1..yearMonth.lengthOfMonth()).map { d ->
            "$prefix${d.toString().padStart(2, '0')}"
        }
        val daySummaries = keys.map { key -> summarizeDay(key, grouped[key].orEmpty()) }
        val activeDays = daySummaries.filter { it.mealCount > 0 }
        fun avgOf(selector: (DailyNutritionSummary) -> Double?): Double? {
            val vals = activeDays.mapNotNull(selector)
            return if (vals.isEmpty()) null else vals.average()
        }
        return PeriodNutritionAnalytics(
            daysLogged = activeDays.size,
            totalMeals = activeDays.sumOf { it.mealCount },
            avgCaloriesKcal = avgOf { it.caloriesKcal },
            avgProteinG = avgOf { it.proteinG },
            avgCarbsG = avgOf { it.carbsG },
            avgFatG = avgOf { it.fatG },
            avgFiberG = avgOf { it.fiberG },
            dailyCaloriesSeries = daySummaries.map { it.dateKey to it.caloriesKcal }
        )
    }

    fun formatNutrient(value: Double?, unit: String): String {
        if (value == null) return "—"
        return if (unit == "kcal") "${value.roundToInt()} kcal" else "${(value * 10.0).roundToInt() / 10.0} $unit"
    }
}

/**
 * Curated offline whole-food reference table (standard USDA/generic reference estimates) so users
 * can log whole foods seamlessly offline, clearly labeled as "Reference (Est.)".
 */
object CuratedWholeFoodsLibrary {
    val items: List<FoodItem> = listOf(
        FoodItem(
            id = "ref_oatmeal",
            name = "Rolled Oats (cooked)",
            servingDescription = "1 bowl (240 g)",
            servingGrams = 240.0,
            caloriesKcal = 166.0,
            proteinG = 5.9,
            carbsG = 28.1,
            fatG = 3.6,
            fiberG = 4.0,
            sugarG = 0.6,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_eggs",
            name = "Boiled Eggs",
            servingDescription = "2 large eggs",
            servingGrams = 100.0,
            caloriesKcal = 155.0,
            proteinG = 12.6,
            carbsG = 1.1,
            fatG = 10.6,
            fiberG = 0.0,
            sugarG = 1.1,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_greek_yogurt",
            name = "Plain Greek Yogurt",
            servingDescription = "1 cup (170 g)",
            servingGrams = 170.0,
            caloriesKcal = 100.0,
            proteinG = 17.0,
            carbsG = 6.0,
            fatG = 0.7,
            fiberG = 0.0,
            sugarG = 5.5,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_avocado_toast",
            name = "Avocado Sourdough Toast",
            servingDescription = "1 slice with 1/2 avocado",
            servingGrams = 135.0,
            caloriesKcal = 250.0,
            proteinG = 6.5,
            carbsG = 26.0,
            fatG = 13.5,
            fiberG = 6.5,
            sugarG = 1.5,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_chicken_breast",
            name = "Grilled Chicken Breast",
            servingDescription = "150 g cooked",
            servingGrams = 150.0,
            caloriesKcal = 248.0,
            proteinG = 46.5,
            carbsG = 0.0,
            fatG = 5.4,
            fiberG = 0.0,
            sugarG = 0.0,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_salmon",
            name = "Baked Salmon Fillet",
            servingDescription = "150 g cooked",
            servingGrams = 150.0,
            caloriesKcal = 312.0,
            proteinG = 33.0,
            carbsG = 0.0,
            fatG = 18.6,
            fiberG = 0.0,
            sugarG = 0.0,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_lentil_dal",
            name = "Cooked Lentil Dal",
            servingDescription = "1 bowl (200 g)",
            servingGrams = 200.0,
            caloriesKcal = 230.0,
            proteinG = 15.0,
            carbsG = 34.0,
            fatG = 4.0,
            fiberG = 10.5,
            sugarG = 2.5,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_tofu_stirfry",
            name = "Tofu & Vegetable Stir-Fry",
            servingDescription = "1 bowl (280 g)",
            servingGrams = 280.0,
            caloriesKcal = 290.0,
            proteinG = 18.5,
            carbsG = 18.0,
            fatG = 16.0,
            fiberG = 5.8,
            sugarG = 5.0,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_quinoa_salad",
            name = "Quinoa & Greens Bowl",
            servingDescription = "1 bowl (260 g)",
            servingGrams = 260.0,
            caloriesKcal = 320.0,
            proteinG = 11.5,
            carbsG = 44.0,
            fatG = 11.0,
            fiberG = 7.4,
            sugarG = 4.2,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_brown_rice",
            name = "Steamed Brown Rice",
            servingDescription = "1 cup cooked (195 g)",
            servingGrams = 195.0,
            caloriesKcal = 218.0,
            proteinG = 4.5,
            carbsG = 45.8,
            fatG = 1.6,
            fiberG = 3.5,
            sugarG = 0.7,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_banana",
            name = "Banana",
            servingDescription = "1 medium (118 g)",
            servingGrams = 118.0,
            caloriesKcal = 105.0,
            proteinG = 1.3,
            carbsG = 27.0,
            fatG = 0.4,
            fiberG = 3.1,
            sugarG = 14.4,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_apple",
            name = "Crisp Apple",
            servingDescription = "1 medium (182 g)",
            servingGrams = 182.0,
            caloriesKcal = 95.0,
            proteinG = 0.5,
            carbsG = 25.1,
            fatG = 0.3,
            fiberG = 4.4,
            sugarG = 18.9,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_almonds",
            name = "Raw Almonds",
            servingDescription = "1 handful (28 g)",
            servingGrams = 28.0,
            caloriesKcal = 164.0,
            proteinG = 6.0,
            carbsG = 6.1,
            fatG = 14.2,
            fiberG = 3.5,
            sugarG = 1.2,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_green_tea",
            name = "Brewed Green Tea",
            servingDescription = "1 mug (240 ml)",
            servingGrams = 240.0,
            caloriesKcal = 2.0,
            proteinG = 0.0,
            carbsG = 0.0,
            fatG = 0.0,
            fiberG = 0.0,
            sugarG = 0.0,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        ),
        FoodItem(
            id = "ref_latte",
            name = "Caffe Latte",
            servingDescription = "1 cup (240 ml)",
            servingGrams = 240.0,
            caloriesKcal = 120.0,
            proteinG = 6.5,
            carbsG = 10.0,
            fatG = 6.0,
            fiberG = 0.0,
            sugarG = 9.5,
            sourceLabel = "Reference (Est.)",
            isEstimate = true,
            isCustom = false
        )
    )
}

object NutritionCodec {
    fun encode(state: NutritionJournalState): String {
        val root = JSONObject()
        val t = state.targets
        root.put(
            "targets",
            JSONObject()
                .put("objective", t.objective.name)
                .put("showCaloriesOnDashboard", t.showCaloriesOnDashboard)
                .put("dailyCaloriesKcal", t.dailyCaloriesKcal)
                .put("dailyProteinG", t.dailyProteinG)
                .put("dailyCarbsG", t.dailyCarbsG)
                .put("dailyFatG", t.dailyFatG)
                .put("dailyFiberG", t.dailyFiberG)
                .put("dailyWaterLiters", t.dailyWaterLiters)
        )
        root.put("logs", JSONArray().apply {
            state.logs.forEach { log ->
                put(
                    JSONObject()
                        .put("id", log.id)
                        .put("dateKey", log.dateKey)
                        .put("slot", log.slot.name)
                        .put("foodName", log.foodName)
                        .put("servingDescription", log.servingDescription)
                        .put("servings", log.servings)
                        .putOptDouble("caloriesKcal", log.caloriesKcal)
                        .putOptDouble("proteinG", log.proteinG)
                        .putOptDouble("carbsG", log.carbsG)
                        .putOptDouble("fatG", log.fatG)
                        .putOptDouble("fiberG", log.fiberG)
                        .putOptDouble("sugarG", log.sugarG)
                        .put("sourceLabel", log.sourceLabel)
                        .put("isEstimate", log.isEstimate)
                        .put("photoPath", log.photoPath ?: JSONObject.NULL)
                        .put("notes", log.notes)
                        .put("loggedAtEpochMs", log.loggedAtEpochMs)
                )
            }
        })
        root.put("customFoods", JSONArray().apply {
            state.customFoods.forEach { put(encodeFood(it)) }
        })
        root.put("favoriteFoodIds", JSONArray().apply {
            state.favoriteFoodIds.forEach { put(it) }
        })
        root.put("savedMeals", JSONArray().apply {
            state.savedMeals.forEach { meal ->
                put(
                    JSONObject()
                        .put("id", meal.id)
                        .put("title", meal.title)
                        .put("defaultSlot", meal.defaultSlot.name)
                        .put("items", JSONArray().apply { meal.items.forEach { put(encodeFood(it)) } })
                )
            }
        })
        root.put("recipes", JSONArray().apply {
            state.recipes.forEach { recipe ->
                put(
                    JSONObject()
                        .put("id", recipe.id)
                        .put("title", recipe.title)
                        .put("servingsCount", recipe.servingsCount)
                        .put("prepNotes", recipe.prepNotes)
                        .put("instructions", recipe.instructions)
                        .put("photoPath", recipe.photoPath ?: JSONObject.NULL)
                        .put("updatedAtEpochMs", recipe.updatedAtEpochMs)
                        .put("ingredients", JSONArray().apply {
                            recipe.ingredients.forEach { ing ->
                                put(
                                    JSONObject()
                                        .put("id", ing.id)
                                        .put("name", ing.name)
                                        .put("quantityLabel", ing.quantityLabel)
                                        .putOptDouble("caloriesKcal", ing.caloriesKcal)
                                        .putOptDouble("proteinG", ing.proteinG)
                                        .putOptDouble("carbsG", ing.carbsG)
                                        .putOptDouble("fatG", ing.fatG)
                                        .putOptDouble("fiberG", ing.fiberG)
                                        .putOptDouble("sugarG", ing.sugarG)
                                )
                            }
                        })
                )
            }
        })
        return root.toString()
    }

    fun decode(raw: String?): NutritionJournalState {
        if (raw.isNullOrBlank()) return NutritionJournalState()
        return runCatching {
            val root = JSONObject(raw)
            val tObj = root.optJSONObject("targets")
            val objective = runCatching {
                NutritionObjective.valueOf(tObj?.optString("objective") ?: "")
            }.getOrDefault(NutritionObjective.GENERAL_WELLBEING)
            val targets = if (tObj != null) {
                NutritionTargets(
                    objective = objective,
                    showCaloriesOnDashboard = tObj.optBoolean("showCaloriesOnDashboard", objective.emphasizeCalories),
                    dailyCaloriesKcal = tObj.optInt("dailyCaloriesKcal", 2000),
                    dailyProteinG = tObj.optInt("dailyProteinG", 95),
                    dailyCarbsG = tObj.optInt("dailyCarbsG", 220),
                    dailyFatG = tObj.optInt("dailyFatG", 65),
                    dailyFiberG = tObj.optInt("dailyFiberG", 28),
                    dailyWaterLiters = tObj.optDouble("dailyWaterLiters", 2.2)
                )
            } else NutritionTargets()

            val logs = mutableListOf<MealLogEntry>()
            val logsArr = root.optJSONArray("logs")
            if (logsArr != null) {
                for (i in 0 until logsArr.length()) {
                    val o = logsArr.optJSONObject(i) ?: continue
                    val slot = runCatching { MealSlot.valueOf(o.optString("slot")) }.getOrDefault(MealSlot.LUNCH)
                    logs += MealLogEntry(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        dateKey = o.optString("dateKey"),
                        slot = slot,
                        foodName = o.optString("foodName"),
                        servingDescription = o.optString("servingDescription", "1 serving"),
                        servings = o.optDouble("servings", 1.0),
                        caloriesKcal = o.optNullableDouble("caloriesKcal"),
                        proteinG = o.optNullableDouble("proteinG"),
                        carbsG = o.optNullableDouble("carbsG"),
                        fatG = o.optNullableDouble("fatG"),
                        fiberG = o.optNullableDouble("fiberG"),
                        sugarG = o.optNullableDouble("sugarG"),
                        sourceLabel = o.optString("sourceLabel", "Manual"),
                        isEstimate = o.optBoolean("isEstimate", false),
                        photoPath = o.optString("photoPath").takeIf { it.isNotBlank() && it != "null" },
                        notes = o.optString("notes", ""),
                        loggedAtEpochMs = o.optLong("loggedAtEpochMs", System.currentTimeMillis())
                    )
                }
            }

            val customFoods = mutableListOf<FoodItem>()
            val cfArr = root.optJSONArray("customFoods")
            if (cfArr != null) {
                for (i in 0 until cfArr.length()) {
                    cfArr.optJSONObject(i)?.let { customFoods += decodeFood(it) }
                }
            }

            val favoriteIds = mutableSetOf<String>()
            val favArr = root.optJSONArray("favoriteFoodIds")
            if (favArr != null) {
                for (i in 0 until favArr.length()) {
                    favArr.optString(i).takeIf { it.isNotBlank() }?.let { favoriteIds += it }
                }
            }

            val savedMeals = mutableListOf<SavedMealTemplate>()
            val smArr = root.optJSONArray("savedMeals")
            if (smArr != null) {
                for (i in 0 until smArr.length()) {
                    val o = smArr.optJSONObject(i) ?: continue
                    val items = mutableListOf<FoodItem>()
                    val iArr = o.optJSONArray("items")
                    if (iArr != null) {
                        for (j in 0 until iArr.length()) {
                            iArr.optJSONObject(j)?.let { items += decodeFood(it) }
                        }
                    }
                    savedMeals += SavedMealTemplate(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title"),
                        defaultSlot = runCatching { MealSlot.valueOf(o.optString("defaultSlot")) }.getOrDefault(MealSlot.LUNCH),
                        items = items
                    )
                }
            }

            val recipes = mutableListOf<CustomRecipe>()
            val rArr = root.optJSONArray("recipes")
            if (rArr != null) {
                for (i in 0 until rArr.length()) {
                    val o = rArr.optJSONObject(i) ?: continue
                    val ingredients = mutableListOf<RecipeIngredient>()
                    val ingArr = o.optJSONArray("ingredients")
                    if (ingArr != null) {
                        for (j in 0 until ingArr.length()) {
                            val io = ingArr.optJSONObject(j) ?: continue
                            ingredients += RecipeIngredient(
                                id = io.optString("id", UUID.randomUUID().toString()),
                                name = io.optString("name"),
                                quantityLabel = io.optString("quantityLabel"),
                                caloriesKcal = io.optNullableDouble("caloriesKcal"),
                                proteinG = io.optNullableDouble("proteinG"),
                                carbsG = io.optNullableDouble("carbsG"),
                                fatG = io.optNullableDouble("fatG"),
                                fiberG = io.optNullableDouble("fiberG"),
                                sugarG = io.optNullableDouble("sugarG")
                            )
                        }
                    }
                    recipes += CustomRecipe(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title"),
                        servingsCount = o.optInt("servingsCount", 2).coerceAtLeast(1),
                        prepNotes = o.optString("prepNotes", ""),
                        instructions = o.optString("instructions", ""),
                        photoPath = o.optString("photoPath").takeIf { it.isNotBlank() && it != "null" },
                        ingredients = ingredients,
                        updatedAtEpochMs = o.optLong("updatedAtEpochMs", System.currentTimeMillis())
                    )
                }
            }

            NutritionJournalState(
                targets = targets,
                logs = logs,
                customFoods = customFoods,
                favoriteFoodIds = favoriteIds,
                savedMeals = savedMeals,
                recipes = recipes
            )
        }.getOrDefault(NutritionJournalState())
    }

    private fun encodeFood(f: FoodItem): JSONObject = JSONObject()
        .put("id", f.id)
        .put("name", f.name)
        .put("brand", f.brand)
        .put("servingDescription", f.servingDescription)
        .putOptDouble("servingGrams", f.servingGrams)
        .putOptDouble("caloriesKcal", f.caloriesKcal)
        .putOptDouble("proteinG", f.proteinG)
        .putOptDouble("carbsG", f.carbsG)
        .putOptDouble("fatG", f.fatG)
        .putOptDouble("fiberG", f.fiberG)
        .putOptDouble("sugarG", f.sugarG)
        .put("sourceLabel", f.sourceLabel)
        .put("isEstimate", f.isEstimate)
        .put("isFavorite", f.isFavorite)
        .put("isCustom", f.isCustom)

    private fun decodeFood(o: JSONObject): FoodItem = FoodItem(
        id = o.optString("id", UUID.randomUUID().toString()),
        name = o.optString("name"),
        brand = o.optString("brand", ""),
        servingDescription = o.optString("servingDescription", "1 serving"),
        servingGrams = o.optNullableDouble("servingGrams"),
        caloriesKcal = o.optNullableDouble("caloriesKcal"),
        proteinG = o.optNullableDouble("proteinG"),
        carbsG = o.optNullableDouble("carbsG"),
        fatG = o.optNullableDouble("fatG"),
        fiberG = o.optNullableDouble("fiberG"),
        sugarG = o.optNullableDouble("sugarG"),
        sourceLabel = o.optString("sourceLabel", "Custom"),
        isEstimate = o.optBoolean("isEstimate", false),
        isFavorite = o.optBoolean("isFavorite", false),
        isCustom = o.optBoolean("isCustom", true)
    )

    private fun JSONObject.putOptDouble(key: String, value: Double?): JSONObject {
        if (value == null || value.isNaN() || value.isInfinite()) {
            put(key, JSONObject.NULL)
        } else {
            put(key, value)
        }
        return this
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isNaN() || v.isInfinite()) null else v
    }
}
