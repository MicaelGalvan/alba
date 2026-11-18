package com.orders.alba.app.orders.application.dto

import com.orders.alba.app.orders.domain.OrderStatus
import jakarta.validation.constraints.NotNull

data class PatchOrderStatusRequest(
    @field:NotNull(message = "Status is required")
    val status: OrderStatus
)
