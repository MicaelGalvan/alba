package com.orders.alba.app.clients.domain

import java.time.OffsetDateTime

data class Client(
    val id: ClientId,
    val name: String,
    val phone: String?,
    val defaultAddress: String?,
    val createdAt: OffsetDateTime
)
