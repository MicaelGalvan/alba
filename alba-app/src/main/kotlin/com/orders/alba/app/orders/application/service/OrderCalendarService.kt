package com.orders.alba.app.orders.application.service

import com.orders.alba.app.orders.application.dto.OrderCalendarEvent
import com.orders.alba.app.orders.domain.*
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

@Service
class OrderCalendarService(
    private val orderRepository: OrderRepository
) {

    fun getCalendarEvents(
        from: OffsetDateTime? = null,
        to: OffsetDateTime? = null,
        status: OrderStatus? = null
    ): List<OrderCalendarEvent> {
        val orders = orderRepository.findByFilters(
            OrderFilter(from = from, to = to, status = status)
        )

        return orders.map { order ->
            val deliveryLabel = when (order.deliveryType) {
                DeliveryType.WITH_DELIVERY -> "CON ENVÍO"
                DeliveryType.NO_DELIVERY -> "SIN ENVÍO"
            }

            val paymentLabel = when (order.paymentStatus) {
                PaymentStatus.PAID -> "Pagado"
                PaymentStatus.DEPOSIT_PAID -> "Resta \$$${order.balanceAmount}"
                PaymentStatus.UNPAID -> "Sin señar"
            }

            // Trim title to avoid overflowing calendar cells
            val title = "[$deliveryLabel] ${order.title.trim()} - ${order.customerName.trim()} ($paymentLabel)".take(80)

            val color = when (order.status) {
                OrderStatus.PENDING -> "#9ca3af"
                OrderStatus.IN_PROGRESS -> "#3b82f6"
                OrderStatus.READY -> "#22c55e"
                OrderStatus.DELIVERED -> "#15803d"
                OrderStatus.CANCELLED -> "#ef4444"
            }

            val formatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME
            val end = order.deliveryAt.plusHours(1)

            OrderCalendarEvent(
                id = order.id.value,
                title = title,
                start = order.deliveryAt.format(formatter),
                end = end.format(formatter),
                backgroundColor = color,
                extendedProps = OrderCalendarEvent.ExtendedProps(
                    status = order.status.name,
                    deliveryType = order.deliveryType.name
                )
            )
        }
    }
}
