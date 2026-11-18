package com.orders.alba.app.auth.infrastructure.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.oauth2.core.user.OAuth2User
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class UserEmailFilter : OncePerRequestFilter() {

    companion object {
        const val USER_EMAIL_HEADER = "X-User-Email"
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val authentication: Authentication? = SecurityContextHolder.getContext().authentication

        val email = when (val principal = authentication?.principal) {
            is OAuth2User -> principal.getAttribute("email") as? String
            is DevUserDetails -> principal.getUsername()
            is UserDetails -> principal.username
            else -> null
        }

        if (email != null) {
            request.setAttribute(USER_EMAIL_HEADER, email)
        }

        filterChain.doFilter(request, response)
    }
}
