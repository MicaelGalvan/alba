package com.orders.alba.app.clients.application.dto

import com.orders.alba.app.orders.domain.DeliveryType
import com.orders.alba.app.orders.domain.OrderStatus
import com.orders.alba.app.orders.domain.PaymentStatus
import java.math.BigDecimal
import java.time.OffsetDateTime

data class ClientPurchaseHistoryResponse(
    val clientId: String,
    val clientName: String,
    val clientPhone: String?,
    val recentOrders: List<OrderHistoryItem>,
    val totalOrders: Int,
    val favoriteProducts: List<String>
)

data class OrderHistoryItem(
    val id: String,
    val title: String,
    val description: String?,
    val deliveryAt: OffsetDateTime,
    val deliveryType: DeliveryType,
    val totalAmount: BigDecimal,
    val status: OrderStatus,
    val paymentStatus: PaymentStatus
)
