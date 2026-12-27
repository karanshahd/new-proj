package com.example.data.environment

import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.PeriodFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

data class MoonPhaseInfo(
    val name: String,
    val illuminationPercent: Int,
    val lunarAgeDays: Double,
    val phaseIndex: Int // 0=New .. 4=Full .. 7=Waning Crescent
)

data class SunTimesInfo(
    val sunriseTime: String,
    val sunsetTime: String,
    val daylightMinutes: Int
)

data class CycleEpisodeSummary(
    val startDateKey: String,
    val endDateKey: String,
    val periodDays: Int,
    val cycleLengthDays: Int? = null
)

enum class CycleCalendarDayType {
    NONE,
    LOGGED_PERIOD,
    PREDICTED_PERIOD,
    OVULATION,
    FERTILE_WINDOW
}

data class CycleStatusInfo(
    val cycleDay: Int,
    val phase: String,
    val lastPeriodStartKey: String,
    val lastPeriodEndKey: String = lastPeriodStartKey,
    val effectiveCycleLength: Int = 28,
    val periodLengthDays: Int = 5,
    val nextPeriodStartKey: String = "",
    val nextPeriodEndKey: String = "",
    val daysUntilNextPeriod: Int = 0,
    val ovulationDateKey: String = "",
    val daysUntilOvulation: Int = 0,
    val fertileWindowStartKey: String = "",
    val fertileWindowEndKey: String = "",
    val isInFertileWindow: Boolean = false,
    val pastCycles: List<CycleEpisodeSummary> = emptyList(),
    val upcomingPredictedCycles: List<Pair<String, String>> = emptyList()
)

object AstronomyCalculator {
    // Reference New Moon: Jan 6, 2000 18:14 UTC in epoch ms
    private const val REF_NEW_MOON_MS = 947182440000L
    private const val SYNODIC_MONTH_DAYS = 29.53058867
    private const val MS_PER_DAY = 86_400_000.0

    fun currentTimeFormatted(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        return fmt.format(Date(nowMillis))
    }

