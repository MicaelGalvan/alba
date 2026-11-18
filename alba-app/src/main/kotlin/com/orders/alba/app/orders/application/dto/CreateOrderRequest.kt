package com.orders.alba.app.orders.application.dto

import com.orders.alba.app.orders.domain.DeliveryType
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.OffsetDateTime

data class CreateOrderRequest(
    val customerId: String? = null,

    @field:NotBlank(message = "Customer name is required")
    @field:Size(max = 255)
    val customerName: String,

    @field:NotBlank(message = "Title is required")
    @field:Size(max = 255)
    val title: String,

    val description: String? = null,

    @field:NotNull(message = "Delivery date is required")
    val deliveryAt: OffsetDateTime,

    val deliveryType: DeliveryType = DeliveryType.NO_DELIVERY,

    val deliveryAddress: String? = null,

    @field:DecimalMin(value = "0.0", message = "Total amount must be non-negative")
    val totalAmount: BigDecimal = BigDecimal.ZERO,

    @field:DecimalMin(value = "0.0", message = "Deposit amount must be non-negative")
    val depositAmount: BigDecimal = BigDecimal.ZERO,

    val productionReminder: Boolean? = null
)
