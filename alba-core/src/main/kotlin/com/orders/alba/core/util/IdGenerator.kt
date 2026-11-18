package com.orders.alba.core.util

object IdGenerator {
    fun generateId(): String = java.util.UUID.randomUUID().toString()
}
