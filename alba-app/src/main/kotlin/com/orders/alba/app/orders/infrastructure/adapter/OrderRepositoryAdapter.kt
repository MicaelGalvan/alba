package com.orders.alba.app.orders.infrastructure.adapter

import com.orders.alba.app.orders.domain.Order
import com.orders.alba.app.orders.domain.OrderFilter
import com.orders.alba.app.orders.domain.OrderId
import com.orders.alba.app.orders.domain.OrderRepository
import com.orders.alba.app.orders.domain.PageRequest as DomainPageRequest
import com.orders.alba.app.orders.domain.PageResult
import com.orders.alba.app.orders.infrastructure.entity.OrderJpaEntity
import com.orders.alba.app.orders.infrastructure.repository.OrderJpaRepository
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
            statusStr = filter.status?.name,
            paymentStatusStr = filter.paymentStatus?.name,
            queryPattern = queryPattern,
            pageable = Pageable.ofSize(Int.MAX_VALUE)
        ).content.map { it.toDomain() }
    }

    override fun findByFiltersPaginated(filter: OrderFilter, pageRequest: DomainPageRequest): PageResult<Order> {
        val queryPattern = filter.query?.let { "%${it.lowercase()}%" }
        val pageable = org.springframework.data.domain.PageRequest.of(pageRequest.page, pageRequest.size)
        val page = jpaRepository.findByFilters(
            from = filter.from,
            to = filter.to,
            statusStr = filter.status?.name,
            paymentStatusStr = filter.paymentStatus?.name,
            queryPattern = queryPattern,
            pageable = pageable
        )
        return PageResult(
            content = page.content.map { it.toDomain() },
            totalCount = page.totalElements,
            page = pageRequest.page,
            size = pageRequest.size
        )
    }

    override fun findByDateRange(from: OffsetDateTime, to: OffsetDateTime): List<Order> {
        return jpaRepository.findByFilters(
            from = from,
            to = to,
            statusStr = null,
            paymentStatusStr = null,
            queryPattern = null,
            pageable = Pageable.ofSize(Int.MAX_VALUE)
        ).content.map { it.toDomain() }
    }

    override fun save(order: Order): Order {
        val uuid = UUID.fromString(order.id.value)
        val existing = jpaRepository.findById(uuid).orElse(null)
        val entity = if (existing != null) {
            // Update existing entity to preserve @version for optimistic locking
            existing.apply {
                customerId = UUID.fromString(order.customerId)
                customerName = order.customerName
                title = order.title
                description = order.description
                deliveryAt = order.deliveryAt
                deliveryType = order.deliveryType
                deliveryAddress = order.deliveryAddress
                totalAmount = order.totalAmount
                depositAmount = order.depositAmount
                paymentStatus = order.paymentStatus
                status = order.status
                productionReminder = order.productionReminder
                updatedAt = order.updatedAt
            }
        } else {
            // New entity
            OrderJpaEntity(
                id = uuid,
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
        }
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
