package com.orders.alba.app.orders.domain

import java.math.BigDecimal

enum class PaymentStatus(val label: String) {
    UNPAID("Sin seña"),
    DEPOSIT_PAID("Señado"),
    PAID("Pagado");

    fun labelWithBalance(balance: BigDecimal): String = when (this) {
        DEPOSIT_PAID -> "Resta \$$balance"
        else -> label
    }
}
