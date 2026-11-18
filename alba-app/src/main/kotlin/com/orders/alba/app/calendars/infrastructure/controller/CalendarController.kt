package com.orders.alba.app.calendars.infrastructure.controller

import com.orders.alba.app.auth.infrastructure.config.UserEmailFilter
import com.orders.alba.app.calendars.application.dto.LinkedCalendarResponse
import com.orders.alba.app.calendars.application.service.CalendarLinkService
import com.orders.alba.app.calendars.domain.LinkedCalendarId
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.net.URI

@RestController
@RequestMapping("/api/calendars")
class CalendarController(
    private val calendarLinkService: CalendarLinkService
) {

    @GetMapping
    fun listCalendars(request: HttpServletRequest): List<LinkedCalendarResponse> {
        val userId = request.getAttribute(UserEmailFilter.USER_EMAIL_HEADER) as? String
            ?: throw SecurityException("User email required")
        return calendarLinkService.listCalendars(userId)
    }

    @PostMapping("/link")
    fun linkCalendar(
        request: HttpServletRequest,
        response: HttpServletResponse
    ): ResponseEntity<Map<String, String>> {
        val userId = request.getAttribute(UserEmailFilter.USER_EMAIL_HEADER) as? String
            ?: throw SecurityException("User email required")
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
        @RequestParam state: String? = null,
        request: HttpServletRequest
    ): ResponseEntity<LinkedCalendarResponse> {
        val userId = request.getAttribute(UserEmailFilter.USER_EMAIL_HEADER) as? String
            ?: throw SecurityException("User email required")

        // Validate OAuth2 state parameter to prevent CSRF
        if (!calendarLinkService.validateState(state, userId)) {
            throw SecurityException("Invalid or expired OAuth2 state parameter")
        }

        val response = calendarLinkService.handleCallback(code, userId)
        return ResponseEntity.status(HttpStatus.CREATED).body(response)
    }

    @DeleteMapping("/{id}")
    fun unlinkCalendar(
        @PathVariable id: String,
        request: HttpServletRequest
    ) {
        val userId = request.getAttribute(UserEmailFilter.USER_EMAIL_HEADER) as? String
            ?: throw SecurityException("User email required")
        calendarLinkService.unlinkCalendar(LinkedCalendarId(id), userId)
    }
}
