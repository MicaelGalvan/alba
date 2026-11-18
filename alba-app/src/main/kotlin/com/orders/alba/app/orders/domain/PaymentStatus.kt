package com.orders.alba.app.orders.domain

enum class PaymentStatus(val label: String) {
    UNPAID("Sin seña"),
    DEPOSIT_PAID("Resta ${0}"),
    PAID("Pagado")
}
