package com.orders.alba.app.orders.application.dto

data class PaginatedOrderResponse(
    val content: List<OrderResponse>,
    val totalCount: Int,
    val page: Int,
    val size: Int,
    val totalPages: Int
)
