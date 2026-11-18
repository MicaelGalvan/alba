package com.orders.alba.app.calendars.application.service

import com.google.api.services.calendar.model.Event
import com.orders.alba.app.calendars.domain.LinkedCalendar
import com.orders.alba.app.calendars.domain.LinkedCalendarId
import com.orders.alba.app.calendars.domain.LinkedCalendarRepository
import com.orders.alba.app.calendars.infrastructure.config.GoogleCalendarClient
import com.orders.alba.app.orders.domain.*
import io.mockk.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID

class CalendarSyncServiceTest {

    private val linkedCalendarRepository: LinkedCalendarRepository = mockk()
    private val tokenDecryptionService: TokenDecryptionService = mockk()
    private val googleCalendarClient: GoogleCalendarClient = mockk()
    private lateinit var service: CalendarSyncService

    @BeforeEach
    fun setup() {
        service = CalendarSyncService(linkedCalendarRepository, tokenDecryptionService, googleCalendarClient)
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

    private fun createCalendar(
        id: String = UUID.randomUUID().toString(),
        userId: String = "test@alba.local",
        calendarId: String = "primary"
    ) = LinkedCalendar(
        id = LinkedCalendarId(id),
        userId = userId,
        calendarId = calendarId,
        calendarName = "Google Calendar",
        accessToken = "encrypted-access",
        refreshToken = "encrypted-refresh",
        expiresAt = OffsetDateTime.now().plusHours(1),
        createdAt = OffsetDateTime.now()
    )

    @Test
    fun `syncOrder does nothing when no calendars linked`() {
        every { linkedCalendarRepository.findAll() } returns emptyList()
        val order = createOrder()

        service.syncOrder(order)

        verify(exactly = 0) { googleCalendarClient.createEvent(any(), any(), any()) }
    }

    @Test
    fun `syncOrder creates event for each linked calendar`() {
        val calendar = createCalendar()
        every { linkedCalendarRepository.findAll() } returns listOf(calendar)
        every { tokenDecryptionService.getDecryptedAccessToken(calendar.id) } returns "access-token"
        every { googleCalendarClient.listEventsByOrderId(any(), any(), any()) } returns emptyList()
        every { googleCalendarClient.buildOrderEvent(any(), any(), any(), any(), any(), any()) } returns Event()
        every { googleCalendarClient.createEvent(any(), any(), any()) } returns Event()

        val order = createOrder()
        service.syncOrder(order)

        verify { googleCalendarClient.createEvent(any(), any(), any()) }
    }

    @Test
    fun `syncOrder updates existing event when order already synced`() {
        val calendar = createCalendar()
        val existingEvent = Event().setId("event-1")
        every { linkedCalendarRepository.findAll() } returns listOf(calendar)
        every { tokenDecryptionService.getDecryptedAccessToken(calendar.id) } returns "access-token"
        every { googleCalendarClient.listEventsByOrderId(any(), any(), any()) } returns listOf(existingEvent)
        every { googleCalendarClient.buildOrderEvent(any(), any(), any(), any(), any(), any()) } returns Event()
        every { googleCalendarClient.updateEvent(any(), any(), any(), any()) } returns Event()

        val order = createOrder()
        service.syncOrder(order)

        verify { googleCalendarClient.updateEvent(any(), any(), "event-1", any()) }
        verify(exactly = 0) { googleCalendarClient.createEvent(any(), any(), any()) }
    }

    @Test
    fun `syncOrder handles calendar API failure gracefully`() {
        val calendar = createCalendar()
        every { linkedCalendarRepository.findAll() } returns listOf(calendar)
        every { tokenDecryptionService.getDecryptedAccessToken(calendar.id) } returns "access-token"
        every { googleCalendarClient.listEventsByOrderId(any(), any(), any()) } throws RuntimeException("API error")
        every { googleCalendarClient.buildOrderEvent(any(), any(), any(), any(), any(), any()) } returns Event()

        val order = createOrder()

        // Should not throw - errors are caught and logged
        assertDoesNotThrow { service.syncOrder(order) }
    }

    @Test
    fun `deleteOrderEvents does nothing when no calendars linked`() {
        every { linkedCalendarRepository.findAll() } returns emptyList()

        service.deleteOrderEvents("order-1")

        verify(exactly = 0) { googleCalendarClient.deleteEvent(any(), any(), any()) }
    }

    @Test
    fun `deleteOrderEvents deletes events for matching order`() {
        val calendar = createCalendar()
        val existingEvent = Event().setId("event-1")
        every { linkedCalendarRepository.findAll() } returns listOf(calendar)
        every { tokenDecryptionService.getDecryptedAccessToken(calendar.id) } returns "access-token"
        every { googleCalendarClient.listEventsByOrderId(any(), any(), "order-1") } returns listOf(existingEvent)
        every { googleCalendarClient.deleteEvent(any(), any(), any()) } just runs

        service.deleteOrderEvents("order-1")

        verify { googleCalendarClient.deleteEvent(any(), any(), "event-1") }
    }

    @Test
    fun `deleteOrderEvents handles calendar API failure gracefully`() {
        val calendar = createCalendar()
        every { linkedCalendarRepository.findAll() } returns listOf(calendar)
        every { tokenDecryptionService.getDecryptedAccessToken(calendar.id) } returns "access-token"
        every { googleCalendarClient.listEventsByOrderId(any(), any(), any()) } throws RuntimeException("API error")

        assertDoesNotThrow { service.deleteOrderEvents("order-1") }
    }
}
