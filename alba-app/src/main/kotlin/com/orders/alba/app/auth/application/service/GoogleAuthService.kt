package com.orders.alba.app.auth.application.service

import com.orders.alba.app.auth.domain.AllowedUserRepository
import com.orders.alba.app.auth.infrastructure.config.JwtTokenProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpHeaders.AUTHORIZATION
import org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED_VALUE
import org.springframework.stereotype.Service
import org.slf4j.LoggerFactory
import org.springframework.web.util.UriComponentsBuilder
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

    private val log = LoggerFactory.getLogger(GoogleAuthService::class.java)
    
    private val httpClient = java.net.http.HttpClient.newBuilder()
        .followRedirects(java.net.http.HttpClient.Redirect.NEVER)
        .build()

    fun getAuthorizationUrl(redirectUri: String, codeChallenge: String): String {
        return UriComponentsBuilder.fromUriString("https://accounts.google.com/o/oauth2/v2/auth")
            .queryParam("client_id", clientId)
            .queryParam("redirect_uri", redirectUri)
            .queryParam("response_type", "code")
            .queryParam("scope", "openid email profile")
            .queryParam("code_challenge", codeChallenge)
            .queryParam("code_challenge_method", "S256")
            .build()
            .toUriString()
    }

    fun exchangeCodeForToken(request: GoogleLoginRequest): GoogleLoginResponse {
        val redirectUri = getRedirectUri()
        log.info("Exchanging Google code, redirectUri: {}", redirectUri)
        
        // Exchange authorization code for access token
        val tokenBody = "code=${request.code}" +
            "&redirect_uri=$redirectUri" +
            "&client_id=$clientId" +
            "&client_secret=$clientSecret" +
            "&grant_type=authorization_code" +
            "&code_verifier=${request.codeVerifier}"

        val tokenReq = java.net.http.HttpRequest.newBuilder()
            .uri(URI.create(tokenUri))
            .header("Content-Type", APPLICATION_FORM_URLENCODED_VALUE)
            .POST(java.net.http.HttpRequest.BodyPublishers.ofString(tokenBody))
            .build()

        log.info("Sending token exchange request to Google")
        val tokenRes = httpClient.send(tokenReq, java.net.http.HttpResponse.BodyHandlers.ofString())
        val tokenJson = tokenRes.body()
        log.info("Google token response status: {}", tokenRes.statusCode())
        
        if (tokenRes.statusCode() != 200) {
            log.error("Google token exchange failed: HTTP {} - {}", tokenRes.statusCode(), tokenJson)
            throw RuntimeException("Failed to exchange code for token: HTTP ${tokenRes.statusCode()} - $tokenJson")
        }

        // Parse access_token from JSON response
        val accessToken = extractJsonField(tokenJson, "access_token")
            ?: throw RuntimeException("No access_token in Google token response")
        log.info("Got access_token from Google")

        // Get user info from Google
        val userInfoReq = java.net.http.HttpRequest.newBuilder()
            .uri(URI.create(userInfoUri))
            .header(AUTHORIZATION, "Bearer $accessToken")
            .GET()
            .build()

        val userInfoRes = httpClient.send(userInfoReq, java.net.http.HttpResponse.BodyHandlers.ofString())
        val userInfoJson = userInfoRes.body()
        log.info("Google user info response status: {}", userInfoRes.statusCode())
        
        if (userInfoRes.statusCode() != 200) {
            log.error("Google user info failed: HTTP {} - {}", userInfoRes.statusCode(), userInfoJson)
            throw RuntimeException("Failed to get user info: HTTP ${userInfoRes.statusCode()}")
        }

        val email = extractJsonField(userInfoJson, "email")
            ?: throw RuntimeException("No email in Google user info")
        val name = extractJsonField(userInfoJson, "name") ?: email
        log.info("Got user info from Google: email={}, name={}", email, name)

        // Validate user is allowed
        val normalizedEmail = email.lowercase()
        log.info("Checking whitelist for email: {}", normalizedEmail)
        if (!whitelistValidator.isAllowed(normalizedEmail)) {
            log.warn("User {} is not in whitelist", normalizedEmail)
            throw RuntimeException("User $normalizedEmail is not allowed to access this application")
        }
        log.info("User {} is allowed", normalizedEmail)

        // Create JWT token
        val userName = allowedUserRepository.findByEmail(normalizedEmail)?.name ?: name
        val jwtToken = jwtTokenProvider.createToken(email, userName)
        log.info("Created JWT token for user: {}", email)

        return GoogleLoginResponse(
            token = jwtToken,
            email = email,
            name = userName
        )
    }

    private fun extractJsonField(json: String, field: String): String? {
        // Simple JSON field extraction for "key": "value" pattern
        val regex = "\"$field\"\\s*:\\s*\"([^\"]*)\"".toRegex()
        val match = regex.find(json)
        return match?.groups?.get(1)?.value
    }

    private fun getRedirectUri(): String {
        // The redirect URI must match what's registered in Google Cloud Console
        // It points to the frontend, which will capture the code and send it to the backend API
        return "$frontendBaseUrl/oauth2/callback"
    }
}
