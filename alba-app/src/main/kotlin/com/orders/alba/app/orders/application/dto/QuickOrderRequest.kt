package com.orders.alba.app.orders.application.dto

import com.orders.alba.app.orders.domain.DeliveryType
import java.math.BigDecimal
import java.time.OffsetDateTime

data class QuickOrderRequest(
    val title: String? = null,

    val customerName: String? = null,

    val deliveryAt: OffsetDateTime? = null,

    val deliveryType: DeliveryType? = null,

    val deliveryAddress: String? = null,

    val totalAmount: BigDecimal? = null,

    val depositAmount: BigDecimal? = null
)
