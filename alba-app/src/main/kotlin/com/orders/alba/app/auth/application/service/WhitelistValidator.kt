package com.orders.alba.app.auth.application.service

import com.orders.alba.app.auth.domain.AllowedUserRepository
import org.springframework.stereotype.Service

@Service
class WhitelistValidator(
    private val allowedUserRepository: AllowedUserRepository
) {

    fun isAllowed(email: String): Boolean {
        val normalizedEmail = email.lowercase()
        // If no users are configured in the whitelist, allow everyone
        val totalUsers = allowedUserRepository.count()?.toInt() ?: 0
        if (totalUsers == 0) {
            return true
        }
        return allowedUserRepository.existsByEmail(normalizedEmail)
    }
}
