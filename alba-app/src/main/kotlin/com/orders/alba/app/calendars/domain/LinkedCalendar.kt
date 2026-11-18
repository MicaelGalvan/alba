package com.orders.alba.app.calendars.domain

import java.time.OffsetDateTime

data class LinkedCalendar(
    val id: LinkedCalendarId,
    val userId: String,
    val calendarId: String,
    val calendarName: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: OffsetDateTime,
    val createdAt: OffsetDateTime
)
