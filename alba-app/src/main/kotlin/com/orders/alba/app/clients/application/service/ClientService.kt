package com.orders.alba.app.clients.application.service

import com.orders.alba.app.clients.application.dto.ClientResponse
import com.orders.alba.app.clients.application.dto.CreateClientRequest
import com.orders.alba.app.clients.domain.Client
import com.orders.alba.app.clients.domain.ClientId
import com.orders.alba.app.clients.domain.ClientRepository
import com.orders.alba.core.exception.BusinessException
import org.springframework.stereotype.Service
import java.time.OffsetDateTime

@Service
class ClientService(
    private val clientRepository: ClientRepository
) {

    fun create(request: CreateClientRequest): ClientResponse {
        val client = Client(
            id = ClientId.generate(),
            name = request.name.trim(),
            phone = request.phone?.trim(),
            defaultAddress = request.defaultAddress?.trim(),
            createdAt = OffsetDateTime.now()
        )
        val saved = clientRepository.save(client)
        return toResponse(saved)
    }

    fun getById(id: String): ClientResponse {
        val client = clientRepository.findById(ClientId(id))
            ?: throw BusinessException("Client not found: $id", "CLIENT_NOT_FOUND")
        return toResponse(client)
    }

    fun list(): List<ClientResponse> {
        return clientRepository.findAll().map(::toResponse)
    }

    fun search(query: String): List<ClientResponse> {
        return clientRepository.findByNameContaining(query).map(::toResponse)
    }

    fun update(id: String, request: CreateClientRequest): ClientResponse {
        val existing = clientRepository.findById(ClientId(id))
            ?: throw BusinessException("Client not found: $id", "CLIENT_NOT_FOUND")
        val updated = existing.copy(
            name = request.name.trim(),
            phone = request.phone?.trim(),
            defaultAddress = request.defaultAddress?.trim()
        )
        val saved = clientRepository.save(updated)
        return toResponse(saved)
    }

    private fun toResponse(client: Client): ClientResponse = ClientResponse(
        id = client.id.value,
        name = client.name,
        phone = client.phone,
        defaultAddress = client.defaultAddress,
        createdAt = client.createdAt
    )
}
