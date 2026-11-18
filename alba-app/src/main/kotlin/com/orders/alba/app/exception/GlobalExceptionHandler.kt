package com.orders.alba.app.exception

import com.orders.alba.core.exception.BusinessException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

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
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
            mapOf<String, String>(
                "error" to "Internal server error",
                "code" to "INTERNAL_ERROR"
            )
        )
    }
}
