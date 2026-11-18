package com.orders.alba.app.exception

import com.orders.alba.core.exception.BusinessException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException::class)
    fun handleBusinessException(ex: BusinessException): ResponseEntity<Map<String, String>> {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            mapOf<String, String>(
                "error" to (ex.message ?: "Business error"),
                "code" to ex.code
            )
        )
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidationException(ex: MethodArgumentNotValidException): ResponseEntity<Map<String, Any>> {
        val errors = ex.fieldErrors.map {
            mapOf<String, String>("field" to it.field, "message" to (it.defaultMessage ?: "Invalid value"))
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            mapOf<String, Any>(
                "error" to "Validation failed",
                "code" to "VALIDATION_ERROR",
                "details" to errors
            )
        )
    }

    @ExceptionHandler(Exception::class)
    fun handleGenericException(ex: Exception): ResponseEntity<Map<String, String>> {
        // Don't handle Spring Security exceptions — let Spring Security handle them
        // to avoid converting OAuth2 redirect errors into JSON responses
        if (ex::class.java.name.contains("spring.security") ||
            ex::class.java.name.contains("OAuth2") ||
            ex is org.springframework.security.access.AccessDeniedException ||
            ex is org.springframework.security.core.AuthenticationException) {
            throw ex
        }
        log.error("Internal server error", ex)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
            mapOf<String, String>(
                "error" to "Internal server error",
                "code" to "INTERNAL_ERROR"
            )
        )
    }
}
