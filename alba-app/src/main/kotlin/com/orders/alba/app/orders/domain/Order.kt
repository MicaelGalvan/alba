package com.orders.alba.app.orders.domain

import java.math.BigDecimal
import java.time.OffsetDateTime

data class Order(
    val id: OrderId,
    val customerId: String,
    val customerName: String,
    val title: String,
    val description: String?,
    val deliveryAt: OffsetDateTime,
    val deliveryType: DeliveryType,
    val deliveryAddress: String?,
    val totalAmount: BigDecimal,
    val depositAmount: BigDecimal,
    val paymentStatus: PaymentStatus,
    val status: OrderStatus,
    val productionReminder: Boolean,
    val createdAt: OffsetDateTime,
    val updatedAt: OffsetDateTime
) {
    val balanceAmount: BigDecimal
        get() = totalAmount.subtract(depositAmount)
}
