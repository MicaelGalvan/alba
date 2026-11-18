package com.orders.alba.app.clients.domain

import java.time.OffsetDateTime
import java.util.UUID

data class ClientId(val value: String) {
    override fun toString(): String = value
    companion object {
        fun generate() = ClientId(java.util.UUID.randomUUID().toString())
    }
}
