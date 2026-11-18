package com.orders.alba.app.orders.application.service

import com.orders.alba.app.clients.domain.Client
import com.orders.alba.app.clients.domain.ClientId
import com.orders.alba.app.clients.domain.ClientRepository
import com.orders.alba.app.orders.domain.*
import com.orders.alba.app.orders.application.dto.*
import com.orders.alba.app.calendars.application.service.CalendarSyncService
import com.orders.alba.core.exception.BusinessException
import io.mockk.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.time.OffsetDateTime

class OrderServiceTest {

    private val orderRepository: OrderRepository = mockk()
    private val clientRepository: ClientRepository = mockk()
    private val calendarSyncService: CalendarSyncService = mockk(relaxed = true)
    private lateinit var orderService: OrderService

    private val existingCustomer = Client(
        id = ClientId("cust-1"),
        name = "Juan",
        phone = "+5491112345678",
        defaultAddress = null,
        createdAt = OffsetDateTime.now()
    )

    @BeforeEach
    fun setup() {
        orderService = OrderService(orderRepository, clientRepository, calendarSyncService)
        clearAllMocks()
        every { clientRepository.findByName(any()) } returns existingCustomer
        every { clientRepository.findById(ClientId("cust-1")) } returns existingCustomer
    }

    @Test
    fun `create should create order with PENDING status and UNPAID payment`() {
        val request = CreateOrderRequest(
            customerName = "Juan",
            title = "Torta",
            deliveryAt = OffsetDateTime.now().plusDays(1),
            totalAmount = BigDecimal("100.00"),
            depositAmount = BigDecimal("0.00")
        )
        every { orderRepository.save(any()) } answers { firstArg() }

        val response = orderService.create(request)

        assertEquals("100.00", response.totalAmount.toString())
        assertEquals("0.00", response.depositAmount.toString())
        assertEquals("100.00", response.balanceAmount.toString())
        assertEquals(OrderStatus.PENDING, response.status)
        assertEquals(PaymentStatus.UNPAID, response.paymentStatus)
        verify { orderRepository.save(any()) }
    }

    @Test
    fun `create should set DEPOSIT_PAID when deposit is partial`() {
        val request = CreateOrderRequest(
            customerName = "Juan",
            title = "Torta",
            deliveryAt = OffsetDateTime.now().plusDays(1),
            totalAmount = BigDecimal("100.00"),
            depositAmount = BigDecimal("30.00")
        )
        every { orderRepository.save(any()) } answers { firstArg() }

        val response = orderService.create(request)

        assertEquals(PaymentStatus.DEPOSIT_PAID, response.paymentStatus)
        assertEquals("70.00", response.balanceAmount.toString())
    }

    @Test
    fun `create should set PAID when deposit equals total`() {
        val request = CreateOrderRequest(
            customerName = "Juan",
            title = "Torta",
            deliveryAt = OffsetDateTime.now().plusDays(1),
            totalAmount = BigDecimal("100.00"),
            depositAmount = BigDecimal("100.00")
        )
        every { orderRepository.save(any()) } answers { firstArg() }

        val response = orderService.create(request)

        assertEquals(PaymentStatus.PAID, response.paymentStatus)
        assertEquals("0.00", response.balanceAmount.toString())
    }

    @Test
    fun `create should throw when deposit exceeds total`() {
        val request = CreateOrderRequest(
            customerName = "Juan",
            title = "Torta",
            deliveryAt = OffsetDateTime.now().plusDays(1),
            totalAmount = BigDecimal("50.00"),
            depositAmount = BigDecimal("100.00")
        )

        assertThrows<BusinessException> {
            orderService.create(request)
        }
    }

