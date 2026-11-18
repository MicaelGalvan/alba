package com.orders.alba.app.clients.infrastructure.adapter

import com.orders.alba.app.clients.domain.Client
import com.orders.alba.app.clients.domain.ClientId
import com.orders.alba.app.clients.domain.ClientRepository
import com.orders.alba.app.clients.infrastructure.entity.ClientJpaEntity
import com.orders.alba.app.clients.infrastructure.repository.ClientJpaRepository
import org.springframework.stereotype.Component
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
}
