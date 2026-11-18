package com.orders.alba.app.auth.application.service

import com.orders.alba.app.auth.domain.AllowedUserRepository
import com.orders.alba.app.auth.infrastructure.config.JwtTokenProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.util.UriBuilder
import java.net.URI

data class GoogleTokenResponse(
    val access_token: String,
    val token_type: String,
    val expires_in: Int,
    val scope: String,
    val id_token: String? = null,
    val refresh_token: String? = null
)

data class GoogleUserInfo(
    val email: String,
    val name: String,
    val picture: String? = null,
    val sub: String
)

data class GoogleLoginRequest(
    val code: String,
    val codeVerifier: String
)

data class GoogleLoginResponse(
    val token: String,
    val email: String,
    val name: String
)

@Service
class GoogleAuthService(
    private val jwtTokenProvider: JwtTokenProvider,
    private val whitelistValidator: WhitelistValidator,
    private val allowedUserRepository: AllowedUserRepository,
    @Value("\${spring.security.oauth2.client.registration.google.client-id:}")
    private val clientId: String,
    @Value("\${spring.security.oauth2.client.registration.google.client-secret:}")
    private val clientSecret: String,
    @Value("\${spring.security.oauth2.client.provider.google.token-uri:https://oauth2.googleapis.com/token}")
    private val tokenUri: String,
    @Value("\${spring.security.oauth2.client.provider.google.user-info-uri:https://openidconnect.googleapis.com/v1/userinfo}")
    private val userInfoUri: String,
    @Value("\${alba.frontend.base-url:http://localhost:5173}")
    private val frontendBaseUrl: String
) {

    private val webClient = WebClient.builder().build()

    fun getAuthorizationUrl(redirectUri: String, codeChallenge: String): String {
        return UriBuilder.fromUri("https://accounts.google.com/o/oauth2/v2/auth")
            .queryParam("client_id", clientId)
            .queryParam("redirect_uri", redirectUri)
            .queryParam("response_type", "code")
            .queryParam("scope", "openid email profile")
            .queryParam("code_challenge", codeChallenge)
            .queryParam("code_challenge_method", "S256")
            .build()
            .toString()
    }

    fun exchangeCodeForToken(request: GoogleLoginRequest): GoogleLoginResponse {
        // Exchange authorization code for access token
        val tokenResponse = webClient.post()
            .uri(URI.create(tokenUri))
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .bodyValue(
                "code=${request.code}" +
                "&redirect_uri=${getRedirectUri()}" +
                "&client_id=$clientId" +
                "&client_secret=$clientSecret" +
                "&grant_type=authorization_code" +
                "&code_verifier=${request.codeVerifier}"
            )
            .retrieve()
            .bodyToMono(GoogleTokenResponse::class.java)
            .block()
            ?: throw RuntimeException("Failed to exchange code for token")

        // Get user info from Google
        val userInfo = webClient.get()
            .uri(URI.create(userInfoUri))
            .header("Authorization", "Bearer ${tokenResponse.access_token}")
            .retrieve()
            .bodyToMono(GoogleUserInfo::class.java)
            .block()
            ?: throw RuntimeException("Failed to get user info")

        // Validate user is allowed
        val normalizedEmail = userInfo.email.lowercase()
        if (!whitelistValidator.isAllowed(normalizedEmail)) {
            throw RuntimeException("User $normalizedEmail is not allowed to access this application")
        }

        // Create JWT token
        val name = allowedUserRepository.findByEmail(normalizedEmail)?.name ?: userInfo.name
        val jwtToken = jwtTokenProvider.createToken(userInfo.email, name)

        return GoogleLoginResponse(
            token = jwtToken,
            email = userInfo.email,
            name = name
        )
    }

    private fun getRedirectUri(): String {
        // The redirect URI must match what's registered in Google Cloud Console
        // It points to the frontend, which will capture the code and send it to the backend API
        return "$frontendBaseUrl/oauth2/callback"
    }
}