    @Test
    fun `getById should return order when exists`() {
        val order = Order(
            id = OrderId("order-1"),
            customerId = "cust-1",
            customerName = "Juan",
            title = "Torta",
            description = null,
            deliveryAt = OffsetDateTime.now().plusDays(1),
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
        every { orderRepository.findById(OrderId("order-1")) } returns order

        val response = orderService.getById("order-1")

        assertEquals("order-1", response.id)
        assertEquals("Torta", response.title)
        assertEquals("+5491112345678", response.customerPhone)
    }

    @Test
    fun `getById should return null customerPhone when client not found`() {
        val order = Order(
            id = OrderId("order-1"),
            customerId = "unknown-cust",
            customerName = "Desconocido",
            title = "Torta",
            description = null,
            deliveryAt = OffsetDateTime.now().plusDays(1),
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
        every { orderRepository.findById(OrderId("order-1")) } returns order
        every { clientRepository.findById(any()) } returns null

        val response = orderService.getById("order-1")

        assertEquals("order-1", response.id)
        assertEquals(null, response.customerPhone)
    }

    @Test
    fun `getById should throw when not found`() {
        every { orderRepository.findById(any()) } returns null

        assertThrows<BusinessException> {
            orderService.getById("non-existent")
        }
    }

    @Test
    fun `list should return filtered orders`() {
        val filter = OrderFilter(
            status = OrderStatus.PENDING
        )
        val emptyPage = PageResult<Order>(
            content = emptyList(),
            totalCount = 0,
            page = 0,
            size = 20
        )
        every { orderRepository.findByFiltersPaginated(any(), any()) } returns emptyPage

        val result = orderService.list(status = OrderStatus.PENDING)

        assertTrue(result.content.isEmpty())
        verify { orderRepository.findByFiltersPaginated(any(), any()) }
    }

    @Test
    fun `patchStatus should update status`() {
        val order = Order(
            id = OrderId("order-1"),
            customerId = "cust-1",
            customerName = "Juan",
            title = "Torta",
            description = null,
            deliveryAt = OffsetDateTime.now().plusDays(1),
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
        every { orderRepository.findById(OrderId("order-1")) } returns order
        every { orderRepository.save(any()) } answers { firstArg() }

        val response = orderService.patchStatus("order-1", PatchOrderStatusRequest(OrderStatus.IN_PROGRESS))

        assertEquals(OrderStatus.IN_PROGRESS, response.status)
        assertEquals("+5491112345678", response.customerPhone)
    }

    @Test
    fun `cancel should soft delete as CANCELLED`() {
        val order = Order(
            id = OrderId("order-1"),
            customerId = "cust-1",
            customerName = "Juan",
            title = "Torta",
            description = null,
            deliveryAt = OffsetDateTime.now().plusDays(1),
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
        every { orderRepository.findById(OrderId("order-1")) } returns order
        every { orderRepository.save(any()) } answers { firstArg() }

        val response = orderService.cancel("order-1")

        assertEquals(OrderStatus.CANCELLED, response.status)
        assertEquals("+5491112345678", response.customerPhone)
    }

    @Test
    fun `cancel should throw when already cancelled`() {
        val order = Order(
            id = OrderId("order-1"),
            customerId = "cust-1",
            customerName = "Juan",
            title = "Torta",
            description = null,
            deliveryAt = OffsetDateTime.now().plusDays(1),
            deliveryType = DeliveryType.NO_DELIVERY,
            deliveryAddress = null,
            totalAmount = BigDecimal("100.00"),
            depositAmount = BigDecimal("0.00"),
            paymentStatus = PaymentStatus.UNPAID,
            status = OrderStatus.CANCELLED,
            productionReminder = false,
            createdAt = OffsetDateTime.now(),
            updatedAt = OffsetDateTime.now()
        )
        every { orderRepository.findById(OrderId("order-1")) } returns order

        assertThrows<BusinessException> {
            orderService.cancel("order-1")
        }
    }

    @Test
    fun `hardDelete should permanently delete order`() {
        val order = Order(
            id = OrderId("order-1"),
            customerId = "cust-1",
            customerName = "Juan",
            title = "Torta",
            description = null,
            deliveryAt = OffsetDateTime.now().plusDays(1),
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
        every { orderRepository.findById(OrderId("order-1")) } returns order
        every { orderRepository.deleteById(OrderId("order-1")) } returns true

        orderService.hardDelete("order-1")

        verify { orderRepository.deleteById(OrderId("order-1")) }
    }

    @Test
    fun `update should throw when order is cancelled`() {
        val order = Order(
            id = OrderId("order-1"),
            customerId = "cust-1",
            customerName = "Juan",
            title = "Torta",
            description = null,
            deliveryAt = OffsetDateTime.now().plusDays(1),
            deliveryType = DeliveryType.NO_DELIVERY,
            deliveryAddress = null,
            totalAmount = BigDecimal("100.00"),
            depositAmount = BigDecimal("0.00"),
            paymentStatus = PaymentStatus.UNPAID,
            status = OrderStatus.CANCELLED,
            productionReminder = false,
            createdAt = OffsetDateTime.now(),
            updatedAt = OffsetDateTime.now()
        )
        every { orderRepository.findById(OrderId("order-1")) } returns order

        val request = UpdateOrderRequest(
            customerName = "Juan",
            title = "Torta",
            deliveryAt = OffsetDateTime.now().plusDays(1)
        )

        assertThrows<BusinessException> {
            orderService.update("order-1", request)
        }
    }
}
