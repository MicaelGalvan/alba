package com.orders.alba.app.orders.application.dto

import com.orders.alba.app.orders.domain.PaymentStatus
import jakarta.validation.constraints.NotNull

data class PatchPaymentStatusRequest(
    @field:NotNull(message = "Payment status is required")
    val paymentStatus: PaymentStatus
)
