package com.orders.alba.app.orders.domain

enum class DeliveryType(val label: String, val descriptionLabel: String) {
    NO_DELIVERY("SIN ENVÍO", "Sin envío"),
    WITH_DELIVERY("CON ENVÍO", "Con envío")
}
