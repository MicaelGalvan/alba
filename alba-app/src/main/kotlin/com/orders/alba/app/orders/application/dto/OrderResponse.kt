package com.orders.alba.app.orders.application.dto

import com.orders.alba.app.orders.domain.DeliveryType
import com.orders.alba.app.orders.domain.OrderStatus
import com.orders.alba.app.orders.domain.PaymentStatus
import java.math.BigDecimal
import java.time.OffsetDateTime

data class OrderResponse(
    val id: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String?,
    val title: String,
    val description: String?,
    val deliveryAt: OffsetDateTime,
    val deliveryType: DeliveryType,
    val deliveryAddress: String?,
    val totalAmount: BigDecimal,
    val depositAmount: BigDecimal,
    val balanceAmount: BigDecimal,
    val paymentStatus: PaymentStatus,
    val status: OrderStatus,
    val productionReminder: Boolean,
    val createdAt: OffsetDateTime,
    val updatedAt: OffsetDateTime
)
