package com.orders.alba.app.auth.infrastructure.repository

import com.orders.alba.app.auth.infrastructure.entity.AllowedUserJpaEntity

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface AllowedUserJpaRepository : JpaRepository<AllowedUserJpaEntity, UUID> {
    fun findByEmail(email: String): AllowedUserJpaEntity?
    fun existsByEmail(email: String): Boolean
}
