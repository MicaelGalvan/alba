package com.orders.alba.app.auth.application.service

import com.orders.alba.app.auth.domain.AllowedUserRepository
import io.mockk.*
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class WhitelistValidatorTest {

    private val allowedUserRepository: AllowedUserRepository = mockk()
    private lateinit var validator: WhitelistValidator

    @BeforeEach
    fun setup() {
        validator = WhitelistValidator(allowedUserRepository)
        clearAllMocks()
    }

    @Test
    fun `isAllowed should return true when user is in whitelist`() {
        every { allowedUserRepository.count() } returns 1L
        every { allowedUserRepository.existsByEmail("admin@alba.com") } returns true

        assertTrue(validator.isAllowed("admin@alba.com"))
        verify { allowedUserRepository.count() }
        verify { allowedUserRepository.existsByEmail("admin@alba.com") }
    }

    @Test
    fun `isAllowed should return false when user is not in whitelist`() {
        every { allowedUserRepository.count() } returns 1L
        every { allowedUserRepository.existsByEmail("unknown@alba.com") } returns false

        assertFalse(validator.isAllowed("unknown@alba.com"))
        verify { allowedUserRepository.count() }
        verify { allowedUserRepository.existsByEmail("unknown@alba.com") }
    }

    @Test
    fun `isAllowed should normalize email to lowercase`() {
        every { allowedUserRepository.count() } returns 1L
        every { allowedUserRepository.existsByEmail("admin@alba.com") } returns true

        assertTrue(validator.isAllowed("ADMIN@ALBA.COM"))
        verify { allowedUserRepository.count() }
        verify { allowedUserRepository.existsByEmail("admin@alba.com") }
    }
}
