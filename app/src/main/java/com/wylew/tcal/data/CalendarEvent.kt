package com.wylew.tcal.data

import java.time.LocalDateTime

data class CalendarEvent(
    val id: Long,
    val title: String,
    val description: String?,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val color: Int,
    val allDay: Boolean,
    val calendarName: String?,
    val calendarId: Long
)
