package com.dd.took.data.local.calendar

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.provider.CalendarContract
import com.dd.took.domain.parser.CalendarEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarProviderClient @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val contentResolver: ContentResolver
        get() = context.contentResolver

    fun queryEvents(startMillis: Long, endMillis: Long): List<CalendarEvent> {
        if (!hasReadPermission()) return emptyList()

        val events = mutableListOf<CalendarEvent>()
        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.CALENDAR_DISPLAY_NAME,
        )
        val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
        val selectionArgs = arrayOf(startMillis.toString(), endMillis.toString())
        val sortOrder = "${CalendarContract.Events.DTSTART} ASC"

        var cursor: Cursor? = null
        try {
            cursor = contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )
            cursor?.let {
                val idIdx = it.getColumnIndex(CalendarContract.Events._ID)
                val titleIdx = it.getColumnIndex(CalendarContract.Events.TITLE)
                val startIdx = it.getColumnIndex(CalendarContract.Events.DTSTART)
                val endIdx = it.getColumnIndex(CalendarContract.Events.DTEND)
                val locationIdx = it.getColumnIndex(CalendarContract.Events.EVENT_LOCATION)
                val calendarIdx = it.getColumnIndex(CalendarContract.Events.CALENDAR_DISPLAY_NAME)

                while (it.moveToNext()) {
                    val title = if (titleIdx >= 0) it.getString(titleIdx) else null
                    if (title.isNullOrBlank()) continue
                    events.add(
                        CalendarEvent(
                            id = if (idIdx >= 0) it.getLong(idIdx) else 0,
                            title = title,
                            startMillis = if (startIdx >= 0) it.getLong(startIdx) else 0,
                            endMillis = if (endIdx >= 0) it.getLong(endIdx) else 0,
                            location = if (locationIdx >= 0) it.getString(locationIdx) else null,
                            calendarName = if (calendarIdx >= 0) it.getString(calendarIdx) else null,
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } finally {
            cursor?.close()
        }
        return events
    }

    fun queryUpcomingEvents(hoursAhead: Int = 24): List<CalendarEvent> {
        val now = System.currentTimeMillis()
        val end = now + hoursAhead.toLong() * 60 * 60 * 1000
        return queryEvents(now, end)
    }

    fun findNearestEventByKeywords(keywords: List<String>, hoursAhead: Int = 24): CalendarEvent? {
        val events = queryUpcomingEvents(hoursAhead)
        return events.firstOrNull { event ->
            keywords.any { keyword -> event.title.contains(keyword, ignoreCase = true) }
        }
    }

    private fun hasReadPermission(): Boolean =
        context.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
}
