package com.example.data

import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

enum class PlaceCategory(val label: String, val emoji: String) {
    HOME("Home", "🏠"),
    WORK("Work / Office", "💼"),
    CAFE("Cafe & Dining", "☕"),
    GYM("Gym & Fitness", "🏋️"),
    OUTDOORS("Park & Outdoors", "🌳"),
    SHOPPING("Shopping", "🛍️"),
    SOCIAL("Friends & Family", "🎉"),
    TRAVEL("Commute & Travel", "✈️"),
    ERRANDS("Errands & Health", "🏥"),
    OTHER("Other Spot", "📍");

    companion object {
        fun fromRaw(raw: String): PlaceCategory =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: OTHER
    }
}

data class VisitedPlaceItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val category: String = PlaceCategory.OTHER.name,
    val areaLabel: String = "",
    val latitude: Double = Double.NaN,
    val longitude: Double = Double.NaN,
    val arrivedTimeText: String = "",
    val durationMinutes: Int = 30,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val resolvedCategory: PlaceCategory
        get() = PlaceCategory.fromRaw(category)

    val hasCoordinates: Boolean
        get() = !latitude.isNaN() && !longitude.isNaN()
}

data class PlaceVisitStat(
    val name: String,
    val category: PlaceCategory,
    val areaLabel: String,
    val visitCount: Int,
    val totalMinutes: Int
)

data class PlaceCategoryStat(
    val category: PlaceCategory,
    val visitCount: Int,
    val totalMinutes: Int,
    val shareFraction: Float
)

data class PlacesAnalyticsSummary(
    val totalVisits: Int = 0,
    val uniquePlacesCount: Int = 0,
    val uniqueAreasCount: Int = 0,
    val daysWithPlaces: Int = 0,
    val totalMinutesTracked: Int = 0,
    val topPlaces: List<PlaceVisitStat> = emptyList(),
    val categoryBreakdown: List<PlaceCategoryStat> = emptyList(),
    val mostFrequentPlaceName: String = ""
) {
    val hasData: Boolean get() = totalVisits > 0
}

object PlacesAnalyticsEngine {
    fun compute(entries: List<DailyEntry>): PlacesAnalyticsSummary {
        val daysWithVisits = entries.count { it.visitedPlaces.isNotEmpty() }
        val allVisits = entries.flatMap { it.visitedPlaces }.filter { it.name.isNotBlank() }
        if (allVisits.isEmpty()) return PlacesAnalyticsSummary()

        val totalVisits = allVisits.size
        val totalMinutes = allVisits.sumOf { it.durationMinutes.coerceAtLeast(0) }

        val groupedByPlace = allVisits.groupBy { it.name.trim().lowercase(Locale.US) }
        val topPlaces = groupedByPlace.values.map { group ->
            val representative = group.maxByOrNull { it.createdAtMillis } ?: group.first()
            PlaceVisitStat(
                name = representative.name.trim(),
                category = representative.resolvedCategory,
                areaLabel = group.firstOrNull { it.areaLabel.isNotBlank() }?.areaLabel.orEmpty(),
                visitCount = group.size,
                totalMinutes = group.sumOf { it.durationMinutes.coerceAtLeast(0) }
            )
        }.sortedWith(compareByDescending<PlaceVisitStat> { it.visitCount }.thenByDescending { it.totalMinutes })

        val uniqueAreas = allVisits
            .map { it.areaLabel.trim().lowercase(Locale.US) }
            .filter { it.isNotBlank() }
            .distinct()
            .size

        val categoryBreakdown = allVisits.groupBy { it.resolvedCategory }
            .map { (cat, visits) ->
                PlaceCategoryStat(
                    category = cat,
                    visitCount = visits.size,
                    totalMinutes = visits.sumOf { it.durationMinutes.coerceAtLeast(0) },
                    shareFraction = visits.size.toFloat() / totalVisits.toFloat()
                )
            }
            .sortedByDescending { it.visitCount }

        return PlacesAnalyticsSummary(
            totalVisits = totalVisits,
            uniquePlacesCount = groupedByPlace.size,
            uniqueAreasCount = uniqueAreas,
            daysWithPlaces = daysWithVisits,
            totalMinutesTracked = totalMinutes,
            topPlaces = topPlaces.take(5),
            categoryBreakdown = categoryBreakdown.take(5),
            mostFrequentPlaceName = topPlaces.firstOrNull()?.name.orEmpty()
        )
    }
}

