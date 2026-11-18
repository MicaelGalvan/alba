package com.orders.alba.app.calendars.infrastructure.entity

import com.orders.alba.app.calendars.domain.LinkedCalendar
import com.orders.alba.app.calendars.domain.LinkedCalendarId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.OffsetDateTime
import java.util.UUID

@Entity
@Table(name = "linked_calendars")
class LinkedCalendarJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID = UUID.randomUUID(),

    @Column(name = "user_id", nullable = false, length = 255)
    val userId: String,

    @Column(name = "calendar_id", nullable = false, length = 255)
    val calendarId: String,

    @Column(name = "calendar_name", nullable = false, length = 255)
    val calendarName: String,

    @Column(name = "access_token", nullable = false, columnDefinition = "TEXT")
    val accessToken: String,

    @Column(name = "refresh_token", nullable = false, columnDefinition = "TEXT")
    val refreshToken: String,

    @Column(name = "expires_at", nullable = false)
    val expiresAt: OffsetDateTime,

    @Column(name = "created_at", nullable = false)
    val createdAt: OffsetDateTime = OffsetDateTime.now()
) {
    fun toDomain(): LinkedCalendar = LinkedCalendar(
        id = LinkedCalendarId(id.toString()),
        userId = userId,
        calendarId = calendarId,
        calendarName = calendarName,
        accessToken = accessToken,
        refreshToken = refreshToken,
        expiresAt = expiresAt,
        createdAt = createdAt
    )
}
