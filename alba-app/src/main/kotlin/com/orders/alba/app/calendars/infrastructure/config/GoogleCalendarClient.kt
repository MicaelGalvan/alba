package com.orders.alba.app.calendars.infrastructure.config

import com.google.api.client.auth.oauth2.BearerToken
import com.google.api.client.auth.oauth2.Credential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.client.util.DateTime
import com.google.api.services.calendar.Calendar
import com.google.api.services.calendar.model.Event
import com.orders.alba.app.calendars.domain.CalendarSyncException
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate
import java.util.Collections

@Component
class GoogleCalendarClient(
    private val config: GoogleCalendarConfig
) {

    private val httpTransport = NetHttpTransport()
    private val jsonFactory = GsonFactory()
    private val restTemplate = RestTemplate()

    private val scopes = listOf("https://www.googleapis.com/auth/calendar")

    fun getAuthorizationUrl(): String {
        val state = java.util.UUID.randomUUID().toString()
        return "https://accounts.google.com/o/oauth2/v2/auth" +
            "?response_type=code" +
            "&client_id=${config.clientId}" +
            "&redirect_uri=${java.net.URLEncoder.encode(config.redirectUri, Charsets.UTF_8)}" +
            "&scope=${java.net.URLEncoder.encode(scopes.joinToString(" "), Charsets.UTF_8)}" +
            "&access_type=offline" +
            "&prompt=consent" +
            "&state=$state"
    }

    data class OAuthTokenResponse(
        val accessToken: String,
        val expiresIn: Long,
        val refreshToken: String?,
        val tokenType: String,
        val scope: String
    )

    fun exchangeCodeForTokens(code: String): OAuthTokenResponse {
        val headers = HttpHeaders().apply {
            contentType = MediaType.APPLICATION_FORM_URLENCODED
        }
        val body = "code=$code" +
            "&client_id=${config.clientId}" +
            "&client_secret=${config.clientSecret}" +
            "&redirect_uri=${config.redirectUri}" +
            "&grant_type=authorization_code"
        val entity = HttpEntity<String>(body, headers)

        return restTemplate.exchange(
            "https://oauth2.googleapis.com/token",
            HttpMethod.POST,
            entity,
            OAuthTokenResponse::class.java
        ).body ?: throw CalendarSyncException("Failed to exchange code for tokens")
    }

    fun refreshToken(refreshTokenValue: String): OAuthTokenResponse {
        val headers = HttpHeaders().apply {
            contentType = MediaType.APPLICATION_FORM_URLENCODED
        }
        val body = "refresh_token=$refreshTokenValue" +
            "&client_id=${config.clientId}" +
            "&client_secret=${config.clientSecret}" +
            "&grant_type=refresh_token"
        val entity = HttpEntity<String>(body, headers)

        return restTemplate.exchange(
            "https://oauth2.googleapis.com/token",
            HttpMethod.POST,
            entity,
            OAuthTokenResponse::class.java
        ).body ?: throw CalendarSyncException("Failed to refresh token")
    }

    fun createEvent(calendarId: String, accessToken: String, event: Event): Event {
        val service = buildCalendarService(accessToken)
        return try {
            service.events().insert(calendarId, event).execute()
        } catch (e: Exception) {
            throw CalendarSyncException("Failed to create calendar event: ${e.message}", e)
        }
    }

    fun updateEvent(calendarId: String, accessToken: String, eventId: String, event: Event): Event {
        val service = buildCalendarService(accessToken)
        return try {
            service.events().update(calendarId, eventId, event).execute()
        } catch (e: Exception) {
            throw CalendarSyncException("Failed to update calendar event: ${e.message}", e)
        }
    }

    fun deleteEvent(calendarId: String, accessToken: String, eventId: String) {
        val service = buildCalendarService(accessToken)
        try {
            service.events().delete(calendarId, eventId).execute()
        } catch (e: Exception) {
            throw CalendarSyncException("Failed to delete calendar event: ${e.message}", e)
        }
    }

    fun listEventsByOrderId(calendarId: String, accessToken: String, orderId: String): List<Event> {
        val service = buildCalendarService(accessToken)
        val events = mutableListOf<Event>()
        var pageToken: String? = null
        do {
            val result = service.events()
                .list(calendarId)
                .setPageToken(pageToken)
                .setMaxResults(100)
                .execute()
            result.items?.forEach { event ->
                val privateProps = event.extendedProperties?.getPrivate()
                privateProps?.forEach { (key, value) ->
                    if (key == "order_id" && value == orderId) {
                        events.add(event)
                    }
                }
            }
            pageToken = result.nextPageToken
        } while (pageToken != null)
        return events
    }

    private fun buildCalendarService(accessToken: String): Calendar {
        val credential = Credential(BearerToken.authorizationHeaderAccessMethod()).apply {
            this.accessToken = accessToken
        }
        return Calendar.Builder(httpTransport, jsonFactory, credential)
            .setApplicationName("Alba-Pasteleria")
            .build()
    }

    fun buildOrderEvent(
        orderId: String,
        summary: String,
        description: String?,
        startDateTime: String,
        endDateTime: String,
        colorId: String
    ): Event {
        return Event()
            .setSummary(summary)
            .setDescription(description)
            .setStart(com.google.api.services.calendar.model.EventDateTime().setDateTime(DateTime(startDateTime)))
            .setEnd(com.google.api.services.calendar.model.EventDateTime().setDateTime(DateTime(endDateTime)))
            .setColorId(colorId)
            .setExtendedProperties(
                Event.ExtendedProperties().setPrivate(
                    Collections.singletonMap("order_id", orderId)
                )
            )
    }
}
