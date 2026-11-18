package com.orders.alba.app.orders.application.service

import com.orders.alba.app.clients.domain.Client
import com.orders.alba.app.clients.domain.ClientId
import com.orders.alba.app.clients.domain.ClientRepository
import com.orders.alba.app.calendars.application.service.CalendarSyncService
import com.orders.alba.app.orders.application.dto.QuickOrderRequest
import com.orders.alba.app.orders.domain.*
import com.orders.alba.core.exception.BusinessException
import io.mockk.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.time.OffsetDateTime

class OrderServiceQuickTest {

    private val orderRepository = mockk<OrderRepository>(relaxed = true)
    private val clientRepository = mockk<ClientRepository>(relaxed = true)
    private val calendarSyncService = mockk<CalendarSyncService>(relaxed = true)

    private lateinit var orderService: OrderService

    @BeforeEach
    fun setup() {
        orderService = OrderService(orderRepository, clientRepository, calendarSyncService)
    }

    @Test
    fun `createQuick should create order with default customer when no name provided`() {
        val request = QuickOrderRequest(title = "10 facturas de queso")

        val defaultClient = Client(
            id = ClientId("default-customer"),
            name = "Sin cliente específico",
            phone = null,
            defaultAddress = null,
            createdAt = OffsetDateTime.now()
        )
        every { clientRepository.findByName("Sin cliente específico") } returns defaultClient
        every { orderRepository.save(any()) } answers { firstArg<Order>() }

        val response = orderService.createQuick(request)

        assertEquals("Sin cliente específico", response.customerName)
        assertEquals("10 facturas de queso", response.title)
        // Delivery date should be now (current time)
        assertEquals(OffsetDateTime.now().year, response.deliveryAt.year)
        assertEquals(OffsetDateTime.now().monthValue, response.deliveryAt.monthValue)
        assertEquals(OffsetDateTime.now().dayOfMonth, response.deliveryAt.dayOfMonth)
        assertEquals(OrderStatus.DELIVERED, response.status)
    }

    @Test
    fun `createQuick should create order with existing customer`() {
        val request = QuickOrderRequest(title = "Torta", customerName = "María")

        val client = Client(
            id = ClientId("cust-1"),
            name = "María",
            phone = "+5491112345678",
            defaultAddress = null,
            createdAt = OffsetDateTime.now()
        )
        every { clientRepository.findByName("María") } returns client
        every { clientRepository.findById(ClientId("cust-1")) } returns client
        every { orderRepository.save(any()) } answers {
            val order = firstArg<Order>()
            // Simulate that save returns the order with the customer ID
            order
        }

        val response = orderService.createQuick(request)

        assertEquals("María", response.customerName)
        assertEquals("+5491112345678", response.customerPhone)
    }

    @Test
    fun `createQuick should create new customer if not found`() {
        val request = QuickOrderRequest(title = "Facturas", customerName = "Nuevo Cliente")

        val newClient = Client(
            id = ClientId("new-cust"),
            name = "Nuevo Cliente",
            phone = null,
            defaultAddress = null,
            createdAt = OffsetDateTime.now()
        )
        every { clientRepository.findByName("Nuevo Cliente") } returns null
        every { clientRepository.save(any()) } returns newClient
        every { orderRepository.save(any()) } answers { firstArg<Order>() }

        val response = orderService.createQuick(request)

        assertEquals("Nuevo Cliente", response.customerName)
        verify { clientRepository.save(any()) }
    }

    @Test
    fun `createQuick should use provided delivery date`() {
        val deliveryDate = OffsetDateTime.now().plusDays(2)
        val request = QuickOrderRequest(title = "Torta", deliveryAt = deliveryDate)

        val defaultClient = Client(
            id = ClientId("default-customer"),
            name = "Sin cliente específico",
            phone = null,
            defaultAddress = null,
            createdAt = OffsetDateTime.now()
        )
        every { clientRepository.findByName("Sin cliente específico") } returns defaultClient
        every { orderRepository.save(any()) } answers { firstArg<Order>() }

        val response = orderService.createQuick(request)

        assertEquals(deliveryDate, response.deliveryAt)
    }

    @Test
    fun `createQuick should calculate payment status correctly`() {
        val request = QuickOrderRequest(
            title = "Torta",
            totalAmount = BigDecimal("100.00"),
            depositAmount = BigDecimal("50.00")
        )

        val defaultClient = Client(
            id = ClientId("default-customer"),
            name = "Sin cliente específico",
            phone = null,
            defaultAddress = null,
            createdAt = OffsetDateTime.now()
        )
        every { clientRepository.findByName("Sin cliente específico") } returns defaultClient
        every { orderRepository.save(any()) } answers { firstArg<Order>() }

        val response = orderService.createQuick(request)

        assertEquals(PaymentStatus.DEPOSIT_PAID, response.paymentStatus)
        assertEquals(BigDecimal("50.00"), response.balanceAmount)
    }

    @Test
    fun `createQuick should throw when deposit exceeds total`() {
        val request = QuickOrderRequest(
            title = "Torta",
            totalAmount = BigDecimal("50.00"),
            depositAmount = BigDecimal("100.00")
        )

        assertThrows<BusinessException> {
            orderService.createQuick(request)
        }
    }

    @Test
    fun `createQuick should handle calendar sync failure gracefully`() {
        val request = QuickOrderRequest(title = "Facturas")

        val defaultClient = Client(
            id = ClientId("default-customer"),
            name = "Sin cliente específico",
            phone = null,
            defaultAddress = null,
            createdAt = OffsetDateTime.now()
        )
        every { clientRepository.findByName("Sin cliente específico") } returns defaultClient
        every { orderRepository.save(any()) } answers { firstArg<Order>() }
        every { calendarSyncService.syncOrder(any()) } throws RuntimeException("API down")

        val response = orderService.createQuick(request)

        // Should still succeed despite calendar failure
        assertEquals("Facturas", response.title)
    }

    @Test
    fun `createQuick should create default customer if it doesn't exist`() {
        val request = QuickOrderRequest(title = "10 medialunas")

        val newDefaultClient = Client(
            id = ClientId("new-default"),
            name = "Sin cliente específico",
            phone = null,
            defaultAddress = null,
            createdAt = OffsetDateTime.now()
        )
        every { clientRepository.findByName("Sin cliente específico") } returns null
        every { clientRepository.save(any()) } returns newDefaultClient
        every { orderRepository.save(any()) } answers { firstArg<Order>() }

        val response = orderService.createQuick(request)

        assertEquals("Sin cliente específico", response.customerName)
        verify { clientRepository.save(any()) }
    }
}
