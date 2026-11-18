package com.orders.alba.app.orders.domain

import java.time.OffsetDateTime

data class OrderFilter(
    val from: OffsetDateTime? = null,
    val to: OffsetDateTime? = null,
    val status: OrderStatus? = null,
    val paymentStatus: PaymentStatus? = null,
    val query: String? = null
)

data class PageRequest(val page: Int, val size: Int)

data class PageResult<T>(
    val content: List<T>,
    val totalCount: Long,
    val page: Int,
    val size: Int
) {
    val totalPages: Int
        get() = if (size > 0) ((totalCount + size - 1) / size).toInt() else 1
}

interface OrderRepository {
    fun findById(id: OrderId): Order?
    fun findAll(): List<Order>
    fun findByFilters(filter: OrderFilter): List<Order>
    fun findByFiltersPaginated(filter: OrderFilter, pageRequest: PageRequest): PageResult<Order>
    fun findByDateRange(from: OffsetDateTime, to: OffsetDateTime): List<Order>
    fun findByCustomerId(customerId: String): List<Order>
    fun save(order: Order): Order
    fun deleteById(id: OrderId): Boolean
}
