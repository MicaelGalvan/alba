package com.orders.alba.app.auth.infrastructure.config

import com.orders.alba.app.auth.application.service.AuthService
import org.springframework.beans.factory.annotation.Value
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
    @Value("\${alba.dev-login.email:}")
    private val devLoginEmail: String,
    @Value("\${spring.profiles.active:}")
    private val activeProfile: String
) {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED) }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers("/login", "/error", "/actuator/**").permitAll()
                    .requestMatchers("/api/me").authenticated()
                    .requestMatchers("/api/**").authenticated()
                    .anyRequest().authenticated()
            }
            .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter::class.java)
            .logout { logout ->
                logout.logoutSuccessUrl("/")
            }

        // En producción, siempre usar OAuth2. En desarrollo, usar httpBasic solo si devLoginEmail está configurado.
        val isProduction = activeProfile.contains("prod", ignoreCase = true)
        
        if (isProduction) {
            http.oauth2Login { oauth ->
                oauth
                    .userInfoEndpoint { info ->
                        info.userService(authService)
                    }
                    .successHandler(oAuth2LoginSuccessHandler)
                    .failureUrl("/login?error=true")
            }
        } else if (devLoginEmail.isNotBlank()) {
            http.httpBasic {}
        } else {
            // Desarrollo sin dev-login configurado, usar OAuth2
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
