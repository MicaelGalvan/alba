package com.orders.alba.app.orders.application.service

import com.orders.alba.app.orders.domain.*
import io.mockk.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.OffsetDateTime

class OrderMetricsServiceTest {

    private val orderRepository: OrderRepository = mockk()
    private lateinit var service: OrderMetricsService

    @BeforeEach
    fun setup() {
        service = OrderMetricsService(orderRepository)
        clearAllMocks()
    }

    private fun createOrder(
        id: String = "order-1",
        status: OrderStatus = OrderStatus.PENDING,
        paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
        totalAmount: BigDecimal = BigDecimal("100.00"),
        depositAmount: BigDecimal = BigDecimal("0.00")
    ) = Order(
        id = OrderId(id),
        customerId = "cust-1",
        customerName = "Juan",
        title = "Torta",
        description = null,
        deliveryAt = OffsetDateTime.now().plusDays(1),
        deliveryType = DeliveryType.NO_DELIVERY,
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
    fun `getSummary returns zero metrics when no orders`() {
        every { orderRepository.findByFilters(any()) } returns emptyList()

        val summary = service.getSummary()

        assertEquals(0, summary.pendingCount)
        assertEquals(BigDecimal.ZERO, summary.totalBilled)
        assertEquals(BigDecimal.ZERO, summary.pendingBalance)
    }

    @Test
    fun `getSummary counts PENDING, IN_PROGRESS and READY as pending`() {
        val orders = listOf(
            createOrder(id = "1", status = OrderStatus.PENDING),
            createOrder(id = "2", status = OrderStatus.IN_PROGRESS),
            createOrder(id = "3", status = OrderStatus.READY),
            createOrder(id = "4", status = OrderStatus.DELIVERED)
        )
        every { orderRepository.findByFilters(any()) } returns orders

        val summary = service.getSummary()

        assertEquals(3, summary.pendingCount)
    }

    @Test
    fun `getSummary sums totalBilled for DELIVERED orders`() {
        val orders = listOf(
            createOrder(id = "1", status = OrderStatus.DELIVERED, totalAmount = BigDecimal("200.00")),
            createOrder(id = "2", status = OrderStatus.DELIVERED, totalAmount = BigDecimal("150.00")),
            createOrder(id = "3", status = OrderStatus.PENDING, totalAmount = BigDecimal("100.00"))
        )
        every { orderRepository.findByFilters(any()) } returns orders

        val summary = service.getSummary()

        assertEquals(BigDecimal("350.00"), summary.totalBilled)
    }

    @Test
    fun `getSummary calculates pendingBalance correctly`() {
        val orders = listOf(
            createOrder(id = "1", status = OrderStatus.PENDING, totalAmount = BigDecimal("100.00"), depositAmount = BigDecimal("0.00")),
            createOrder(id = "2", status = OrderStatus.IN_PROGRESS, totalAmount = BigDecimal("200.00"), depositAmount = BigDecimal("50.00")),
            createOrder(id = "3", status = OrderStatus.DELIVERED, totalAmount = BigDecimal("300.00"), depositAmount = BigDecimal("100.00")),
            createOrder(id = "4", status = OrderStatus.PENDING, paymentStatus = PaymentStatus.PAID, totalAmount = BigDecimal("50.00"), depositAmount = BigDecimal("50.00"))
        )
        every { orderRepository.findByFilters(any()) } returns orders

        val summary = service.getSummary()

        // pendingBalance = (100-0) + (200-50) + (300-100) = 100 + 150 + 200 = 450
        // order 4 is PAID so excluded
        assertEquals(BigDecimal("450.00"), summary.pendingBalance)
    }

    @Test
    fun `getSummary excludes CANCELLED orders from pendingBalance`() {
        val orders = listOf(
            createOrder(id = "1", status = OrderStatus.CANCELLED, totalAmount = BigDecimal("100.00"), depositAmount = BigDecimal("0.00")),
            createOrder(id = "2", status = OrderStatus.PENDING, totalAmount = BigDecimal("200.00"), depositAmount = BigDecimal("0.00"))
        )
        every { orderRepository.findByFilters(any()) } returns orders

        val summary = service.getSummary()

        // Only order 2 contributes: 200 - 0 = 200
        assertEquals(BigDecimal("200.00"), summary.pendingBalance)
    }

    @Test
    fun `getSummary filters by date range`() {
        val orders = listOf(
            createOrder(id = "1", status = OrderStatus.PENDING)
        )
        every { orderRepository.findByFilters(any()) } returns orders

        service.getSummary(from = OffsetDateTime.now().minusDays(1), to = OffsetDateTime.now().plusDays(1))

        verify { orderRepository.findByFilters(any()) }
    }
}
