package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private val keyFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    private val utcKeyFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }

    private val fullDayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())

    private val shortDayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    private val dayMonthFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.getDefault())

    private val dayMonthYearFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

    private val dowShortFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE", Locale.getDefault())

    private val monthYearFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    private val monthShortNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun todayKey(): String = keyFormat.format(Calendar.getInstance().time)

    fun shiftDateKey(dateKey: String, daysDelta: Int): String {
        val cal = parseToCalendar(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, daysDelta)
        return keyFormat.format(cal.time)
    }

    fun formatFullDate(dateKey: String): String {
        val cal = parseToCalendar(dateKey)
        return fullDayFormat.format(cal.time)
    }

    fun formatShortDate(dateKey: String): String {
        val cal = parseToCalendar(dateKey)
        return shortDayFormat.format(cal.time)
    }

    fun formatDayMonth(dateKey: String): String {
        val cal = parseToCalendar(dateKey)
        return dayMonthFormat.format(cal.time)
    }

    fun formatDayMonthYear(dateKey: String): String {
        val cal = parseToCalendar(dateKey)
        return dayMonthYearFormat.format(cal.time)
    }

    fun dayOfWeekShort(dateKey: String): String {
        val cal = parseToCalendar(dateKey)
        return dowShortFormat.format(cal.time)
    }

    fun monthShortName(monthZeroBased: Int): String {
        return monthShortNames.getOrElse(monthZeroBased.coerceIn(0, 11)) { "Jan" }
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun formatRangeLabel(startKey: String, endKey: String): String {
        if (startKey == endKey) return formatDayMonthYear(startKey)
        val (sYear, _) = yearMonthOf(startKey)
        val (eYear, _) = yearMonthOf(endKey)
        return if (sYear == eYear) {
            "${formatDayMonth(startKey)} – ${formatDayMonthYear(endKey)}"
        } else {
            "${formatDayMonthYear(startKey)} – ${formatDayMonthYear(endKey)}"
        }
    }

    fun yearMonthOf(dateKey: String): Pair<Int, Int> {
        val cal = parseToCalendar(dateKey)
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun monthPrefix(year: Int, monthZeroBased: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)
    }

    fun monthDateKeys(year: Int, monthZeroBased: Int): List<String> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..daysInMonth).map { day ->
            String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)
        }
    }

    fun dateKeysInRange(startKey: String, endKey: String, maxDays: Int = 731): List<String> {
        val (orderedStart, orderedEnd) = if (startKey <= endKey) startKey to endKey else endKey to startKey
        val result = mutableListOf<String>()
        var cursor = orderedStart
        while (cursor <= orderedEnd && result.size < maxDays) {
            result.add(cursor)
            cursor = shiftDateKey(cursor, 1)
        }
        return result
    }

    fun daysBetweenInclusive(startKey: String, endKey: String): Int {
        val (s, e) = if (startKey <= endKey) startKey to endKey else endKey to startKey
        val startCal = parseToCalendar(s)
        val endCal = parseToCalendar(e)
        val diffMillis = endCal.timeInMillis - startCal.timeInMillis
        val days = (diffMillis / (24L * 60L * 60L * 1000L)).toInt()
        return (days + 1).coerceAtLeast(1)
    }

    fun daysBetweenSigned(startKey: String, endKey: String): Int {
        val startUtc = utcMillisFromDateKey(startKey)
        val endUtc = utcMillisFromDateKey(endKey)
        return ((endUtc - startUtc) / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun daysBetween(startKey: String, endKey: String): Int = daysBetweenSigned(startKey, endKey)

    fun dayOfWeekNumber(dateKey: String): Int {
        return parseToCalendar(dateKey).get(Calendar.DAY_OF_WEEK) // 1=Sun..7=Sat
    }

    fun dayOfWeekMon1Sun7(dateKey: String): Int {
        val calDow = parseToCalendar(dateKey).get(Calendar.DAY_OF_WEEK)
        return if (calDow == Calendar.SUNDAY) 7 else calDow - 1 // 1=Mon..7=Sun
    }

    fun dayOfMonthNumber(dateKey: String): Int {
        return parseToCalendar(dateKey).get(Calendar.DAY_OF_MONTH) // 1..31
    }

    fun lastDayOfMonth(dateKey: String): Int {
        return parseToCalendar(dateKey).getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun isLastDayOfMonth(dateKey: String): Boolean {
        val cal = parseToCalendar(dateKey)
        return cal.get(Calendar.DAY_OF_MONTH) == cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun weekBoundsFor(dateKey: String): Pair<String, String> {
        val cal = parseToCalendar(dateKey)
        val dowOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6
        val startKey = shiftDateKey(dateKey, -dowOffset)
        val endKey = shiftDateKey(startKey, 6)
        return startKey to endKey
    }

    fun dateKeyFromUtcMillis(utcMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return utcKeyFormat.format(cal.time)
    }

    fun utcMillisFromDateKey(dateKey: String): Long {
        val parsed = runCatching { utcKeyFormat.parse(dateKey) }.getOrNull()
        return parsed?.time ?: System.currentTimeMillis()
    }

    fun buildMonthCells(year: Int, monthZeroBased: Int): List<String?> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<String?>()
        repeat(firstDayOfWeek) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cells.add(String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun dayNumberOf(dateKey: String): String {
        return dateKey.takeLast(2).trimStart('0').ifEmpty { "0" }
    }

    fun lastNDaysKeys(n: Int, endDateKey: String = todayKey()): List<String> {
        return (n - 1 downTo 0).map { offset -> shiftDateKey(endDateKey, -offset) }
    }

    fun isFutureDate(dateKey: String): Boolean {
        return dateKey > todayKey()
    }

    fun dailyPromptFor(dateKey: String): String {
        val prompts = listOf(
            "What quietly gave you energy today?",
            "What is one small win worth remembering from today?",
            "What drained your focus, and how can you protect tomorrow?",
            "Who or what made today feel lighter?",
            "What habit felt easiest today, and why?",
            "If today had a chapter title, what would you call it?",
            "What did your body thank you for today?",
            "What is one thing you are letting go of tonight?",
            "Where did your curiosity wander today?",
            "What moment today would you gladly relive?"
        )
        val index = (dateKey.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }) % prompts.size
        return prompts[index]
    }

    private fun parseToCalendar(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { keyFormat.parse(dateKey) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        return cal
    }
}
