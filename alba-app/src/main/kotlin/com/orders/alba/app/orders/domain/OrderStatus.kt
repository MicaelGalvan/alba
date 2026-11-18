package com.orders.alba.app.orders.domain

enum class OrderStatus(val color: String, val googleColorId: String) {
    PENDING("#9ca3af", "1"),
    IN_PROGRESS("#3b82f6", "2"),
    READY("#22c55e", "3"),
    DELIVERED("#15803d", "4"),
    CANCELLED("#ef4444", "9")
}
