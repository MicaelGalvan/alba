package com.orders.alba.app.auth.infrastructure.controller

import com.orders.alba.app.auth.application.service.AuthService
import com.orders.alba.app.auth.application.service.GoogleAuthService
import com.orders.alba.app.auth.application.service.GoogleLoginRequest
import com.orders.alba.app.auth.infrastructure.config.DevUserDetails
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.oauth2.core.user.OAuth2User
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api")
class AuthController(
    private val authService: AuthService,
    private val googleAuthService: GoogleAuthService
) {
    private val log = LoggerFactory.getLogger(AuthController::class.java)

    @GetMapping("/me")
    fun getCurrentUser(authentication: Authentication): ResponseEntity<Map<String, String>> {
        val (email, name, picture) = when (val principal = authentication.principal) {
            is OAuth2User -> {
                val email = principal.getAttribute("email") ?: ""
                val name = principal.getAttribute("name") ?: email
                val picture = principal.getAttribute("picture") ?: ""
                Triple(email, name, picture)
            }
            is DevUserDetails -> {
                val email = principal.getUsername()
                Triple(
                    email,
                    principal.attributes["name"] as? String ?: email.split("@").first().replaceFirstChar { it.uppercase() },
                    principal.attributes["picture"] as? String ?: ""
                )
            }
            is UserDetails -> {
                val email = principal.username
                val name = email.split("@").first().replaceFirstChar { it.uppercase() }
                Triple(email, name, "")
            }
            else -> {
                Triple(authentication.name, authentication.name, "")
            }
        }

        val allowedUser = authService.getAllowedUser(email)

        return ResponseEntity.ok(mapOf<String, String>(
            "email" to email,
            "name" to (allowedUser?.name ?: name),
            "picture" to picture
        ))
    }

    @PostMapping("/auth/google/token")
    fun exchangeGoogleCode(@RequestBody request: GoogleLoginRequest): ResponseEntity<Map<String, String>> {
        log.info("Received Google token exchange request, code ends with: {}, codeVerifier length: {}", 
            request.code.takeLast(10), request.codeVerifier.length)
        return try {
            val response = googleAuthService.exchangeCodeForToken(request)
            log.info("Successfully exchanged Google code for user: {}", response.email)
            ResponseEntity.ok(mapOf(
                "token" to response.token,
                "email" to response.email,
                "name" to response.name
            ))
        } catch (e: Exception) {
            log.error("Failed to exchange Google code: {}", e.message, e)
            ResponseEntity.status(500).body(mapOf("error" to (e.message ?: "Unknown error")))
        }
    }
}
