package com.orders.alba.app.calendars.application.service

import com.orders.alba.app.calendars.domain.LinkedCalendarRepository
import com.orders.alba.app.calendars.infrastructure.config.GoogleCalendarClient
import com.orders.alba.app.orders.domain.*
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.format.DateTimeFormatter

@Service
class CalendarSyncService(
    private val linkedCalendarRepository: LinkedCalendarRepository,
    private val calendarLinkService: CalendarLinkService,
    private val googleCalendarClient: GoogleCalendarClient
) {

    private val log = LoggerFactory.getLogger(CalendarSyncService::class.java)

    fun syncOrder(order: Order) {
        val allCalendars = linkedCalendarRepository.findAll()
        if (allCalendars.isEmpty()) {
            log.debug("No linked calendars found, skipping sync for order {}", order.id.value)
            return
        }

        val summary = buildSummary(order)
        val description = buildDescription(order)
        val colorId = statusToColorId(order.status)
        val startDateTime = order.deliveryAt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val endDateTime = order.deliveryAt.plusHours(1).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

        val event = googleCalendarClient.buildOrderEvent(
            orderId = order.id.value,
            summary = summary,
            description = description,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            colorId = colorId
        )

        for (calendar in allCalendars) {
            try {
                val accessToken = calendarLinkService.getDecryptedAccessToken(calendar.id)
                
                // Check if event already exists for this order
                val existingEvents = googleCalendarClient.listEventsByOrderId(
                    calendar.calendarId, accessToken, order.id.value
                )

                if (existingEvents.isNotEmpty()) {
                    // Update existing event
                    val existingEvent = existingEvents[0]
                    googleCalendarClient.updateEvent(
                        calendar.calendarId, accessToken, existingEvent.id!!, event
                    )
                    log.info("Updated calendar event for order {} in calendar {}", 
                        order.id.value, calendar.calendarId)
                } else {
                    // Create new event
                    googleCalendarClient.createEvent(
                        calendar.calendarId, accessToken, event
                    )
                    log.info("Created calendar event for order {} in calendar {}", 
                        order.id.value, calendar.calendarId)
                }
            } catch (e: Exception) {
                log.error("Failed to sync order {} to calendar {}: {}", 
                    order.id.value, calendar.calendarId, e.message, e)
                // Don't fail the order operation if calendar sync fails
            }
        }
    }

    fun deleteOrderEvents(orderId: String) {
        val allCalendars = linkedCalendarRepository.findAll()
        if (allCalendars.isEmpty()) {
            log.debug("No linked calendars found, skipping delete for order $orderId")
            return
        }

        for (calendar in allCalendars) {
            try {
                val accessToken = calendarLinkService.getDecryptedAccessToken(calendar.id)
                val events = googleCalendarClient.listEventsByOrderId(
                    calendar.calendarId, accessToken, orderId
                )

                for (event in events) {
                    googleCalendarClient.deleteEvent(
                        calendar.calendarId, accessToken, event.id!!
                    )
                    log.info("Deleted calendar event for order {} in calendar {}", 
                        orderId, calendar.calendarId)
                }
            } catch (e: Exception) {
                log.error("Failed to delete order {} from calendar {}: {}", 
                    orderId, calendar.calendarId, e.message, e)
            }
        }
    }

    private fun buildSummary(order: Order): String {
        val deliveryLabel = when (order.deliveryType) {
            DeliveryType.WITH_DELIVERY -> "CON ENVÍO"
            DeliveryType.NO_DELIVERY -> "SIN ENVÍO"
        }
        val paymentLabel = when (order.paymentStatus) {
            PaymentStatus.PAID -> "Pagado"
            PaymentStatus.DEPOSIT_PAID -> "Resta \$$${order.balanceAmount}"
            PaymentStatus.UNPAID -> "Sin seña"
        }
        return "[$deliveryLabel] ${order.title} - ${order.customerName} ($paymentLabel)"
    }

    private fun buildDescription(order: Order): String {
        val lines = mutableListOf(
            "Pedido: ${order.title}",
            "Cliente: ${order.customerName}",
            "Entrega: ${order.deliveryAt}",
            "Tipo: ${if (order.deliveryType == DeliveryType.WITH_DELIVERY) "Con envío" else "Sin envío"}",
            "Total: \$${order.totalAmount}",
            "Depósito: \$${order.depositAmount}",
            "Saldo: \$${order.balanceAmount}",
            "Estado: ${order.status.name}"
        )
        order.description?.let { lines.add("Descripción: $it") }
        order.deliveryAddress?.let { lines.add("Dirección: $it") }
        return lines.joinToString("\n")
    }

    private fun statusToColorId(status: OrderStatus): String {
        return when (status) {
            OrderStatus.PENDING -> "1"    // Gray
            OrderStatus.IN_PROGRESS -> "2"  // Red
            OrderStatus.READY -> "3"        // Green
            OrderStatus.DELIVERED -> "4"    // Blue
            OrderStatus.CANCELLED -> "9"    // Tan
        }
    }
}
