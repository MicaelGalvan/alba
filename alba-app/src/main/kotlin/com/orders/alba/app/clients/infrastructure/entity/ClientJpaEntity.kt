package com.orders.alba.app.clients.infrastructure.entity

import com.orders.alba.app.clients.domain.Client
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.OffsetDateTime
import java.util.UUID

@Entity
@Table(name = "customers")
class ClientJpaEntity {
    @Id
    var id: UUID = UUID.randomUUID()

    @Column(nullable = false, length = 255)
    var name: String = ""

    @Column(length = 50)
    var phone: String? = null

    @Column(name = "default_address", columnDefinition = "TEXT")
    var defaultAddress: String? = null

    @Column(name = "created_at", nullable = false)
    var createdAt: OffsetDateTime = OffsetDateTime.now()

    constructor()

    constructor(
        id: UUID,
        name: String,
        phone: String?,
        defaultAddress: String?,
        createdAt: OffsetDateTime
    ) {
        this.id = id
        this.name = name
        this.phone = phone
        this.defaultAddress = defaultAddress
        this.createdAt = createdAt
    }
    fun toDomain(): Client = com.orders.alba.app.clients.domain.Client(
        id = com.orders.alba.app.clients.domain.ClientId(id.toString()),
        name = name,
        phone = phone,
        defaultAddress = defaultAddress,
        createdAt = createdAt
    )
}
