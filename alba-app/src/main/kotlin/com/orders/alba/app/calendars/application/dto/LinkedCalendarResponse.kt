package com.orders.alba.app.calendars.application.dto

import java.time.OffsetDateTime

data class LinkedCalendarResponse(
    val id: String,
    val calendarId: String,
    val calendarName: String,
    val userId: String,
    val createdAt: OffsetDateTime
)
