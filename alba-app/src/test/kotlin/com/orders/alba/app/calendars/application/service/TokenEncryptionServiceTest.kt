package com.orders.alba.app.calendars.application.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.Base64

class TokenEncryptionServiceTest {

    // 32 bytes key encoded in Base64 (dev key)
    private val devKey = Base64.getEncoder().encodeToString("01234567890123456789012345678901".toByteArray(Charsets.UTF_8))

    private lateinit var service: TokenEncryptionService

    @BeforeEach
    fun setup() {
        service = TokenEncryptionService(devKey)
    }

    @Test
    fun `encrypt and decrypt returns original value`() {
        val plainText = "ya29.a0AfH6SMBx1234567890"
        val encrypted = service.encrypt(plainText)
        val decrypted = service.decrypt(encrypted)

        assertEquals(plainText, decrypted)
    }

    @Test
    fun `encrypt produces different results for same input`() {
        val plainText = "same-token-value"
        val encrypted1 = service.encrypt(plainText)
        val encrypted2 = service.encrypt(plainText)

        assertNotEquals(encrypted1, encrypted2)
        assertEquals(plainText, service.decrypt(encrypted1))
        assertEquals(plainText, service.decrypt(encrypted2))
    }

    @Test
    fun `decrypt fails with invalid cipher text`() {
        val invalidText = "not-valid-base64!!!"
        assertThrows(Exception::class.java) {
            service.decrypt(invalidText)
        }
    }

    @Test
    fun `encrypt and decrypt with empty string`() {
        val plainText = ""
        val encrypted = service.encrypt(plainText)
        val decrypted = service.decrypt(encrypted)

        assertEquals(plainText, decrypted)
    }

    @Test
    fun `encrypt and decrypt with long token`() {
        val plainText = "ya29.a0AfH6SMBx_" + "x".repeat(500)
        val encrypted = service.encrypt(plainText)
        val decrypted = service.decrypt(encrypted)

        assertEquals(plainText, decrypted)
    }

    @Test
    fun `service throws on invalid key`() {
        assertThrows(Exception::class.java) {
            TokenEncryptionService("not-valid-base64!!!")
        }
    }
}
