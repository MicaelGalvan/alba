package com.orders.alba.app.auth.application.service

import com.orders.alba.app.auth.domain.AllowedUser
import com.orders.alba.app.auth.domain.AllowedUserRepository
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.user.OAuth2User
import org.springframework.stereotype.Service

@Service
class AuthService(
    private val allowedUserRepository: AllowedUserRepository,
    private val whitelistValidator: WhitelistValidator
) : DefaultOAuth2UserService() {

    override fun loadUser(userRequest: OAuth2UserRequest): OAuth2User {
        val oAuth2User = super.loadUser(userRequest)
        val email: String? = oAuth2User.getAttribute("email")
        if (email.isNullOrEmpty()) {
            throw OAuth2AuthenticationException("Email not found in OAuth2 user attributes")
        }
        val normalizedEmail = email.lowercase()

        if (!whitelistValidator.isAllowed(normalizedEmail)) {
            throw OAuth2AuthenticationException("User $normalizedEmail is not allowed to access this application")
        }

        return oAuth2User
    }

    fun getAllowedUser(email: String): AllowedUser? {
        return allowedUserRepository.findByEmail(email.lowercase())
    }
}
