package com.orders.alba.app.auth.infrastructure.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.provisioning.InMemoryUserDetailsManager

@Configuration
@ConditionalOnProperty(name = ["alba.dev-login.email"], havingValue = "notempty", matchIfMissing = false)
class DevLoginConfig(
    @Value("\${alba.dev-login.email}")
    private val devLoginEmail: String,
    private val environment: Environment
) {

    init {
        val profiles = environment.activeProfiles
        if (profiles.contains("prod") || profiles.contains("production")) {
            throw IllegalStateException(
                "Dev login must not be enabled in production! " +
                "Remove 'alba.dev-login.email' from production configuration."
            )
        }
    }

    @Bean
    fun devUserDetailsService(): UserDetailsService {
        val name = devLoginEmail.split("@").first().replaceFirstChar { it.uppercase() }
        val devUser = DevUserDetails(
            usernameVal = devLoginEmail,
            passwordVal = "{noop}dev",
            authoritiesVal = listOf(SimpleGrantedAuthority("ROLE_USER")),
            attributes = mapOf(
                "email" to devLoginEmail,
                "name" to name,
                "picture" to ""
            )
        )
        return InMemoryUserDetailsManager(devUser)
    }
}
