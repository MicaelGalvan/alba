package com.orders.alba.app.clients.domain

interface ClientRepository {
    fun findById(id: ClientId): Client?
    fun findByName(name: String): Client?
    fun findAll(): List<Client>
    fun findByNameContaining(name: String): List<Client>
    fun save(client: Client): Client
}
