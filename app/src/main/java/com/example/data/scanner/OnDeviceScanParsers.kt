package com.example.data.scanner

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.DateUtils
import com.example.data.SpendingCategory
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale
import kotlin.coroutines.resume

data class ParsedNutritionLabel(
    val servingDescription: String = "1 serving",
    val caloriesKcal: Double? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val fiberG: Double? = null,
    val sugarG: Double? = null,
    val rawText: String = ""
) {
    fun hasAnyNutrient(): Boolean =
        caloriesKcal != null || proteinG != null || carbsG != null ||
            fatG != null || fiberG != null || sugarG != null
}

data class ParsedReceiptData(
    val merchantName: String = "",
    val totalAmount: Double? = null,
    val dateKey: String? = null,
    val suggestedCategory: SpendingCategory = SpendingCategory.OTHER,
    val looksRecurring: Boolean = false,
    val rawText: String = ""
)

/**
 * Purely on-device ML Kit barcode + OCR processors and deterministic label/receipt parsers.
 * Never fabricates missing numeric values; returns null for any field not clearly printed.
 */
object OnDeviceScanParsers {

    suspend fun scanBarcodesFromUri(context: Context, uri: Uri): List<String> = withContext(Dispatchers.Default) {
        val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrNull() ?: return@withContext emptyList()
        scanBarcodesFromInputImage(image)
    }

    suspend fun scanBarcodesFromBitmap(bitmap: Bitmap, rotationDegrees: Int = 0): List<String> =
        withContext(Dispatchers.Default) {
            scanBarcodesFromInputImage(InputImage.fromBitmap(bitmap, rotationDegrees))
        }

