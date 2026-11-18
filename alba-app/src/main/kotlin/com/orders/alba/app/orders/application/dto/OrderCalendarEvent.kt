package com.orders.alba.app.orders.application.dto

data class OrderCalendarEvent(
    val id: String,
    val title: String,
    val start: String,
    val end: String,
    val backgroundColor: String,
    val extendedProps: ExtendedProps
) {
    data class ExtendedProps(
        val status: String,
        val deliveryType: String
    )
}
