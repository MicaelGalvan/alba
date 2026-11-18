package com.orders.alba.app.orders.application.service

import com.orders.alba.app.orders.application.dto.OrderSummaryResponse
import com.orders.alba.app.orders.domain.OrderFilter
import com.orders.alba.app.orders.domain.OrderRepository
import com.orders.alba.app.orders.domain.OrderStatus
import com.orders.alba.app.orders.domain.PaymentStatus
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.time.OffsetDateTime

@Service
class OrderMetricsService(
    private val orderRepository: OrderRepository
) {

    fun getSummary(
        from: OffsetDateTime? = null,
        to: OffsetDateTime? = null
    ): OrderSummaryResponse {
        val orders = orderRepository.findByFilters(
            OrderFilter(from = from, to = to)
        )

        val pendingCount = orders.count { it.status == OrderStatus.PENDING || it.status == OrderStatus.IN_PROGRESS || it.status == OrderStatus.READY }
        val totalBilled = orders
            .filter { it.status == OrderStatus.DELIVERED }
            .fold(BigDecimal.ZERO) { acc, order -> acc.add(order.totalAmount) }
        val pendingBalance = orders
            .filter { it.paymentStatus != PaymentStatus.PAID && it.status != OrderStatus.CANCELLED }
            .fold(BigDecimal.ZERO) { acc, order -> acc.add(order.balanceAmount) }

        return OrderSummaryResponse(
            pendingCount = pendingCount,
            totalBilled = totalBilled,
            pendingBalance = pendingBalance,
            totalCount = orders.size,
            period = OrderSummaryResponse.PeriodInfo(
                from = from?.toString(),
                to = to?.toString()
            )
        )
    }
}
