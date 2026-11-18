package com.orders.alba.app.clients.application.dto

import java.math.BigDecimal

data class ClientSummaryResponse(
    val id: String,
    val name: String,
    val phone: String?,
    val orderCount: Int,
    val totalSpent: BigDecimal
)
