package com.orders.alba.app.auth.infrastructure.config

import com.orders.alba.app.auth.infrastructure.config.DevUserDetails
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class JwtAuthenticationFilter(
    private val jwtTokenProvider: JwtTokenProvider
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        // Vercel rewrites strip the Authorization header, so we use a custom header instead
        val token = request.getHeader("X-Alba-Token")
            ?: request.getHeader("Authorization")?.let { h ->
                if (h.startsWith("Bearer ")) h.substring(7) else null
            }
        if (token != null) {
            if (jwtTokenProvider.isValid(token)) {
                val email = jwtTokenProvider.getEmail(token)
                val name = jwtTokenProvider.getName(token)
                if (email != null && SecurityContextHolder.getContext().authentication == null) {
                    val authorities = listOf(SimpleGrantedAuthority("ROLE_USER"))
                    val principal = DevUserDetails(email = email, name = name ?: email, authoritiesVal = authorities)
                    val authentication = UsernamePasswordAuthenticationToken(
                        principal, null, authorities
                    )
                    SecurityContextHolder.getContext().authentication = authentication
                }
            }
        }
        filterChain.doFilter(request, response)
    }
}