enum class FinanceAccountType(val label: String, val shortLabel: String, val emoji: String) {
    BANK("Bank Account", "Bank", "🏦"),
    CREDIT_CARD("Credit Card", "Card", "💳"),
    WALLET("Digital Wallet / UPI", "Wallet", "📱"),
    CASH("Cash on Hand", "Cash", "💵"),
    INVESTMENT("Savings & Investments", "Invest", "📈");

    companion object {
        fun fromRaw(raw: String): FinanceAccountType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: BANK
    }
}

data class FinanceAccount(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val institution: String = "",
    val type: String = FinanceAccountType.BANK.name,
    val balance: Double = 0.0,
    val creditLimit: Double = 0.0,
    val lastFourDigits: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val resolvedType: FinanceAccountType
        get() = FinanceAccountType.fromRaw(type)

    val isLiability: Boolean
        get() = resolvedType == FinanceAccountType.CREDIT_CARD

    val creditUtilizationPercent: Int
        get() = if (isLiability && creditLimit > 0.0) {
            ((balance.coerceAtLeast(0.0) / creditLimit) * 100.0).roundToInt().coerceIn(0, 999)
        } else 0
}

data class FinanceOverviewSummary(
    val totalBankAndCash: Double = 0.0,
    val totalCreditCardDue: Double = 0.0,
    val totalCreditLimit: Double = 0.0,
    val creditUtilizationPercent: Int = 0,
    val totalInvestments: Double = 0.0,
    val netWorth: Double = 0.0,
    val accountCount: Int = 0
) {
    val hasAccounts: Boolean get() = accountCount > 0
}

object FinanceAnalyticsEngine {
    fun compute(accounts: List<FinanceAccount>): FinanceOverviewSummary {
        if (accounts.isEmpty()) return FinanceOverviewSummary()
        var bankCash = 0.0
        var cardDue = 0.0
        var cardLimit = 0.0
        var investments = 0.0

        accounts.forEach { acc ->
            when (acc.resolvedType) {
                FinanceAccountType.BANK,
                FinanceAccountType.WALLET,
                FinanceAccountType.CASH -> bankCash += acc.balance
                FinanceAccountType.CREDIT_CARD -> {
                    cardDue += acc.balance.coerceAtLeast(0.0)
                    cardLimit += acc.creditLimit.coerceAtLeast(0.0)
                }
                FinanceAccountType.INVESTMENT -> investments += acc.balance
            }
        }

        val utilization = if (cardLimit > 0.0) {
            ((cardDue / cardLimit) * 100.0).roundToInt().coerceIn(0, 999)
        } else 0

        return FinanceOverviewSummary(
            totalBankAndCash = bankCash,
            totalCreditCardDue = cardDue,
            totalCreditLimit = cardLimit,
            creditUtilizationPercent = utilization,
            totalInvestments = investments,
            netWorth = bankCash + investments - cardDue,
            accountCount = accounts.size
        )
    }
}

data class ParsedBankAlert(
    val amount: Double,
    val isCredit: Boolean,
    val merchant: String,
    val guessedCategory: SpendingCategory,
    val availableBalance: Double?,
    val lastFourDigits: String?
)

/**
 * Zero-permission, on-device bank / credit-card / UPI alert text parser.
 * Users can copy-paste any bank notification or SMS text to automatically extract
 * transaction amount, merchant, spending category, card suffix, and updated balance.
 */
