package com.orders.alba.app.auth.application.service

import com.orders.alba.app.auth.domain.AllowedUserRepository
import org.springframework.stereotype.Service

@Service
class WhitelistValidator(
    private val allowedUserRepository: AllowedUserRepository
) {

    fun isAllowed(email: String): Boolean {
        return allowedUserRepository.existsByEmail(email.lowercase())
    }
}
