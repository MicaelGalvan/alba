package com.orders.alba.app.calendars.infrastructure.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestTemplate

@Configuration
class GoogleCalendarConfig(
    @Value("\${alba.google-calendar.client-id}") val clientId: String,
    @Value("\${alba.google-calendar.client-secret}") val clientSecret: String,
    @Value("\${alba.google-calendar.redirect-uri}") val redirectUri: String
) {

    val calendarScopes = listOf("https://www.googleapis.com/auth/calendar")

    val authorizationUrl: String
        get() {
            val state = java.util.UUID.randomUUID().toString()
            return "https://accounts.google.com/o/oauth2/v2/auth" +
                "?response_type=code" +
                "&client_id=$clientId" +
                "&redirect_uri=${java.net.URLEncoder.encode(redirectUri, Charsets.UTF_8)}" +
                "&scope=${java.net.URLEncoder.encode(calendarScopes.joinToString(" "), Charsets.UTF_8)}" +
                "&access_type=offline" +
                "&prompt=consent" +
                "&state=$state"
        }
}
