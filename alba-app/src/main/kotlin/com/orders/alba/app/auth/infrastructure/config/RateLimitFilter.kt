package com.orders.alba.app.auth.infrastructure.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Simple in-memory rate limiter to protect against brute force attacks.
 * Limits requests per IP address per time window.
 */
@Component
class RateLimitFilter : OncePerRequestFilter() {

    private val log = LoggerFactory.getLogger(RateLimitFilter::class.java)

    companion object {
        // Max requests per window
        private const val MAX_REQUESTS = 100
        // Window size in milliseconds (1 minute)
        private const val WINDOW_MS = 60_000L
    }

    // IP -> request counter with atomic operations
    private val requestCounts = ConcurrentHashMap<String, RequestCounter>()

    private data class RequestCounter(
        val count: AtomicInteger = AtomicInteger(0),
        @Volatile var windowStart: Long = System.currentTimeMillis()
    )

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        // Skip rate limiting for non-API requests
        if (!request.requestURI.startsWith("/api/")) {
            filterChain.doFilter(request, response)
            return
        }

        val clientIp = request.remoteAddr
        val now = System.currentTimeMillis()

        val counter = requestCounts.compute(clientIp) { _, existing ->
            if (existing == null || now - existing.windowStart > WINDOW_MS) {
                RequestCounter(AtomicInteger(1), now)
            } else if (existing.count.incrementAndGet() > MAX_REQUESTS) {
                existing
            } else {
                existing
            }
        }!!

        // Check rate limit
        if (counter.count.get() > MAX_REQUESTS) {
            log.warn("Rate limit exceeded for IP: $clientIp")
            response.status = HttpStatus.TOO_MANY_REQUESTS.value()
            response.contentType = "application/json"
            response.writer.write("""{"error": "Too many requests. Please try again later."}""")
            return
        }

        filterChain.doFilter(request, response)
    }
}
