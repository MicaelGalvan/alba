package com.orders.alba.app.clients.application.service

import com.orders.alba.app.clients.application.dto.ClientPurchaseHistoryResponse
import com.orders.alba.app.clients.application.dto.ClientResponse
import com.orders.alba.app.clients.application.dto.ClientSummaryResponse
import com.orders.alba.app.clients.application.dto.CreateClientRequest
import com.orders.alba.app.clients.application.dto.OrderHistoryItem
import com.orders.alba.app.clients.domain.Client
import com.orders.alba.app.clients.domain.ClientId
import com.orders.alba.app.clients.domain.ClientRepository
import com.orders.alba.app.orders.domain.OrderRepository
import com.orders.alba.core.exception.BusinessException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.OffsetDateTime

@Service
@Transactional
class ClientService(
    private val clientRepository: ClientRepository,
    private val orderRepository: OrderRepository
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

    @Transactional(readOnly = true)
    fun getById(id: String): ClientResponse {
        val client = clientRepository.findById(ClientId(id))
            ?: throw BusinessException("Client not found: $id", "CLIENT_NOT_FOUND")
        return toResponse(client)
    }

    @Transactional(readOnly = true)
    fun list(): List<ClientResponse> {
        return clientRepository.findAll().map(::toResponse)
    }

    @Transactional(readOnly = true)
    fun getSummary(): List<ClientSummaryResponse> {
        return clientRepository.findSummary().map { summary ->
            ClientSummaryResponse(
                id = summary.id,
                name = summary.name,
                phone = summary.phone,
                orderCount = summary.orderCount,
                totalSpent = summary.totalSpent
            )
        }
    }

    @Transactional(readOnly = true)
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

    fun delete(id: String) {
        val existing = clientRepository.findById(ClientId(id))
            ?: throw BusinessException("Client not found: $id", "CLIENT_NOT_FOUND")

        val orders = orderRepository.findByCustomerId(id)
        if (orders.isNotEmpty()) {
            throw BusinessException(
                "No se puede eliminar al cliente porque tiene ${orders.size} pedido(s) asociado(s)",
                "CLIENT_HAS_ORDERS"
            )
        }

        clientRepository.deleteById(existing.id)
    }

    @Transactional(readOnly = true)
    fun getPurchaseHistory(clientId: String): ClientPurchaseHistoryResponse {
        val client = clientRepository.findById(ClientId(clientId))
            ?: throw BusinessException("Client not found: $clientId", "CLIENT_NOT_FOUND")

        val orders = orderRepository.findByCustomerId(clientId)
            .sortedByDescending { it.deliveryAt }

        val recentOrders = orders.take(10).map { order ->
            OrderHistoryItem(
                id = order.id.value,
                title = order.title,
                description = order.description,
                deliveryAt = order.deliveryAt,
                deliveryType = order.deliveryType,
                totalAmount = order.totalAmount,
                status = order.status,
                paymentStatus = order.paymentStatus
            )
        }

        // Calculate favorite products by counting title occurrences
        val favoriteProducts = orders
            .map { it.title }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key }

        return ClientPurchaseHistoryResponse(
            clientId = client.id.value,
            clientName = client.name,
            clientPhone = client.phone,
            recentOrders = recentOrders,
            totalOrders = orders.size,
            favoriteProducts = favoriteProducts
        )
    }

    private fun toResponse(client: Client): ClientResponse = ClientResponse(
        id = client.id.value,
        name = client.name,
        phone = client.phone,
        defaultAddress = client.defaultAddress,
        createdAt = client.createdAt
    )
}
