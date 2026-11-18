package com.orders.alba.app.calendars.infrastructure.adapter

import com.orders.alba.app.calendars.domain.LinkedCalendar
import com.orders.alba.app.calendars.domain.LinkedCalendarId
import com.orders.alba.app.calendars.domain.LinkedCalendarRepository
import com.orders.alba.app.calendars.infrastructure.entity.LinkedCalendarJpaEntity
import com.orders.alba.app.calendars.infrastructure.repository.LinkedCalendarJpaRepository
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class LinkedCalendarRepositoryAdapter(
    private val jpaRepository: LinkedCalendarJpaRepository
) : LinkedCalendarRepository {

    override fun findById(id: LinkedCalendarId): LinkedCalendar? {
        return jpaRepository.findById(UUID.fromString(id.value)).map { it.toDomain() }.orElse(null)
    }

    override fun findByUserId(userId: String): List<LinkedCalendar> {
        return jpaRepository.findByUserId(userId).map { it.toDomain() }
    }

    override fun findAll(): List<LinkedCalendar> {
        return jpaRepository.findAll().map { it.toDomain() }
    }

    override fun save(calendar: LinkedCalendar): LinkedCalendar {
        val entity = LinkedCalendarJpaEntity(
            id = UUID.fromString(calendar.id.value),
            userId = calendar.userId,
            calendarId = calendar.calendarId,
            calendarName = calendar.calendarName,
            accessToken = calendar.accessToken,
            refreshToken = calendar.refreshToken,
            expiresAt = calendar.expiresAt,
            createdAt = calendar.createdAt
        )
        return jpaRepository.save(entity).toDomain()
    }

    override fun deleteById(id: LinkedCalendarId) {
        jpaRepository.deleteById(UUID.fromString(id.value))
    }
}
