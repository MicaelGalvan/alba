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
class AllowedUserJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null

    @Column(unique = true, nullable = false, length = 255)
    var email: String = ""

    @Column(length = 255)
    var name: String? = null

    @Column(name = "created_at", nullable = false)
    var createdAt: OffsetDateTime = OffsetDateTime.now()

    constructor() : super()

    constructor(
        id: UUID? = null,
        email: String,
        name: String? = null,
        createdAt: OffsetDateTime = OffsetDateTime.now()
    ) : super() {
        this.id = id
        this.email = email
        this.name = name
        this.createdAt = createdAt
    }
    fun toDomain(): AllowedUser = AllowedUser(
        id = id!!,
        email = email,
        name = name,
        createdAt = createdAt
    )
}
