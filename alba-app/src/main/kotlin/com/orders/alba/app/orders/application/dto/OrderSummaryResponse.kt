package com.orders.alba.app.orders.application.dto

import java.math.BigDecimal

data class OrderSummaryResponse(
    val pendingCount: Int,
    val totalBilled: BigDecimal,
    val pendingBalance: BigDecimal,
    val totalCount: Int,
    val period: PeriodInfo
) {
    data class PeriodInfo(
        val from: String?,
        val to: String?
    )
}
