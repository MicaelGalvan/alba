package com.orders.alba.app.orders.domain

import java.util.UUID

data class OrderId(val value: String) {
    override fun toString(): String = value
    companion object {
        fun generate() = OrderId(java.util.UUID.randomUUID().toString())
    }
}
