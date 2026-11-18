package com.orders.alba.app.auth.domain

import java.time.OffsetDateTime
import java.util.UUID

data class AllowedUser(
    val id: UUID,
    val email: String,
    val name: String?,
    val createdAt: OffsetDateTime
)
