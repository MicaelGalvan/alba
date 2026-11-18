package com.orders.alba.app.calendars.infrastructure.controller

import com.orders.alba.app.calendars.application.dto.LinkedCalendarResponse
import com.orders.alba.app.calendars.application.service.CalendarLinkService
import com.orders.alba.app.calendars.domain.LinkedCalendarId
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.core.user.OAuth2User
import org.springframework.web.bind.annotation.*
import java.net.URI

@RestController
@RequestMapping("/api/calendars")
class CalendarController(
    private val calendarLinkService: CalendarLinkService
) {

    @GetMapping
    fun listCalendars(): List<LinkedCalendarResponse> {
        val userId = getCurrentUserEmail()
        return calendarLinkService.listCalendars(userId)
    }

    @PostMapping("/link")
    fun linkCalendar(
        response: HttpServletResponse
    ): ResponseEntity<Map<String, String>> {
        val userId = getCurrentUserEmail()
        val (authUrl, state) = calendarLinkService.getAuthorizationUrl(userId)
        // Store state in cookie for callback validation
        val stateCookie = jakarta.servlet.http.Cookie("oauth2_state", state)
        stateCookie.isHttpOnly = true
        stateCookie.secure = !authUrl.contains("localhost")
        stateCookie.path = "/"
        stateCookie.maxAge = 600 // 10 minutes
        response.addCookie(stateCookie)
        return ResponseEntity.status(HttpStatus.FOUND)
            .location(URI.create(authUrl))
            .body(mapOf("authorizationUrl" to authUrl))
    }

    @GetMapping("/callback")
    fun callback(
        @RequestParam code: String,
        @RequestParam state: String? = null
    ): ResponseEntity<LinkedCalendarResponse> {
        val userId = getCurrentUserEmail()

        // Validate OAuth2 state parameter to prevent CSRF
        if (!calendarLinkService.validateState(state, userId)) {
            throw SecurityException("Invalid or expired OAuth2 state parameter")
        }

        val response = calendarLinkService.handleCallback(code, userId)
        return ResponseEntity.status(HttpStatus.CREATED).body(response)
    }

    @DeleteMapping("/{id}")
    fun unlinkCalendar(@PathVariable id: String) {
        val userId = getCurrentUserEmail()
        calendarLinkService.unlinkCalendar(LinkedCalendarId(id), userId)
    }

    private fun getCurrentUserEmail(): String {
        val principal = SecurityContextHolder.getContext().authentication?.principal
        return when (principal) {
            is OAuth2User -> (principal.getAttribute("email") as? String)
                ?: throw SecurityException("User email required")
            is String -> principal
            else -> throw SecurityException("User email required")
        }
    }
}
