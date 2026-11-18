package com.orders.alba.app.clients.application.dto

import java.time.OffsetDateTime

data class ClientResponse(
    val id: String,
    val name: String,
    val phone: String?,
    val defaultAddress: String?,
    val createdAt: OffsetDateTime
)
