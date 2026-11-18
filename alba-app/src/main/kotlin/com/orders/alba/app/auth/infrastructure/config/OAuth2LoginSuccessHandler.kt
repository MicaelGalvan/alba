package com.orders.alba.app.auth.infrastructure.config

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.core.user.OAuth2User
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler
import org.springframework.stereotype.Component
import org.springframework.web.util.UriComponentsBuilder

@Component
class OAuth2LoginSuccessHandler(
    private val jwtTokenProvider: JwtTokenProvider
) : SavedRequestAwareAuthenticationSuccessHandler() {

    @Value("\${alba.frontend.base-url:http://localhost:5173}")
    private var frontendBaseUrl: String = ""

    override fun onAuthenticationSuccess(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authentication: Authentication
    ) {
        val oAuth2User = authentication.principal as OAuth2User
        val email: String? = oAuth2User.getAttribute("email")
        val name: String? = oAuth2User.getAttribute("name")
        val userEmail = email ?: ""
        val userName = name ?: userEmail

        val token = jwtTokenProvider.createToken(userEmail, userName)

        val redirectUrl = UriComponentsBuilder.fromUriString("$frontendBaseUrl/orders")
            .queryParam("email", userEmail)
            .queryParam("name", userName)
            .queryParam("token", token)
            .build()
            .toUriString()

        setDefaultTargetUrl(redirectUrl)
        super.onAuthenticationSuccess(request, response, authentication)
    }
}
