package com.orders.alba.app.orders.infrastructure.entity

import com.orders.alba.app.orders.domain.Order
import com.orders.alba.app.orders.domain.DeliveryType
import com.orders.alba.app.orders.domain.OrderId
import com.orders.alba.app.orders.domain.OrderStatus
import com.orders.alba.app.orders.domain.PaymentStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID

@Entity
@Table(name = "orders")
class OrderJpaEntity {
    @Id
    var id: UUID = UUID.randomUUID()

    @Column(name = "customer_id", nullable = false)
    var customerId: UUID = UUID.randomUUID()

    @Column(name = "customer_name", nullable = false, length = 255)
    var customerName: String = ""

    @Column(nullable = false, length = 255)
    var title: String = ""

    @Column(columnDefinition = "TEXT")
    var description: String? = null

    @Column(name = "delivery_at", nullable = false)
    var deliveryAt: OffsetDateTime = OffsetDateTime.now()

    @Column(name = "delivery_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    var deliveryType: DeliveryType = DeliveryType.NO_DELIVERY

    @Column(name = "delivery_address", columnDefinition = "TEXT")
    var deliveryAddress: String? = null

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    var totalAmount: BigDecimal = BigDecimal.ZERO

    @Column(name = "deposit_amount", nullable = false, precision = 12, scale = 2)
    var depositAmount: BigDecimal = BigDecimal.ZERO

    @Column(name = "payment_status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    var paymentStatus: PaymentStatus = PaymentStatus.UNPAID

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    var status: OrderStatus = OrderStatus.PENDING

    @Column(name = "production_reminder", nullable = false)
    var productionReminder: Boolean = false

    @Column(name = "created_at", nullable = false)
    var createdAt: OffsetDateTime = OffsetDateTime.now()

    @Column(name = "updated_at", nullable = false)
    var updatedAt: OffsetDateTime = OffsetDateTime.now()

    @jakarta.persistence.Version
    var version: Long = 0

    constructor()

    constructor(
        id: UUID,
        customerId: UUID,
        customerName: String,
        title: String,
        description: String?,
        deliveryAt: OffsetDateTime,
        deliveryType: DeliveryType,
        deliveryAddress: String?,
        totalAmount: BigDecimal,
        depositAmount: BigDecimal,
        paymentStatus: PaymentStatus,
        status: OrderStatus,
        productionReminder: Boolean,
        createdAt: OffsetDateTime,
        updatedAt: OffsetDateTime
    ) {
        this.id = id
        this.customerId = customerId
        this.customerName = customerName
        this.title = title
        this.description = description
        this.deliveryAt = deliveryAt
        this.deliveryType = deliveryType
        this.deliveryAddress = deliveryAddress
        this.totalAmount = totalAmount
        this.depositAmount = depositAmount
        this.paymentStatus = paymentStatus
        this.status = status
        this.productionReminder = productionReminder
        this.createdAt = createdAt
        this.updatedAt = updatedAt
    }
    fun toDomain(): Order = Order(
        id = OrderId(id.toString()),
        customerId = customerId.toString(),
        customerName = customerName,
        title = title,
        description = description,
        deliveryAt = deliveryAt,
        deliveryType = deliveryType,
        deliveryAddress = deliveryAddress,
        totalAmount = totalAmount,
        depositAmount = depositAmount,
        paymentStatus = paymentStatus,
        status = status,
        productionReminder = productionReminder,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
