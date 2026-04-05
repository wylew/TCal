package com.wylew.tcal.data

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

data class CalendarSource(val id: Long, val name: String, val color: Int, var visible: Boolean = true)

class CalendarDataSource(private val context: Context) {

    fun getCalendars(): List<CalendarSource> {
        val calendars = mutableListOf<CalendarSource>()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR
        )
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            null,
            null,
            null
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(CalendarContract.Calendars._ID)
            val nameCol = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
            val colorCol = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_COLOR)
            while (cursor.moveToNext()) {
                calendars.add(
                    CalendarSource(
                        cursor.getLong(idCol),
                        cursor.getString(nameCol),
                        cursor.getInt(colorCol)
                    )
                )
            }
        }
        return calendars
    }

    fun getEventsForDate(date: LocalDateTime, visibleCalendarIds: List<Long>? = null): List<CalendarEvent> {
        val startOfDay = date.toLocalDate().atStartOfDay()
        val endOfDay = date.toLocalDate().atTime(23, 59, 59)
        
        val startMillis = startOfDay.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val endMillis = endOfDay.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        return getEvents(startMillis, endMillis, visibleCalendarIds)
    }

    fun getEventsForRange(startMillis: Long, endMillis: Long, visibleCalendarIds: List<Long>? = null): List<CalendarEvent> {
        return getEvents(startMillis, endMillis, visibleCalendarIds)
    }

    fun searchEvents(query: String, visibleCalendarIds: List<Long>? = null): List<CalendarEvent> {
        return getEvents(0, Long.MAX_VALUE, visibleCalendarIds, query)
    }

    private fun getEvents(startMillis: Long, endMillis: Long, visibleCalendarIds: List<Long>? = null, query: String? = null): List<CalendarEvent> {
        val events = mutableListOf<CalendarEvent>()
        
        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.EVENT_COLOR,
            CalendarContract.Events.ALL_DAY,
            CalendarContract.Events.CALENDAR_DISPLAY_NAME,
            CalendarContract.Events.CALENDAR_ID
        )

        val selectionParts = mutableListOf<String>()
        val selectionArgs = mutableListOf<String>()

        selectionParts.add("((dtstart <= ?) AND (dtend >= ?))")
        selectionArgs.add(endMillis.toString())
        selectionArgs.add(startMillis.toString())

        if (visibleCalendarIds != null) {
            val ids = visibleCalendarIds.joinToString(",")
            selectionParts.add("${CalendarContract.Events.CALENDAR_ID} IN ($ids)")
        }

        if (!query.isNullOrBlank()) {
            selectionParts.add("(${CalendarContract.Events.TITLE} LIKE ? OR ${CalendarContract.Events.DESCRIPTION} LIKE ?)")
            selectionArgs.add("%$query%")
            selectionArgs.add("%$query%")
        }

        val selection = selectionParts.joinToString(" AND ")

        val cursor = context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            projection,
            selection,
            selectionArgs.toTypedArray(),
            "dtstart ASC"
        )

        cursor?.use {
            val idCol = it.getColumnIndex(CalendarContract.Events._ID)
            val titleCol = it.getColumnIndex(CalendarContract.Events.TITLE)
            val descCol = it.getColumnIndex(CalendarContract.Events.DESCRIPTION)
            val startCol = it.getColumnIndex(CalendarContract.Events.DTSTART)
            val endCol = it.getColumnIndex(CalendarContract.Events.DTEND)
            val colorCol = it.getColumnIndex(CalendarContract.Events.EVENT_COLOR)
            val allDayCol = it.getColumnIndex(CalendarContract.Events.ALL_DAY)
            val calNameCol = it.getColumnIndex(CalendarContract.Events.CALENDAR_DISPLAY_NAME)
            val calIdCol = it.getColumnIndex(CalendarContract.Events.CALENDAR_ID)

            while (it.moveToNext()) {
                events.add(
                    CalendarEvent(
                        id = it.getLong(idCol),
                        title = it.getString(titleCol) ?: "(No Title)",
                        description = it.getString(descCol),
                        start = LocalDateTime.ofInstant(Instant.ofEpochMilli(it.getLong(startCol)), ZoneId.systemDefault()),
                        end = LocalDateTime.ofInstant(Instant.ofEpochMilli(it.getLong(endCol)), ZoneId.systemDefault()),
                        color = it.getInt(colorCol),
                        allDay = it.getInt(allDayCol) != 0,
                        calendarName = it.getString(calNameCol),
                        calendarId = it.getLong(calIdCol)
                    )
                )
            }
        }
        
        return events
    }
}
