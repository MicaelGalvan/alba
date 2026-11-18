package com.orders.alba.app.auth.infrastructure.config

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets.UTF_8
import java.util.Date

@Component
class JwtTokenProvider(
    @Value("\${alba.jwt.secret:alba-secret-key-must-be-at-least-256-bits-long-for-hs256}")
    private val secret: String,
    @Value("\${alba.jwt.expiration:3600000}")
    private val expirationMs: Long
) {

    private val signingKey = Keys.hmacShaKeyFor(secret.toByteArray(UTF_8))

    fun createToken(email: String, name: String): String {
        val now = Date()
        val expiration = Date(now.time + expirationMs)

        return Jwts.builder()
            .subject(email)
            .claim("name", name)
            .issuedAt(now)
            .expiration(expiration)
            .signWith(signingKey)
            .compact()
    }

    fun getEmail(token: String): String? {
        return try {
            Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .payload
                .subject
        } catch (e: Exception) {
            null
        }
    }

    fun getName(token: String): String? {
        return try {
            Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .payload
                .get("name", String::class.java)
        } catch (e: Exception) {
            null
        }
    }

    fun isValid(token: String): Boolean {
        return getEmail(token) != null
    }
}
