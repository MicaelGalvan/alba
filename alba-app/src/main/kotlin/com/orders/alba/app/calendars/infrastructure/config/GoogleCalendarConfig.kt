package com.orders.alba.app.calendars.infrastructure.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration

@Configuration
class GoogleCalendarConfig(
    @Value("\${alba.google-calendar.client-id}") val clientId: String,
    @Value("\${alba.google-calendar.client-secret}") val clientSecret: String,
    @Value("\${alba.google-calendar.redirect-uri}") val redirectUri: String
)