object BankAlertParser {
    private val amountRegex = Regex(
        """(?i)(?:rs\.?|inr|₹|\$|usd|eur|€|gbp|£)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""
    )
    private val balanceRegex = Regex(
        """(?i)(?:avl\.?\s*bal(?:ance)?|available\s*bal(?:ance)?|bal(?:ance)?|a/c\s*bal|curr\.?\s*bal|rem\.?\s*limit)[^0-9]{0,16}(?:rs\.?|inr|₹|\$|usd|eur|€|gbp|£)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""
    )
    private val lastFourRegex = Regex(
        """(?i)(?:xx+|x{2,}|\*{2,}|ending(?:\s+with|\s+in)?|a/c(?:\s+no\.?)?|card(?:\s+no\.?)?)\s*([0-9]{4})\b"""
    )
    private val merchantRegex = Regex(
        """(?i)(?:\bat\b|\bto\b|\btowards\b|\binfo:\s*|\bmerchant:\s*|\bvpa\s+)([A-Za-z0-9&'._\- ]{2,36})"""
    )

    fun parse(rawText: String): ParsedBankAlert? {
        val text = rawText.trim()
        if (text.length < 4) return null

        val balanceMatch = balanceRegex.find(text)
        val parsedBalance = balanceMatch?.groupValues?.getOrNull(1)
            ?.replace(",", "")
            ?.toDoubleOrNull()

        val balanceRange = balanceMatch?.range
        val txAmount = amountRegex.findAll(text)
            .firstOrNull { match ->
                balanceRange == null || match.range.first !in balanceRange
            }
            ?.groupValues?.getOrNull(1)
            ?.replace(",", "")
            ?.toDoubleOrNull()
            ?: Regex("""\b([0-9][0-9,]*(?:\.[0-9]{1,2})?)\b""").find(text)
                ?.groupValues?.getOrNull(1)
                ?.replace(",", "")
                ?.toDoubleOrNull()
            ?: return null

        if (txAmount <= 0.0 || txAmount.isNaN() || txAmount.isInfinite()) return null

        val lower = text.lowercase(Locale.US)
        val isCredit = (lower.contains("credited") || lower.contains("received") ||
            lower.contains("deposited") || lower.contains("refund")) &&
            !lower.contains("debited") && !lower.contains("spent") && !lower.contains("charged")

        val rawMerchant = merchantRegex.find(text)
            ?.groupValues?.getOrNull(1)
            ?.split(Regex("""(?i)\bon\b|\bvia\b|\bref\b|\bavl\b|\bbal\b|\bupi\b|\busing\b|[.,;(\n]"""))
            ?.firstOrNull()
            ?.trim()
            .orEmpty()
            .take(40)

        val merchant = rawMerchant.ifBlank {
            if (isCredit) "Bank Credit" else "Card / Bank Spend"
        }

        val lastFour = lastFourRegex.find(text)?.groupValues?.getOrNull(1)
        val category = guessCategory(lower)

        return ParsedBankAlert(
            amount = txAmount.coerceIn(0.01, 10_000_000.0),
            isCredit = isCredit,
            merchant = merchant,
            guessedCategory = category,
            availableBalance = parsedBalance?.coerceIn(0.0, 100_000_000.0),
            lastFourDigits = lastFour
        )
    }

    private fun guessCategory(lower: String): SpendingCategory = when {
        listOf("swiggy", "zomato", "cafe", "coffee", "starbucks", "restaurant", "pizza", "burger", "dining", "bakery", "chai", "food").any { it in lower } ->
            SpendingCategory.FOOD
        listOf("blinkit", "zepto", "instamart", "bigbasket", "supermarket", "mart", "grocer", "fresh", "milk", "dmart", "walmart", "whole foods").any { it in lower } ->
            SpendingCategory.GROCERIES
        listOf("uber", "ola", "rapido", "metro", "fuel", "petrol", "diesel", "shell", "irctc", "flight", "indigo", "parking", "toll", "lyft").any { it in lower } ->
            SpendingCategory.TRANSPORT
        listOf("electricity", "broadband", "jio", "airtel", "vodafone", "recharge", "rent", "water bill", "gas", "internet", "netflix", "spotify", "emi", "insurance").any { it in lower } ->
            SpendingCategory.BILLS
        listOf("amazon", "flipkart", "myntra", "zara", "h&m", "nike", "apple", "decathlon", "ikea", "nykaa", "mall").any { it in lower } ->
            SpendingCategory.SHOPPING
        listOf("pharmacy", "apollo", "1mg", "pharmeasy", "hospital", "clinic", "doctor", "dental", "lab", "gym", "cult").any { it in lower } ->
            SpendingCategory.HEALTH
        listOf("bookmyshow", "cinema", "movie", "pvr", "inox", "concert", "bowling", "club", "bar", "pub", "steam", "playstation").any { it in lower } ->
            SpendingCategory.FUN
        else -> SpendingCategory.OTHER
    }
}

