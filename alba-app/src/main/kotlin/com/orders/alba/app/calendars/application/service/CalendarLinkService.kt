package com.orders.alba.app.calendars.application.service

import com.orders.alba.app.calendars.application.dto.LinkedCalendarResponse
import com.orders.alba.app.calendars.domain.LinkedCalendar
import com.orders.alba.app.calendars.domain.LinkedCalendarId
import com.orders.alba.app.calendars.domain.LinkedCalendarRepository
import com.orders.alba.app.calendars.infrastructure.config.GoogleCalendarClient
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Service
class CalendarLinkService(
    private val repository: LinkedCalendarRepository,
    private val encryptionService: TokenEncryptionService,
    private val googleCalendarClient: GoogleCalendarClient
) {

    private val log = LoggerFactory.getLogger(CalendarLinkService::class.java)

    // In-memory state store for OAuth2 CSRF protection
    // Key: state, Value: userId who initiated the flow
    private val pendingStates = ConcurrentHashMap<String, String>()

    fun getAuthorizationUrl(userId: String): Pair<String, String> {
        val state = UUID.randomUUID().toString()
        pendingStates[state] = userId
        val authUrl = googleCalendarClient.getAuthorizationUrl()
        return Pair(authUrl, state)
    }

    fun validateState(state: String?, userId: String): Boolean {
        if (state.isNullOrBlank()) {
            return false
        }
        val initiator = pendingStates.remove(state)
        if (initiator == null) {
            log.warn("Invalid or expired OAuth2 state parameter")
            return false
        }
        if (initiator != userId) {
            log.warn("State parameter mismatch: expected user $initiator, got $userId")
            return false
        }
        return true
    }

    fun handleCallback(code: String, userId: String): LinkedCalendarResponse {
        val tokenResponse = googleCalendarClient.exchangeCodeForTokens(code)
        
        // Get the primary calendar info
        val calendarId = "primary"
        val calendarName = "Google Calendar ($userId)"

        val encryptedAccessToken = encryptionService.encrypt(tokenResponse.accessToken)
        val encryptedRefreshToken = tokenResponse.refreshToken?.let { 
            encryptionService.encrypt(it) 
        } ?: ""

        val expiresAt = OffsetDateTime.now().plusSeconds(tokenResponse.expiresIn)

        val calendar = LinkedCalendar(
            id = LinkedCalendarId(UUID.randomUUID().toString()),
            userId = userId,
            calendarId = calendarId,
            calendarName = calendarName,
            accessToken = encryptedAccessToken,
            refreshToken = encryptedRefreshToken,
            expiresAt = expiresAt,
            createdAt = OffsetDateTime.now()
        )

        val saved = repository.save(calendar)
        log.info("Linked calendar {} for user {}", saved.id.value, userId)
        return toResponse(saved)
    }

    fun listCalendars(userId: String): List<LinkedCalendarResponse> {
        return repository.findByUserId(userId).map { toResponse(it) }
    }

    fun unlinkCalendar(id: LinkedCalendarId, userId: String) {
        val calendar = repository.findById(id)
            ?: throw IllegalArgumentException("Calendar not found: $id")
        if (calendar.userId != userId) {
            throw IllegalArgumentException("Calendar does not belong to user")
        }
        repository.deleteById(id)
        log.info("Unlinked calendar {} for user {}", id.value, userId)
    }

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

    fun updateAccessToken(id: LinkedCalendarId, newAccessToken: String, newRefreshToken: String?, expiresAt: OffsetDateTime) {
        val calendar = repository.findById(id)
            ?: throw IllegalArgumentException("Calendar not found: $id")
        val encryptedAccessToken = encryptionService.encrypt(newAccessToken)
        val encryptedRefreshToken = newRefreshToken?.let { 
            encryptionService.encrypt(it) 
        } ?: calendar.refreshToken

        val updated = calendar.copy(
            accessToken = encryptedAccessToken,
            refreshToken = encryptedRefreshToken,
            expiresAt = expiresAt
        )
        repository.save(updated)
    }

    private fun toResponse(calendar: LinkedCalendar): LinkedCalendarResponse {
        return LinkedCalendarResponse(
            id = calendar.id.value,
            calendarId = calendar.calendarId,
            calendarName = calendar.calendarName,
            userId = calendar.userId,
            createdAt = calendar.createdAt
        )
    }
}
