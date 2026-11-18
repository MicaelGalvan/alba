package com.orders.alba.app.orders.infrastructure.adapter

import com.orders.alba.app.orders.domain.Order
import com.orders.alba.app.orders.domain.OrderFilter
import com.orders.alba.app.orders.domain.OrderId
import com.orders.alba.app.orders.domain.OrderRepository
import com.orders.alba.app.orders.infrastructure.entity.OrderJpaEntity
import com.orders.alba.app.orders.infrastructure.repository.OrderJpaRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Component
import java.time.OffsetDateTime
import java.util.UUID

@Component
class OrderRepositoryAdapter(
    private val jpaRepository: OrderJpaRepository
) : OrderRepository {

    override fun findById(id: OrderId): Order? {
        return jpaRepository.findById(UUID.fromString(id.value))
            .map { it.toDomain() }
            .orElse(null)
    }

    override fun findAll(): List<Order> {
        return jpaRepository.findAll().map { it.toDomain() }
    }

    override fun findByFilters(filter: OrderFilter): List<Order> {
        val queryPattern = filter.query?.let { "%${it.lowercase()}%" }
        return jpaRepository.findByFilters(
            from = filter.from,
            to = filter.to,
            status = filter.status,
            paymentStatus = filter.paymentStatus,
            queryPattern = queryPattern,
            pageable = Pageable.ofSize(Int.MAX_VALUE)
        ).content.map { it.toDomain() }
    }

    override fun findByFiltersPaginated(filter: OrderFilter, pageable: Pageable): Page<Order> {
        val queryPattern = filter.query?.let { "%${it.lowercase()}%" }
        val page = jpaRepository.findByFilters(
            from = filter.from,
            to = filter.to,
            status = filter.status,
            paymentStatus = filter.paymentStatus,
            queryPattern = queryPattern,
            pageable = pageable
        )
        return PageImpl(
            page.content.map { it.toDomain() },
            pageable,
            page.totalElements
        )
    }

    override fun findByDateRange(from: OffsetDateTime, to: OffsetDateTime): List<Order> {
        return jpaRepository.findByFilters(
            from = from,
            to = to,
            status = null,
            paymentStatus = null,
            queryPattern = null,
            pageable = Pageable.ofSize(Int.MAX_VALUE)
        ).content.map { it.toDomain() }
    }

    override fun save(order: Order): Order {
        val entity = OrderJpaEntity(
            id = UUID.fromString(order.id.value),
            customerId = UUID.fromString(order.customerId),
            customerName = order.customerName,
            title = order.title,
            description = order.description,
            deliveryAt = order.deliveryAt,
            deliveryType = order.deliveryType,
            deliveryAddress = order.deliveryAddress,
            totalAmount = order.totalAmount,
            depositAmount = order.depositAmount,
            paymentStatus = order.paymentStatus,
            status = order.status,
            productionReminder = order.productionReminder,
            createdAt = order.createdAt,
            updatedAt = order.updatedAt
        )
        val saved = jpaRepository.save(entity)
        return saved.toDomain()
    }

    override fun findByCustomerId(customerId: String): List<Order> {
        return jpaRepository.findByCustomerId(UUID.fromString(customerId))
            .map { it.toDomain() }
    }

    override fun deleteById(id: OrderId): Boolean {
        val uuid = UUID.fromString(id.value)
        if (!jpaRepository.existsById(uuid)) return false
        jpaRepository.deleteById(uuid)
        return true
    }
}