enum class ComputerScreenCategory(val label: String, val emoji: String) {
    WORK("Work", "💼"),
    CODING("Coding", "💻"),
    STUDY("Study", "📚"),
    CREATIVE("Creative", "🎨"),
    BROWSING("Browsing", "🌐"),
    GAMING("Gaming", "🎮");

    companion object {
        fun fromRaw(raw: String): ComputerScreenCategory? =
            entries.firstOrNull {
                it.name.equals(raw.trim(), ignoreCase = true) ||
                    it.label.equals(raw.trim(), ignoreCase = true)
            }
    }
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromRaw(raw: String): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

enum class AppThemePreset(
    val label: String,
    val subtitle: String,
    val previewHex: Long,
    val secondaryHex: Long
) {
    FOREST_SAGE("Forest Sage", "Calm organic linen & sage", 0xFF3A6B52, 0xFFC86A42),
    OCEAN_SLATE("Ocean Slate", "Crisp coastal teal & navy", 0xFF1F6B88, 0xFF3C8D93),
    TERRACOTTA_ROSE("Terracotta", "Warm clay & sunset blush", 0xFFB8543F, 0xFFD2873A),
    LAVENDER_DUSK("Lavender", "Soft botanical plum & mist", 0xFF6B4E9B, 0xFF9C5E8C),
    AMBER_HARVEST("Amber Honey", "Golden ochre & warm olive", 0xFFB5721A, 0xFF5D7A48),
    MIDNIGHT_EMERALD("Jade Ink", "Rich emerald & slate teal", 0xFF167A5B, 0xFF3D6E8F),
    CUSTOM("Custom", "Your own accent hue", 0xFF3A6B52, 0xFF5A8A72);

    companion object {
        fun fromRaw(raw: String): AppThemePreset =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: FOREST_SAGE
    }
}

enum class AppFontStyle(
    val label: String,
    val subtitle: String,
    val samplePreview: String
) {
    EDITORIAL("Editorial", "Fraunces serif + clean sans", "Warm journal ink"),
    CLEAN_MODERN("Modern Sans", "Crisp Plus Jakarta Sans", "Clean minimal clarity"),
    LITERARY_SERIF("Literary", "Classic Lora book serif", "Timeless diary feel"),
    COZY_ROUNDED("Cozy Rounded", "Soft friendly Nunito", "Gentle & approachable"),
    GEOMETRIC("Studio", "Sharp Space Grotesk", "Contemporary precision"),
    HANDWRITTEN("Notebook", "Caveat titles + soft body", "Personal handwritten touch");

    companion object {
        fun fromRaw(raw: String): AppFontStyle =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: EDITORIAL
    }
}

enum class AppWallpaperPreset(
    val label: String,
    val subtitle: String
) {
    NONE("Solid Clean", "No background image"),
    BOTANICAL_MIST("Botanical", "Soft watercolor sage leaves"),
    ALPINE_DUSK("Alpine Dusk", "Misty twilight mountains"),
    WARM_PAPER("Sunlit Paper", "Warm linen & leaf shadows"),
    AURORA_GLOW("Theme Glow", "Live ambient accent mesh"),
    CUSTOM_PHOTO("My Photo", "Pick from your gallery");

    companion object {
        fun fromRaw(raw: String): AppWallpaperPreset =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

data class AutoVisitStatus(
    val isScanning: Boolean = false,
    val statusHeadline: String = "",
    val statusDetail: String = "",
    val isInTransit: Boolean = false,
    val elapsedMinutesAtSpot: Int = 0,
    val thresholdMinutes: Int = 15,
    val currentSpotLabel: String = ""
)
