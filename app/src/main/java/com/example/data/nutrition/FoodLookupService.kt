package com.example.data.nutrition

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class FoodSearchResult(
    val items: List<FoodItem>,
    val usedOnlineDatabase: Boolean,
    val statusMessage: String? = null
)

/**
 * Privacy-respecting public food lookup using the free Open Food Facts HTTPS search endpoint,
 * paired with local custom foods and curated reference whole foods. Never fabricates missing nutrients.
 */
object FoodLookupService {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun searchFoods(
        query: String,
        customFoods: List<FoodItem>,
        allowOnlineSearch: Boolean = true
    ): FoodSearchResult = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val localMatches = (customFoods + CuratedWholeFoodsLibrary.items).filter { item ->
            trimmed.isEmpty() ||
                item.name.contains(trimmed, ignoreCase = true) ||
                item.brand.contains(trimmed, ignoreCase = true)
        }

        if (!allowOnlineSearch || trimmed.length < 2) {
            return@withContext FoodSearchResult(
                items = localMatches,
                usedOnlineDatabase = false
            )
        }

        val remoteItems = runCatching { fetchOpenFoodFacts(trimmed) }.getOrNull()
        if (remoteItems == null) {
            return@withContext FoodSearchResult(
                items = localMatches,
                usedOnlineDatabase = false,
                statusMessage = "Showing offline & custom foods (online food catalog unavailable)."
            )
        }

        val merged = (localMatches + remoteItems).distinctBy {
            "${it.name.lowercase()}|${it.brand.lowercase()}"
        }
        FoodSearchResult(
            items = merged,
            usedOnlineDatabase = true,
            statusMessage = if (remoteItems.isEmpty()) "Showing your saved & reference foods." else "Includes estimates from Open Food Facts."
        )
    }

    private fun fetchOpenFoodFacts(query: String): List<FoodItem> {
        val url = "https://world.openfoodfacts.org/cgi/search.pl".toHttpUrl().newBuilder()
            .addQueryParameter("search_terms", query)
            .addQueryParameter("search_simple", "1")
            .addQueryParameter("action", "process")
            .addQueryParameter("json", "1")
            .addQueryParameter("page_size", "12")
            .addQueryParameter("fields", "code,product_name,brands,serving_size,nutriments")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "DayleafAndroid/1.0 (https://dayleaf.app)")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val root = JSONObject(body)
            val products = root.optJSONArray("products") ?: return emptyList()
            val results = mutableListOf<FoodItem>()
            for (i in 0 until products.length()) {
                val p = products.optJSONObject(i) ?: continue
                val name = p.optString("product_name").trim()
                if (name.isBlank()) continue
                val brand = p.optString("brands").trim()
                val servingSize = p.optString("serving_size").trim().ifBlank { "100 g" }
                val nut = p.optJSONObject("nutriments")

                // Prefer per-serving when explicitly present, otherwise per-100g. Never fabricate missing values.
                val hasServing = nut != null && (
                    nut.hasValidDouble("energy-kcal_serving") ||
                        nut.hasValidDouble("proteins_serving")
                    )
                val suffix = if (hasServing) "_serving" else "_100g"
                val labelServing = if (hasServing) servingSize else "100 g"

                val kcal = nut?.optValidDouble("energy-kcal$suffix")
                val protein = nut?.optValidDouble("proteins$suffix")
                val carbs = nut?.optValidDouble("carbohydrates$suffix")
                val fat = nut?.optValidDouble("fat$suffix")
                val fiber = nut?.optValidDouble("fiber$suffix")
                val sugar = nut?.optValidDouble("sugars$suffix")

                results += FoodItem(
                    id = "off_${p.optString("code", "$i")}",
                    name = name,
                    brand = brand,
                    servingDescription = labelServing,
                    servingGrams = if (hasServing) null else 100.0,
                    caloriesKcal = kcal,
                    proteinG = protein,
                    carbsG = carbs,
                    fatG = fat,
                    fiberG = fiber,
                    sugarG = sugar,
                    sourceLabel = "Open Food Facts (Est.)",
                    isEstimate = true,
                    isCustom = false
                )
            }
        return results
        }
    }

    suspend fun lookupByBarcode(barcode: String): FoodItem? = withContext(Dispatchers.IO) {
        val clean = barcode.filter { it.isDigit() }
        if (clean.length < 6) return@withContext null
        runCatching {
            val url = "https://world.openfoodfacts.org/api/v2/product/$clean.json".toHttpUrl().newBuilder()
                .addQueryParameter("fields", "code,product_name,brands,serving_size,nutriments")
                .build()
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "DayleafAndroid/1.0 (https://dayleaf.app)")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val root = JSONObject(body)
                if (root.optInt("status", 0) != 1) return@use null
                val p = root.optJSONObject("product") ?: return@use null
                val name = p.optString("product_name").trim()
                if (name.isBlank()) return@use null
                val brand = p.optString("brands").trim()
                val servingSize = p.optString("serving_size").trim().ifBlank { "100 g" }
                val nut = p.optJSONObject("nutriments")
                val hasServing = nut != null && (
                    nut.hasValidDouble("energy-kcal_serving") ||
                        nut.hasValidDouble("proteins_serving")
                    )
                val suffix = if (hasServing) "_serving" else "_100g"
                val labelServing = if (hasServing) servingSize else "100 g"
                FoodItem(
                    id = "off_$clean",
                    name = name,
                    brand = brand,
                    servingDescription = labelServing,
                    servingGrams = if (hasServing) null else 100.0,
                    caloriesKcal = nut?.optValidDouble("energy-kcal$suffix"),
                    proteinG = nut?.optValidDouble("proteins$suffix"),
                    carbsG = nut?.optValidDouble("carbohydrates$suffix"),
                    fatG = nut?.optValidDouble("fat$suffix"),
                    fiberG = nut?.optValidDouble("fiber$suffix"),
                    sugarG = nut?.optValidDouble("sugars$suffix"),
                    sourceLabel = "Scanned Barcode • Open Food Facts",
                    isEstimate = true,
                    isCustom = false
                )
            }
        }.getOrNull()
    }

    private fun JSONObject.hasValidDouble(key: String): Boolean = optValidDouble(key) != null

    private fun JSONObject.optValidDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) ?: return null
        val value = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.toDoubleOrNull()
            else -> null
        } ?: return null
        return if (value.isNaN() || value.isInfinite() || value < 0.0) null else value
    }
}
