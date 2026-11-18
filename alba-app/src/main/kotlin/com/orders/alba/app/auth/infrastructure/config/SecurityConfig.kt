package com.orders.alba.app.auth.infrastructure.config

import com.orders.alba.app.auth.application.service.AuthService
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
class SecurityConfig(
    private val authService: AuthService,
    private val oAuth2LoginSuccessHandler: OAuth2LoginSuccessHandler,
    private val rateLimitFilter: RateLimitFilter,
    private val jwtAuthenticationFilter: JwtAuthenticationFilter,
    @Value("\${alba.dev-login.email:}")
    private val devLoginEmail: String,
    @Value("\${spring.security.oauth2.client.registration.google.client-id:}")
    private val oauth2ClientId: String,
    @Value("\${alba.frontend.base-url:http://localhost:5173}")
    private val frontendBaseUrl: String
) {
    private val log = LoggerFactory.getLogger(SecurityConfig::class.java)

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        log.info("Configuring SecurityFilterChain with frontendBaseUrl: $frontendBaseUrl")
        http
            .cors { cors ->
                cors.configurationSource {
                    val config = org.springframework.web.cors.CorsConfiguration()
                    // With allowCredentials = true, wildcards are not allowed for origins.
                    // Use allowedOriginPatterns instead.
                    config.allowedOriginPatterns = listOf(frontendBaseUrl, "$frontendBaseUrl/*")
                    config.allowedMethods = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                    // With allowCredentials = true, wildcards are not allowed for headers.
                    // List them explicitly.
                    config.allowedHeaders = listOf(
                        "Content-Type",
                        "Accept",
                        "Origin",
                        "X-Alba-Token",
                        "Authorization",
                        "X-Requested-With"
                    )
                    config.exposedHeaders = listOf("X-Alba-Token")
                    config.allowCredentials = true
                    config.maxAge = 3600
                    config
                }
            }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED) }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers("/login", "/login/oauth2/code/*", "/oauth2/authorization/*", "/error", "/actuator/**").permitAll()
                    .requestMatchers("/api/auth/**").permitAll()
                    .requestMatchers("/api/me").authenticated()
                    .requestMatchers("/api/**").authenticated()
                    .anyRequest().authenticated()
            }
            .oauth2Login { oauth ->
                oauth
                    .userInfoEndpoint { info ->
                        info.userService(authService)
                    }
                    .successHandler(oAuth2LoginSuccessHandler)
                    .failureUrl("$frontendBaseUrl/login?error=true")
            }
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter::class.java)
            .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter::class.java)
            .logout { logout ->
                logout.logoutSuccessUrl(frontendBaseUrl)
            }

        // Si dev-login email está configurado, usar httpBasic para desarrollo.
        if (devLoginEmail.isNotBlank() && oauth2ClientId.isBlank()) {
            http.httpBasic {}
        }

        return http.build()
    }
}
