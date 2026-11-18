package com.orders.alba.app.auth.domain

import java.util.UUID

interface AllowedUserRepository {
    fun findByEmail(email: String): AllowedUser?
    fun existsByEmail(email: String): Boolean
    fun count(): Long?
}
