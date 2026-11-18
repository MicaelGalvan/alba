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
            val deliveryLabel = order.deliveryType.label

            val paymentLabel = when (order.paymentStatus) {
                PaymentStatus.DEPOSIT_PAID -> order.paymentStatus.label.replace("${0}", "\$${order.balanceAmount}")
                else -> order.paymentStatus.label
            }

            // Trim title to avoid overflowing calendar cells
            val title = "[$deliveryLabel] ${order.title.trim()} - ${order.customerName.trim()} ($paymentLabel)".take(80)

            val color = order.status.color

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
