package com.orders.alba.app.clients.infrastructure.adapter

import com.orders.alba.app.clients.domain.Client
import com.orders.alba.app.clients.domain.ClientId
import com.orders.alba.app.clients.domain.ClientRepository
import com.orders.alba.app.clients.domain.ClientSummary
import com.orders.alba.app.clients.infrastructure.entity.ClientJpaEntity
import com.orders.alba.app.clients.infrastructure.repository.ClientJpaRepository
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.util.UUID

@Component
class ClientRepositoryAdapter(
    private val jpaRepository: ClientJpaRepository
) : ClientRepository {

    override fun findById(id: ClientId): Client? {
        return jpaRepository.findById(UUID.fromString(id.value))
            .map { it.toDomain() }
            .orElse(null)
    }

    override fun findByName(name: String): Client? {
        return jpaRepository.findByNameIgnoreCase(name)?.toDomain()
    }

    override fun findAll(): List<Client> {
        return jpaRepository.findAll().map { it.toDomain() }
    }

    override fun findByNameContaining(name: String): List<Client> {
        return jpaRepository.findByNameContaining(name).map { it.toDomain() }
    }

    override fun findByPhone(phone: String): Client? {
        return jpaRepository.findByPhone(phone)?.toDomain()
    }

    override fun findByPhoneContaining(phone: String): List<Client> {
        return jpaRepository.findByPhoneContaining(phone).map { it.toDomain() }
    }

    override fun save(client: Client): Client {
        val entity = ClientJpaEntity(
            id = UUID.fromString(client.id.value),
            name = client.name,
            phone = client.phone,
            defaultAddress = client.defaultAddress,
            createdAt = client.createdAt
        )
        val saved = jpaRepository.save(entity)
        return saved.toDomain()
    }

    override fun deleteById(id: ClientId): Boolean {
        val uuid = UUID.fromString(id.value)
        if (!jpaRepository.existsById(uuid)) return false
        jpaRepository.deleteById(uuid)
        return true
    }

    override fun findSummary(): List<ClientSummary> {
        return jpaRepository.findSummary().map { row ->
            object : ClientSummary {
                override val id: String = row[0].toString()
                override val name: String = row[1].toString()
                override val phone: String? = row[2] as? String
                override val orderCount: Int = (row[3] as? Number)?.toInt() ?: 0
                override val totalSpent: BigDecimal = BigDecimal((row[4] as? Number)?.toString() ?: "0")
            }
        }
    }
}
