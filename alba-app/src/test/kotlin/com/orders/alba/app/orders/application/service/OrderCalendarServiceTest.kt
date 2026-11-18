package com.orders.alba.app.orders.application.service

import com.orders.alba.app.orders.domain.*
import io.mockk.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.OffsetDateTime

class OrderCalendarServiceTest {

    private val orderRepository: OrderRepository = mockk()
    private lateinit var service: OrderCalendarService

    @BeforeEach
    fun setup() {
        service = OrderCalendarService(orderRepository)
        clearAllMocks()
    }

    private fun createOrder(
        id: String = "order-1",
        status: OrderStatus = OrderStatus.PENDING,
        paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
        deliveryType: DeliveryType = DeliveryType.NO_DELIVERY,
        totalAmount: BigDecimal = BigDecimal("100.00"),
        depositAmount: BigDecimal = BigDecimal("0.00"),
        customerName: String = "María",
        title: String = "Torta 2kg"
    ) = Order(
        id = OrderId(id),
        customerId = "cust-1",
        customerName = customerName,
        title = title,
        description = null,
        deliveryAt = OffsetDateTime.now().plusDays(1),
        deliveryType = deliveryType,
        deliveryAddress = null,
        totalAmount = totalAmount,
        depositAmount = depositAmount,
        paymentStatus = paymentStatus,
        status = status,
        productionReminder = false,
        createdAt = OffsetDateTime.now(),
        updatedAt = OffsetDateTime.now()
    )

    @Test
    fun `getCalendarEvents returns empty list when no orders`() {
        every { orderRepository.findByFilters(any()) } returns emptyList()

        val events = service.getCalendarEvents()

        assertEquals(0, events.size)
    }

    @Test
    fun `getCalendarEvents formats title with SIN ENVÍO for NO_DELIVERY`() {
        val orders = listOf(
            createOrder(deliveryType = DeliveryType.NO_DELIVERY, paymentStatus = PaymentStatus.PAID)
        )
        every { orderRepository.findByFilters(any()) } returns orders

        val events = service.getCalendarEvents()

        assertEquals(1, events.size)
        assertEquals("[SIN ENVÍO] Torta 2kg - María (Pagado)", events[0].title)
    }

    @Test
    fun `getCalendarEvents formats title with CON ENVÍO for WITH_DELIVERY`() {
        val orders = listOf(
            createOrder(deliveryType = DeliveryType.WITH_DELIVERY, paymentStatus = PaymentStatus.DEPOSIT_PAID, depositAmount = BigDecimal("30.00"))
        )
        every { orderRepository.findByFilters(any()) } returns orders

        val events = service.getCalendarEvents()

        assertEquals(1, events.size)
        assertTrue(events[0].title.startsWith("[CON ENVÍO]"))
        assertTrue(events[0].title.contains("Resta"))
        assertTrue(events[0].title.contains("María"))
    }

    @Test
    fun `getCalendarEvents sets correct colors for each status`() {
        val orders = listOf(
            createOrder(id = "1", status = OrderStatus.PENDING),
            createOrder(id = "2", status = OrderStatus.IN_PROGRESS),
            createOrder(id = "3", status = OrderStatus.READY),
            createOrder(id = "4", status = OrderStatus.DELIVERED),
            createOrder(id = "5", status = OrderStatus.CANCELLED)
        )
        every { orderRepository.findByFilters(any()) } returns orders

        val events = service.getCalendarEvents()

        assertEquals("#9ca3af", events[0].backgroundColor)
        assertEquals("#3b82f6", events[1].backgroundColor)
        assertEquals("#22c55e", events[2].backgroundColor)
        assertEquals("#15803d", events[3].backgroundColor)
        assertEquals("#ef4444", events[4].backgroundColor)
    }

    @Test
    fun `getCalendarEvents sets end time one hour after delivery`() {
        val deliveryAt = OffsetDateTime.now().plusDays(1)
        val orders = listOf(
            createOrder(id = "1")
        )
        // Need to create order with specific deliveryAt
        val order = Order(
            id = OrderId("1"),
            customerId = "cust-1",
            customerName = "María",
            title = "Torta 2kg",
            description = null,
            deliveryAt = deliveryAt,
            deliveryType = DeliveryType.NO_DELIVERY,
            deliveryAddress = null,
            totalAmount = BigDecimal("100.00"),
            depositAmount = BigDecimal("0.00"),
            paymentStatus = PaymentStatus.UNPAID,
            status = OrderStatus.PENDING,
            productionReminder = false,
            createdAt = OffsetDateTime.now(),
            updatedAt = OffsetDateTime.now()
        )
        every { orderRepository.findByFilters(any()) } returns listOf(order)

        val events = service.getCalendarEvents()

        val end = OffsetDateTime.parse(events[0].end)
        assertEquals(deliveryAt.plusHours(1), end)
    }

    @Test
    fun `getCalendarEvents includes extendedProps with status and deliveryType`() {
        val orders = listOf(
            createOrder(status = OrderStatus.IN_PROGRESS, deliveryType = DeliveryType.WITH_DELIVERY)
        )
        every { orderRepository.findByFilters(any()) } returns orders

        val events = service.getCalendarEvents()

        assertEquals("IN_PROGRESS", events[0].extendedProps.status)
        assertEquals("WITH_DELIVERY", events[0].extendedProps.deliveryType)
    }
}
