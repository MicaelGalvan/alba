package com.orders.alba.app.auth.infrastructure.entity

import com.orders.alba.app.auth.domain.AllowedUser
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.OffsetDateTime
import java.util.UUID

@Entity
@Table(name = "allowed_users")
class AllowedUserJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID = UUID.randomUUID(),

    @Column(unique = true, nullable = false, length = 255)
    val email: String,

    @Column(length = 255)
    val name: String? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: OffsetDateTime = OffsetDateTime.now()
) {
    fun toDomain(): AllowedUser = AllowedUser(
        id = id,
        email = email,
        name = name,
        createdAt = createdAt
    )
}
