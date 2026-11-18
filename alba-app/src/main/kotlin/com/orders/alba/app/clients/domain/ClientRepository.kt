package com.orders.alba.app.clients.domain

import java.math.BigDecimal

interface ClientSummary {
    val id: String
    val name: String
    val phone: String?
    val orderCount: Int
    val totalSpent: BigDecimal
}

interface ClientRepository {
    fun findById(id: ClientId): Client?
    fun findByName(name: String): Client?
    fun findByPhone(phone: String): Client?
    fun findAll(): List<Client>
    fun findByNameContaining(name: String): List<Client>
    fun findByPhoneContaining(phone: String): List<Client>
    fun save(client: Client): Client
    fun deleteById(id: ClientId): Boolean
    fun findSummary(): List<ClientSummary>
}
