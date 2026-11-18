package com.orders.alba.app.calendars.infrastructure.repository

import com.orders.alba.app.calendars.infrastructure.entity.LinkedCalendarJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface LinkedCalendarJpaRepository : JpaRepository<LinkedCalendarJpaEntity, UUID> {
    fun findByUserId(userId: String): List<LinkedCalendarJpaEntity>
}
