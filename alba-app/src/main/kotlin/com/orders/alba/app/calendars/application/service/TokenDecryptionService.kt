package com.orders.alba.app.calendars.application.service

import com.orders.alba.app.calendars.domain.LinkedCalendarId
import com.orders.alba.app.calendars.domain.LinkedCalendarRepository
import org.springframework.stereotype.Service

/**
 * Centralized service for decrypting calendar access tokens.
 * Decouples CalendarSyncService from CalendarLinkService by providing
 * a shared token decryption capability.
 */
@Service
class TokenDecryptionService(
    private val repository: LinkedCalendarRepository,
    private val encryptionService: TokenEncryptionService
) {

    fun getDecryptedAccessToken(id: LinkedCalendarId): String {
        val calendar = repository.findById(id)
            ?: throw IllegalArgumentException("Calendar not found: $id")
        return encryptionService.decrypt(calendar.accessToken)
    }

    fun getDecryptedRefreshToken(id: LinkedCalendarId): String {
        val calendar = repository.findById(id)
            ?: throw IllegalArgumentException("Calendar not found: $id")
        return encryptionService.decrypt(calendar.refreshToken)
    }
}
