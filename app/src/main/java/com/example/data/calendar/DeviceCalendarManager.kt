package com.example.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.data.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CalendarEventItem(
    val id: String,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val timeLabel: String,
    val location: String,
    val calendarName: String,
    val colorInt: Int,
    val looksLikeCelebration: Boolean
)

/**
 * Read-only Android CalendarContract.Instances reader.
 * Uses least-privilege runtime permission READ_CALENDAR to fetch meetings, reminders,
 * tasks, birthdays, and anniversaries synced to the user's device calendars.
 */
object DeviceCalendarManager {

    private val CELEBRATION_KEYWORDS = listOf(
        "birthday", "bday", "b-day", "anniversary", "wedding", "graduation",
        "milestone", "celebration", "party", "festival", "engagement"
    )

    fun hasPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun loadEventsForDate(
        context: Context,
        dateKey: String
    ): List<CalendarEventItem> = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) return@withContext emptyList()

        val (startMillis, endMillis) = dayBoundsMillis(dateKey)
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, startMillis)
        ContentUris.appendId(builder, endMillis)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.DISPLAY_COLOR
        )

        val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        val results = mutableListOf<CalendarEventItem>()

        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.ALL_DAY} DESC, ${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val locIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val calIdx = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val colorIdx = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)

                val seenKeys = mutableSetOf<String>()
                while (cursor.moveToNext() && results.size < 40) {
                    val rawTitle = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty().trim() else ""
                    if (rawTitle.isBlank()) continue
                    val eventId = if (idIdx >= 0) cursor.getLong(idIdx).toString() else rawTitle.hashCode().toString()
                    val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else startMillis
                    val end = if (endIdx >= 0) cursor.getLong(endIdx) else begin
                    val allDay = if (allDayIdx >= 0) cursor.getInt(allDayIdx) != 0 else false
                    val location = if (locIdx >= 0) cursor.getString(locIdx).orEmpty().trim() else ""
                    val calName = if (calIdx >= 0) cursor.getString(calIdx).orEmpty().trim() else ""
                    val colorInt = if (colorIdx >= 0) cursor.getInt(colorIdx) else 0

                    // Skip all-day events from adjacent UTC boundary if they do not overlap the noon window
                    if (allDay && end <= startMillis) continue

                    val dedupKey = "${eventId}_$begin"
                    if (!seenKeys.add(dedupKey)) continue

                    val label = if (allDay) {
                        "All day"
                    } else {
                        timeFmt.format(Date(begin))
                    }

                    val lowerTitle = rawTitle.lowercase(Locale.ROOT)
                    val lowerCal = calName.lowercase(Locale.ROOT)
                    val isCelebration = CELEBRATION_KEYWORDS.any { kw ->
                        lowerTitle.contains(kw) || lowerCal.contains("birthday") || lowerCal.contains("holiday")
                    }

                    results.add(
                        CalendarEventItem(
                            id = "${eventId}_$dateKey",
                            title = rawTitle.take(120),
                            startMillis = begin,
                            endMillis = end,
                            allDay = allDay,
                            timeLabel = label,
                            location = location.take(80),
                            calendarName = calName.take(40),
                            colorInt = colorInt,
                            looksLikeCelebration = isCelebration
                        )
                    )
                }
            }
        }
        results
    }

    private fun dayBoundsMillis(dateKey: String): Pair<Long, Long> {
        val (year, monthZero) = DateUtils.yearMonthOf(dateKey)
        val day = DateUtils.dayNumberOf(dateKey).toIntOrNull() ?: 1
        val startCal = Calendar.getInstance().apply {
            set(year, monthZero, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            set(year, monthZero, day, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }
}