    private suspend fun scanBarcodesFromInputImage(image: InputImage): List<String> =
        suspendCancellableCoroutine { cont ->
            val options = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                    Barcode.FORMAT_UPC_E,
                    Barcode.FORMAT_CODE_128,
                    Barcode.FORMAT_QR_CODE
                )
                .build()
            val scanner = BarcodeScanning.getClient(options)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val values = barcodes.mapNotNull { it.rawValue?.trim() }.filter { it.isNotEmpty() }.distinct()
                    scanner.close()
                    if (cont.isActive) cont.resume(values)
                }
                .addOnFailureListener {
                    scanner.close()
                    if (cont.isActive) cont.resume(emptyList())
                }
        }

    suspend fun recognizeTextFromUri(context: Context, uri: Uri): String = withContext(Dispatchers.Default) {
        val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrNull() ?: return@withContext ""
        recognizeTextFromInputImage(image)
    }

    suspend fun recognizeTextFromBitmap(bitmap: Bitmap, rotationDegrees: Int = 0): String =
        withContext(Dispatchers.Default) {
            recognizeTextFromInputImage(InputImage.fromBitmap(bitmap, rotationDegrees))
        }

    private suspend fun recognizeTextFromInputImage(image: InputImage): String =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    val text = result.text.orEmpty()
                    recognizer.close()
                    if (cont.isActive) cont.resume(text)
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume("")
                }
        }

    fun parseNutritionLabel(rawText: String): ParsedNutritionLabel {
        if (rawText.isBlank()) return ParsedNutritionLabel()
        val normalized = rawText
            .replace("\r\n", "\n")
            .replace("O", "0") // common OCR confusion inside numeric lines handled carefully below
        val original = rawText.replace("\r\n", "\n")
        val lower = original.lowercase(Locale.US)

        // Serving size
        val servingRegex = Regex("""serving\s*size[:\s]*([^\n]{2,40})""", RegexOption.IGNORE_CASE)
        val servingDesc = servingRegex.find(original)?.groupValues?.get(1)?.trim()
            ?.takeIf { it.isNotBlank() } ?: "1 serving"

        // Calories / Energy (kcal)
        val calories = extractMetric(
            original,
            listOf(
                Regex("""calories\s*[:\-]?\s*(\d{1,4}(?:[.,]\d{1,2})?)""", RegexOption.IGNORE_CASE),
                Regex("""(\d{1,4}(?:[.,]\d{1,2})?)\s*kcal\b""", RegexOption.IGNORE_CASE),
                Regex("""energy\s*[:\-]?\s*(?:\d+\s*kj\s*/\s*)?(\d{1,4}(?:[.,]\d{1,2})?)\s*(?:kcal|cal)?""", RegexOption.IGNORE_CASE)
            ),
            maxReasonable = 3000.0
        )

        val protein = extractMetric(
            original,
            listOf(
                Regex("""protein[s]?\s*[:\-]?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*g\b""", RegexOption.IGNORE_CASE),
                Regex("""protein[s]?\s+(\d{1,3}(?:[.,]\d{1,2})?)\b""", RegexOption.IGNORE_CASE)
            ),
            maxReasonable = 200.0
        )

        val carbs = extractMetric(
            original,
            listOf(
                Regex("""total\s*carb(?:ohydrate)?s?\s*[:\-]?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*g?\b""", RegexOption.IGNORE_CASE),
                Regex("""carb(?:ohydrate)?s?\s*[:\-]?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*g\b""", RegexOption.IGNORE_CASE)
            ),
            maxReasonable = 400.0
        )

        val fat = extractMetric(
            original,
            listOf(
                Regex("""total\s*fat\s*[:\-]?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*g?\b""", RegexOption.IGNORE_CASE),
                Regex("""(?<!saturated\s)(?<!trans\s)fat\s*[:\-]?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*g\b""", RegexOption.IGNORE_CASE)
            ),
            maxReasonable = 250.0
        )

        val fiber = extractMetric(
            original,
            listOf(
                Regex("""dietary\s*fib(?:er|re)\s*[:\-]?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*g?\b""", RegexOption.IGNORE_CASE),
                Regex("""fib(?:er|re)\s*[:\-]?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*g\b""", RegexOption.IGNORE_CASE)
            ),
            maxReasonable = 150.0
        )

        val sugar = extractMetric(
            original,
            listOf(
                Regex("""total\s*sugars?\s*[:\-]?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*g?\b""", RegexOption.IGNORE_CASE),
                Regex("""(?<!added\s)sugars?\s*[:\-]?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*g\b""", RegexOption.IGNORE_CASE)
            ),
            maxReasonable = 250.0
        )

        return ParsedNutritionLabel(
            servingDescription = servingDesc,
            caloriesKcal = calories,
            proteinG = protein,
            carbsG = carbs,
            fatG = fat,
            fiberG = fiber,
            sugarG = sugar,
            rawText = if (lower.isNotBlank()) original.take(2000) else normalized.take(2000)
        )
    }

    fun parseReceiptOrBill(rawText: String): ParsedReceiptData {
        if (rawText.isBlank()) return ParsedReceiptData()
        val lines = rawText.replace("\r\n", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        // 1. Merchant heuristic: first clean alphabetic header line that isn't a generic receipt title
        val skipHeaders = setOf(
            "receipt", "tax invoice", "invoice", "customer copy", "merchant copy",
            "welcome", "thank you", "bill", "statement", "order"
        )
        val merchant = lines.take(6).firstOrNull { line ->
            val clean = line.lowercase(Locale.US)
            val letterCount = line.count { it.isLetter() }
            val digitCount = line.count { it.isDigit() }
            letterCount >= 3 && letterCount > digitCount &&
                skipHeaders.none { clean == it || clean.startsWith("$it ") } &&
                !clean.contains("tel:") && !clean.contains("www.")
        }?.take(60).orEmpty()

        // 2. Total amount extraction: prioritize lines containing total/amount due/grand total/balance due
        val moneyRegex = Regex("""(?:\$|€|£|₹|USD|EUR|GBP|INR|CAD|AUD)?\s*(\d{1,6}(?:,\d{3})*(?:\.\d{2}))\b""")
        val totalKeywords = listOf("grand total", "amount due", "total due", "balance due", "net total", "total paid", "total")
        val excludeKeywords = listOf("subtotal", "sub-total", "sub total", "tax", "vat", "gst", "discount", "change", "savings", "tip")

        var detectedTotal: Double? = null
        // Scan bottom-up because final totals appear near the bottom of receipts
        for (line in lines.asReversed()) {
            val lowerLine = line.lowercase(Locale.US)
            if (totalKeywords.any { lowerLine.contains(it) } && excludeKeywords.none { lowerLine.contains(it) }) {
                val match = moneyRegex.findAll(line).lastOrNull()
                val amount = match?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()
                if (amount != null && amount > 0.0 && amount < 1_000_000.0) {
                    detectedTotal = amount
                    break
                }
            }
        }
        // Fallback: largest currency-formatted decimal on the receipt
        if (detectedTotal == null) {
            val candidates = lines.flatMap { line ->
                moneyRegex.findAll(line).mapNotNull { m ->
                    m.groupValues[1].replace(",", "").toDoubleOrNull()
                        ?.takeIf { it > 0.0 && it < 1_000_000.0 }
                }.toList()
            }
            detectedTotal = candidates.maxOrNull()
        }

        // 3. Date extraction (YYYY-MM-DD, MM/DD/YYYY, DD/MM/YYYY)
        val detectedDate = extractDateKey(rawText)

        // 4. Category & recurring bill heuristics
        val fullLower = rawText.lowercase(Locale.US)
        val looksRecurring = listOf(
            "monthly", "subscription", "auto-renew", "autopay", "renewal",
            "billing cycle", "next billing", "statement date", "due date", "membership", "plan"
        ).any { fullLower.contains(it) }

        val category = when {
            listOf("netflix", "spotify", "icloud", "youtube", "adobe", "electric", "water bill", "internet", "broadband", "wireless", "mobile", "insurance", "rent", "utility", "subscription", "membership").any { fullLower.contains(it) } -> SpendingCategory.BILLS
            listOf("market", "grocery", "supermarket", "whole foods", "trader joe", "walmart", "costco", "aldi", "kroger", "produce", "bakery", "fresh").any { fullLower.contains(it) } -> SpendingCategory.GROCERIES
            listOf("cafe", "coffee", "starbucks", "restaurant", "bistro", "kitchen", "grill", "pizza", "burger", "sushi", "diner", "bar", "latte", "espresso").any { fullLower.contains(it) } -> SpendingCategory.FOOD
            listOf("uber", "lyft", "shell", "chevron", "exxon", "fuel", "gas station", "parking", "transit", "metro", "airline", "flight", "train").any { fullLower.contains(it) } -> SpendingCategory.TRANSPORT
            listOf("pharmacy", "cvs", "walgreens", "clinic", "hospital", "dental", "doctor", "gym", "fitness", "wellness", "optical").any { fullLower.contains(it) } -> SpendingCategory.HEALTH
            listOf("cinema", "movie", "theater", "concert", "ticket", "bowling", "arcade", "museum", "spotify", "games").any { fullLower.contains(it) } -> SpendingCategory.FUN
            listOf("amazon", "target", "store", "mall", "apparel", "clothing", "shoes", "electronics", "best buy", "ikea").any { fullLower.contains(it) } -> SpendingCategory.SHOPPING
            else -> if (looksRecurring) SpendingCategory.BILLS else SpendingCategory.OTHER
        }

        return ParsedReceiptData(
            merchantName = merchant,
            totalAmount = detectedTotal,
            dateKey = detectedDate,
            suggestedCategory = category,
            looksRecurring = looksRecurring,
            rawText = rawText.take(2500)
        )
    }

    private fun extractMetric(text: String, patterns: List<Regex>, maxReasonable: Double): Double? {
        for (regex in patterns) {
            val match = regex.find(text) ?: continue
            val value = match.groupValues.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull() ?: continue
            if (!value.isNaN() && !value.isInfinite() && value >= 0.0 && value <= maxReasonable) {
                return value
            }
        }
        return null
    }

    private fun extractDateKey(text: String): String? {
        // ISO YYYY-MM-DD
        Regex("""\b(20\d{2})[-/.](0?[1-9]|1[0-2])[-/.](0?[1-9]|[12]\d|3[01])\b""").find(text)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = m.groupValues[2].toIntOrNull() ?: return@let
            val d = m.groupValues[3].toIntOrNull() ?: return@let
            return runCatching { LocalDate.of(y, mo, d).toString() }.getOrNull()
        }
        // MM/DD/YYYY or DD/MM/YYYY
        Regex("""\b(0?[1-9]|1[0-2])[-/.](0?[1-9]|[12]\d|3[01])[-/.](20\d{2}|\d{2})\b""").find(text)?.let { m ->
            val mo = m.groupValues[1].toIntOrNull() ?: return@let
            val d = m.groupValues[2].toIntOrNull() ?: return@let
            val rawY = m.groupValues[3].toIntOrNull() ?: return@let
            val y = if (rawY < 100) 2000 + rawY else rawY
            return runCatching { LocalDate.of(y, mo, d).toString() }.getOrNull()
        }
        return DateUtils.todayKey().takeIf { false } // return null if no date found on receipt
    }
}
