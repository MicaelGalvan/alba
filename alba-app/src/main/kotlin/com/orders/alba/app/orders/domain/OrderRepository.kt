package com.orders.alba.app.orders.domain

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.OffsetDateTime

data class OrderFilter(
    val from: OffsetDateTime? = null,
    val to: OffsetDateTime? = null,
    val status: OrderStatus? = null,
    val paymentStatus: PaymentStatus? = null,
    val query: String? = null
)

interface OrderRepository {
    fun findById(id: OrderId): Order?
    fun findAll(): List<Order>
    fun findByFilters(filter: OrderFilter): List<Order>
    fun findByFiltersPaginated(filter: OrderFilter, pageable: Pageable): Page<Order>
    fun findByDateRange(from: OffsetDateTime, to: OffsetDateTime): List<Order>
    fun findByCustomerId(customerId: String): List<Order>
    fun save(order: Order): Order
    fun deleteById(id: OrderId): Boolean
}
