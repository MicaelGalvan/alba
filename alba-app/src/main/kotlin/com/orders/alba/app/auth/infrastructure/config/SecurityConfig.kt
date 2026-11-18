package com.orders.alba.app.auth.infrastructure.config

import com.orders.alba.app.auth.application.service.AuthService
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
    @Value("\${alba.dev-login.email:}")
    private val devLoginEmail: String,
    @Value("\${spring.security.oauth2.client.registration.google.client-id:}")
    private val oauth2ClientId: String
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

        // Si OAuth2 client-id está configurado, usar OAuth2 login.
        // Si dev-login email está configurado (y no OAuth2), usar httpBasic para desarrollo.
        // Si ninguno está configurado, usar OAuth2 por defecto (para desarrollo local con ngrok, etc.).
        val hasOAuth2 = oauth2ClientId.isNotBlank()
        
        if (hasOAuth2) {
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
            // Ni OAuth2 ni dev-login configurado: habilitar OAuth2 de todos modos
            // para que el endpoint de callback exista (Spring Boot lo registra aunque no haya cliente)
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
