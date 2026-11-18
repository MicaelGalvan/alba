package com.orders.alba.app.clients.application.service

import com.orders.alba.app.clients.application.dto.*
import com.orders.alba.app.clients.domain.*
import com.orders.alba.app.orders.domain.OrderRepository
import com.orders.alba.core.exception.BusinessException
import io.mockk.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.OffsetDateTime

class ClientServiceTest {

    private val clientRepository: ClientRepository = mockk()
    private val orderRepository: OrderRepository = mockk()
    private lateinit var clientService: ClientService

    @BeforeEach
    fun setup() {
        clientService = ClientService(clientRepository, orderRepository)
        clearAllMocks()
    }

    @Test
    fun `create should save and return client`() {
        val request = CreateClientRequest(name = "Juan Pérez", phone = "+521234567890")
        val client = Client(
            id = ClientId("client-1"),
            name = "Juan Pérez",
            phone = "+521234567890",
            defaultAddress = null,
            createdAt = OffsetDateTime.now()
        )
        every { clientRepository.save(any()) } returns client

        val response = clientService.create(request)

        assertEquals("Juan Pérez", response.name)
        assertEquals("+521234567890", response.phone)
        verify { clientRepository.save(any()) }
    }

    @Test
    fun `getById should return client when exists`() {
        val client = Client(
            id = ClientId("client-1"),
            name = "Juan Pérez",
            phone = "+521234567890",
            defaultAddress = null,
            createdAt = OffsetDateTime.now()
        )
        every { clientRepository.findById(ClientId("client-1")) } returns client

        val response = clientService.getById("client-1")

        assertEquals("client-1", response.id)
        assertEquals("Juan Pérez", response.name)
    }

    @Test
    fun `getById should throw when not found`() {
        every { clientRepository.findById(any()) } returns null

        assertThrows<BusinessException> {
            clientService.getById("non-existent")
        }
    }

    @Test
    fun `list should return all clients`() {
        val clients = listOf(
            Client(ClientId("1"), "Juan", null, null, OffsetDateTime.now()),
            Client(ClientId("2"), "María", null, null, OffsetDateTime.now())
        )
        every { clientRepository.findAll() } returns clients

        val result = clientService.list()

        assertEquals(2, result.size)
        assertEquals("Juan", result[0].name)
    }

    @Test
    fun `search should filter by name`() {
        val client = Client(ClientId("1"), "Juan Pérez", null, null, OffsetDateTime.now())
        every { clientRepository.findByNameContaining("juan") } returns listOf(client)

        val result = clientService.search("juan")

        assertEquals(1, result.size)
        assertEquals("Juan Pérez", result[0].name)
        verify { clientRepository.findByNameContaining("juan") }
    }

    @Test
    fun `update should update existing client`() {
        val existing = Client(
            id = ClientId("client-1"),
            name = "Juan",
            phone = null,
            defaultAddress = null,
            createdAt = OffsetDateTime.now()
        )
        val updated = Client(
            id = ClientId("client-1"),
            name = "Juan Pérez",
            phone = "+521234567890",
            defaultAddress = null,
            createdAt = existing.createdAt
        )
        every { clientRepository.findById(ClientId("client-1")) } returns existing
        every { clientRepository.save(any()) } returns updated

        val request = CreateClientRequest(name = "Juan Pérez", phone = "+521234567890")
        val response = clientService.update("client-1", request)

        assertEquals("Juan Pérez", response.name)
        assertEquals("+521234567890", response.phone)
    }

    @Test
    fun `update should throw when not found`() {
        every { clientRepository.findById(any()) } returns null

        val request = CreateClientRequest(name = "Nuevo")
        assertThrows<BusinessException> {
            clientService.update("non-existent", request)
        }
    }
}
