package com.orders.alba.app.auth.infrastructure.config

import com.orders.alba.app.auth.application.service.AuthService
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val authService: AuthService,
    private val oAuth2LoginSuccessHandler: OAuth2LoginSuccessHandler,
    private val userEmailFilter: UserEmailFilter,
    private val rateLimitFilter: RateLimitFilter,
    @Value("\${alba.dev-login.email:}")
    private val devLoginEmail: String
) {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { csrf ->
                csrf.disable()
                // CSRF is disabled because the app uses OAuth2 token-based authentication
                // with httpOnly cookies for session management.
                // OAuth2 state parameter is validated in the CalendarController callback.
            }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED) }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers("/login", "/error").permitAll()
                    .requestMatchers("/api/me").authenticated()
                    .requestMatchers("/api/**").authenticated()
                    .anyRequest().authenticated()
            }
            .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter::class.java)
            .addFilterBefore(userEmailFilter, UsernamePasswordAuthenticationFilter::class.java)
            .logout { logout ->
                logout.logoutSuccessUrl("/login")
            }

        if (devLoginEmail.isNotBlank()) {
            http.httpBasic {}
        } else {
            http.oauth2Login { oauth ->
                oauth
                    .userInfoEndpoint { info ->
                        info.userService(authService)
                    }
                    .successHandler(oAuth2LoginSuccessHandler)
                    .failureUrl("/login?error=true")
            }
        }

        return http.build()
    }
}