    fun currentHourOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY)
    }

    fun timeOfDayLabel(nowMillis: Long = System.currentTimeMillis()): String = when (currentHourOfDay(nowMillis)) {
        in 5..11 -> "Morning"
        in 12..16 -> "Afternoon"
        in 17..20 -> "Evening"
        else -> "Night"
    }

    /**
     * Exact synodic moon phase calculation for any YYYY-MM-DD dateKey. Works 100% offline.
     */
    fun moonPhaseForDate(dateKey: String): MoonPhaseInfo {
        val parts = dateKey.split("-")
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            if (parts.size == 3) {
                set(
                    parts[0].toIntOrNull() ?: 2025,
                    (parts[1].toIntOrNull() ?: 1) - 1,
                    parts[2].toIntOrNull() ?: 1,
                    12, 0, 0
                )
            }
        }
        val daysSinceRef = (cal.timeInMillis - REF_NEW_MOON_MS) / MS_PER_DAY
        val cycles = daysSinceRef / SYNODIC_MONTH_DAYS
        var phaseFraction = cycles - floor(cycles)
        if (phaseFraction < 0.0) phaseFraction += 1.0

        val ageDays = phaseFraction * SYNODIC_MONTH_DAYS
        val illumination = ((1.0 - cos(phaseFraction * 2.0 * Math.PI)) / 2.0 * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        val (phaseIndex, name) = when {
            ageDays < 1.84566 -> 0 to "New Moon"
            ageDays < 5.53699 -> 1 to "Waxing Crescent"
            ageDays < 9.22831 -> 2 to "First Quarter"
            ageDays < 12.91963 -> 3 to "Waxing Gibbous"
            ageDays < 16.61096 -> 4 to "Full Moon"
            ageDays < 20.30228 -> 5 to "Waning Gibbous"
            ageDays < 23.99361 -> 6 to "Last Quarter"
            ageDays < 27.68493 -> 7 to "Waning Crescent"
            else -> 0 to "New Moon"
        }

        return MoonPhaseInfo(
            name = name,
            illuminationPercent = illumination,
            lunarAgeDays = ageDays,
            phaseIndex = phaseIndex
        )
    }

    /**
     * NOAA solar sunrise/sunset approximation for offline fallback when lat/lon are known.
     */
    fun sunriseSunsetFor(dateKey: String, latitude: Double, longitude: Double): SunTimesInfo? {
        if (latitude.isNaN() || longitude.isNaN()) return null
        val parts = dateKey.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = (parts[1].toIntOrNull() ?: return null) - 1
        val day = parts[2].toIntOrNull() ?: return null

        val tz = TimeZone.getDefault()
        val cal = Calendar.getInstance(tz).apply {
            clear()
            set(year, month, day, 12, 0, 0)
        }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val tzOffsetHours = tz.getOffset(cal.timeInMillis) / 3_600_000.0

        val gamma = 2.0 * Math.PI / 365.0 * (dayOfYear - 1)
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)

        val latRad = Math.toRadians(latitude.coerceIn(-89.0, 89.0))
        val zenithRad = Math.toRadians(90.833)
        val cosHa = (cos(zenithRad) / (cos(latRad) * cos(decl))) - (tan(latRad) * tan(decl))
        if (cosHa < -1.0 || cosHa > 1.0) return null

        val haDeg = Math.toDegrees(acos(cosHa))
        val sunriseUtcMin = 720.0 - 4.0 * (longitude + haDeg) - eqTime
        val sunsetUtcMin = 720.0 - 4.0 * (longitude - haDeg) - eqTime

        val sunriseLocalMin = ((sunriseUtcMin + tzOffsetHours * 60.0).roundToInt() % 1440 + 1440) % 1440
        val sunsetLocalMin = ((sunsetUtcMin + tzOffsetHours * 60.0).roundToInt() % 1440 + 1440) % 1440
        val daylight = (sunsetLocalMin - sunriseLocalMin).let { if (it < 0) it + 1440 else it }

        return SunTimesInfo(
            sunriseTime = formatMinutesOfDay(sunriseLocalMin),
            sunsetTime = formatMinutesOfDay(sunsetLocalMin),
            daylightMinutes = daylight
        )
    }

    fun formatMinutesOfDay(minutesOfDay: Int): String {
        val clamped = ((minutesOfDay % 1440) + 1440) % 1440
        val h24 = clamped / 60
        val m = clamped % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "%d:%02d %s".format(Locale.getDefault(), h12, m, amPm)
    }

    fun formatIsoLocalTime(isoDateTime: String): String {
        // Expects "2026-12-22T06:34" from Open-Meteo
        val timePart = isoDateTime.substringAfter("T", "")
        val parts = timePart.split(":")
        if (parts.size < 2) return isoDateTime
        val h = parts[0].toIntOrNull() ?: return isoDateTime
        val m = parts[1].take(2).toIntOrNull() ?: return isoDateTime
        return formatMinutesOfDay(h * 60 + m)
    }

    fun minutesBetweenIsoTimes(sunriseIso: String, sunsetIso: String): Int {
        val sr = sunriseIso.substringAfter("T", "").split(":")
        val ss = sunsetIso.substringAfter("T", "").split(":")
        if (sr.size < 2 || ss.size < 2) return 0
        val srMin = (sr[0].toIntOrNull() ?: return 0) * 60 + (sr[1].take(2).toIntOrNull() ?: return 0)
        val ssMin = (ss[0].toIntOrNull() ?: return 0) * 60 + (ss[1].take(2).toIntOrNull() ?: return 0)
        return (ssMin - srMin).coerceAtLeast(0)
    }

    /**
     * Infers cycle day, phase, next predicted period, ovulation date, fertile window,
     * and past/upcoming cycle history from logged or Health Connect synced period entries.
     */
    fun estimateCycleStatus(
        dateKey: String,
        allEntries: List<DailyEntry>,
        averageCycleLength: Int = 28,
        averagePeriodLength: Int = 5
    ): CycleStatusInfo? {
        val flowDates = allEntries
            .filter {
                val flow = PeriodFlow.fromRaw(it.periodFlow)
                flow != PeriodFlow.NONE && flow != PeriodFlow.SPOTTING && it.dateKey <= dateKey
            }
            .map { it.dateKey }
            .distinct()
            .sorted()

        if (flowDates.isEmpty()) return null

        // Group consecutive flow dates (allowing up to 2-day gap) into distinct period episodes
        val rawEpisodes = mutableListOf<Pair<String, String>>()
        var currentStart = flowDates.first()
        var prev = flowDates.first()
        for (i in 1 until flowDates.size) {
            val d = flowDates[i]
            val gap = DateUtils.daysBetweenSigned(prev, d)
            if (gap > 2) {
                rawEpisodes.add(currentStart to prev)
                currentStart = d
            }
            prev = d
        }
        rawEpisodes.add(currentStart to prev)

        // Compute cycle lengths between consecutive episodes (filtering realistic 18..55 day intervals)
        val observedCycleLengths = mutableListOf<Int>()
        val episodeSummaries = rawEpisodes.mapIndexed { idx, (start, end) ->
            val pDays = (DateUtils.daysBetweenSigned(start, end) + 1).coerceIn(1, 14)
            val nextStart = rawEpisodes.getOrNull(idx + 1)?.first
            val len = if (nextStart != null) {
                val diff = DateUtils.daysBetweenSigned(start, nextStart)
                if (diff in 18..55) {
                    observedCycleLengths.add(diff)
                    diff
                } else null
            } else null
            CycleEpisodeSummary(
                startDateKey = start,
                endDateKey = end,
                periodDays = pDays,
                cycleLengthDays = len
            )
        }

        val latestEpisode = rawEpisodes.lastOrNull() ?: return null
        val latestStart = latestEpisode.first
        val latestEnd = latestEpisode.second
        val daysSinceStart = DateUtils.daysBetweenSigned(latestStart, dateKey)
        if (daysSinceStart < 0 || daysSinceStart > 75) return null

        val userCycleLen = averageCycleLength.coerceIn(21, 45)
        val effectiveCycleLen = if (observedCycleLengths.isNotEmpty()) {
            // Blend user setting with recent observed average (last 4 cycles)
            val recentAvg = observedCycleLengths.takeLast(4).average()
            recentAvg.roundToInt().coerceIn(21, 45)
        } else {
            userCycleLen
        }
        val periodLen = averagePeriodLength.coerceIn(2, 10)

        val cycleDay = daysSinceStart + 1
        val ovulationOffset = (effectiveCycleLen - 14).coerceIn(10, effectiveCycleLen - 8)
        val ovulationDateKey = DateUtils.shiftDateKey(latestStart, ovulationOffset)
        val fertileStartKey = DateUtils.shiftDateKey(ovulationDateKey, -4)
        val fertileEndKey = DateUtils.shiftDateKey(ovulationDateKey, 1)

        val nextPeriodStartKey = DateUtils.shiftDateKey(latestStart, effectiveCycleLen)
        val nextPeriodEndKey = DateUtils.shiftDateKey(nextPeriodStartKey, periodLen - 1)
        val daysUntilNextPeriod = DateUtils.daysBetweenSigned(dateKey, nextPeriodStartKey)
        val daysUntilOvulation = DateUtils.daysBetweenSigned(dateKey, ovulationDateKey)
        val isInFertileWindow = dateKey >= fertileStartKey && dateKey <= fertileEndKey

        val upcomingCycles = (1..3).map { cycleIndex ->
            val start = DateUtils.shiftDateKey(latestStart, effectiveCycleLen * cycleIndex)
            val end = DateUtils.shiftDateKey(start, periodLen - 1)
            start to end
        }

        val entryFlow = allEntries.firstOrNull { it.dateKey == dateKey }?.let { PeriodFlow.fromRaw(it.periodFlow) }
        val phase = when {
            entryFlow != null && entryFlow != PeriodFlow.NONE && entryFlow != PeriodFlow.SPOTTING -> "Menstrual"
            cycleDay <= periodLen -> "Menstrual"
            dateKey == ovulationDateKey -> "Ovulation"
            isInFertileWindow -> "Fertile / Ovulatory"
            cycleDay < ovulationOffset -> "Follicular"
            else -> "Luteal"
        }

        return CycleStatusInfo(
            cycleDay = cycleDay,
            phase = phase,
            lastPeriodStartKey = latestStart,
            lastPeriodEndKey = latestEnd,
            effectiveCycleLength = effectiveCycleLen,
            periodLengthDays = periodLen,
            nextPeriodStartKey = nextPeriodStartKey,
            nextPeriodEndKey = nextPeriodEndKey,
            daysUntilNextPeriod = daysUntilNextPeriod,
            ovulationDateKey = ovulationDateKey,
            daysUntilOvulation = daysUntilOvulation,
            fertileWindowStartKey = fertileStartKey,
            fertileWindowEndKey = fertileEndKey,
            isInFertileWindow = isInFertileWindow,
            pastCycles = episodeSummaries.reversed().take(6),
            upcomingPredictedCycles = upcomingCycles
        )
    }

    /**
     * Classifies any calendar day (past, current, or upcoming month) for the Cycle Tracker calendar grid.
     */
    fun classifyDateForCycleCalendar(
        dateKey: String,
        allEntries: List<DailyEntry>,
        status: CycleStatusInfo?
    ): CycleCalendarDayType {
        val loggedFlow = allEntries.firstOrNull { it.dateKey == dateKey }?.let { PeriodFlow.fromRaw(it.periodFlow) }
        if (loggedFlow != null && loggedFlow != PeriodFlow.NONE) {
            return CycleCalendarDayType.LOGGED_PERIOD
        }
        if (status == null) return CycleCalendarDayType.NONE

        val baseStart = status.lastPeriodStartKey
        val cycleLen = status.effectiveCycleLength.coerceIn(21, 45)
        val periodLen = status.periodLengthDays.coerceIn(2, 10)
        val ovulationOffset = (cycleLen - 14).coerceIn(10, cycleLen - 8)

        val diff = DateUtils.daysBetweenSigned(baseStart, dateKey)
        if (diff < 0) return CycleCalendarDayType.NONE

        val dayInCycle = diff % cycleLen
        // For cycles beyond the current one (diff >= cycleLen), mark predicted period
        if (diff >= cycleLen && dayInCycle < periodLen) {
            return CycleCalendarDayType.PREDICTED_PERIOD
        }
        if (dayInCycle == ovulationOffset) {
            return CycleCalendarDayType.OVULATION
        }
        if (dayInCycle in (ovulationOffset - 4)..(ovulationOffset + 1)) {
            return CycleCalendarDayType.FERTILE_WINDOW
        }
        return CycleCalendarDayType.NONE
    }
}
