package com.orders.alba.app.calendars.application.service

import com.orders.alba.app.calendars.domain.LinkedCalendar
import com.orders.alba.app.calendars.domain.LinkedCalendarId
import com.orders.alba.app.calendars.domain.LinkedCalendarRepository
import com.orders.alba.app.calendars.infrastructure.config.GoogleCalendarClient
import io.mockk.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.OffsetDateTime
import java.util.UUID

class CalendarLinkServiceTest {

    private val repository: LinkedCalendarRepository = mockk()
    private val encryptionService: TokenEncryptionService = mockk()
    private val googleCalendarClient: GoogleCalendarClient = mockk()
    private lateinit var service: CalendarLinkService

    @BeforeEach
    fun setup() {
        service = CalendarLinkService(repository, encryptionService, googleCalendarClient)
        clearAllMocks()
    }

    private fun createCalendar(
        id: String = UUID.randomUUID().toString(),
        userId: String = "test@alba.local",
        calendarId: String = "primary",
        calendarName: String = "Google Calendar",
        accessToken: String = "encrypted-access",
        refreshToken: String = "encrypted-refresh"
    ) = LinkedCalendar(
        id = LinkedCalendarId(id),
        userId = userId,
        calendarId = calendarId,
        calendarName = calendarName,
        accessToken = accessToken,
        refreshToken = refreshToken,
        expiresAt = OffsetDateTime.now().plusHours(1),
        createdAt = OffsetDateTime.now()
    )

    @Test
    fun `listCalendars returns calendars for user`() {
        val calendars = listOf(createCalendar(), createCalendar(id = "2"))
        every { repository.findByUserId("test@alba.local") } returns calendars

        val result = service.listCalendars("test@alba.local")

        assertEquals(2, result.size)
        assertEquals("test@alba.local", result[0].userId)
        verify { repository.findByUserId("test@alba.local") }
    }

    @Test
    fun `listCalendars returns empty list when no calendars`() {
        every { repository.findByUserId("test@alba.local") } returns emptyList()

        val result = service.listCalendars("test@alba.local")

        assertEquals(0, result.size)
    }

    @Test
    fun `unlinkCalendar deletes calendar belonging to user`() {
        val calendar = createCalendar()
        every { repository.findById(any()) } returns calendar
        every { repository.deleteById(any() ) } just runs

        service.unlinkCalendar(calendar.id, "test@alba.local")

        verify { repository.deleteById(calendar.id) }
    }

    @Test
    fun `unlinkCalendar throws when calendar not found`() {
        every { repository.findById(any()) } returns null

        assertThrows<IllegalArgumentException> {
            service.unlinkCalendar(LinkedCalendarId("non-existent"), "test@alba.local")
        }
    }

    @Test
    fun `unlinkCalendar throws when calendar belongs to other user`() {
        val calendar = createCalendar(userId = "other@alba.local")
        every { repository.findById(any()) } returns calendar

        assertThrows<IllegalArgumentException> {
            service.unlinkCalendar(calendar.id, "test@alba.local")
        }
    }

    @Test
    fun `getAuthorizationUrl returns URL and state from client`() {
        val url = "https://accounts.google.com/..."
        every { googleCalendarClient.getAuthorizationUrl() } returns url

        val result = service.getAuthorizationUrl("test@alba.local")

        assertEquals(url, result.first)
        assertNotNull(result.second)
    }

    @Test
    fun `validateState returns true for valid state`() {
        every { googleCalendarClient.getAuthorizationUrl() } returns "https://accounts.google.com/..."
        val (_, state) = service.getAuthorizationUrl("test@alba.local")

        val result = service.validateState(state, "test@alba.local")

        assertTrue(result)
    }

    @Test
    fun `validateState returns false for missing state`() {
        val result = service.validateState(null, "test@alba.local")

        assertFalse(result)
    }

    @Test
    fun `validateState returns false for wrong user`() {
        every { googleCalendarClient.getAuthorizationUrl() } returns "https://accounts.google.com/..."
        val (_, state) = service.getAuthorizationUrl("test@alba.local")

        val result = service.validateState(state, "other@alba.local")

        assertFalse(result)
    }

    @Test
    fun `validateState returns false after consuming state`() {
        every { googleCalendarClient.getAuthorizationUrl() } returns "https://accounts.google.com/..."
        val (_, state) = service.getAuthorizationUrl("test@alba.local")
        service.validateState(state, "test@alba.local")

        val result = service.validateState(state, "test@alba.local")

        assertFalse(result)
    }

    @Test
    fun `getDecryptedAccessToken returns decrypted token`() {
        val calendar = createCalendar()
        every { repository.findById(any()) } returns calendar
        every { encryptionService.decrypt("encrypted-access") } returns "plain-access-token"

        val result = service.getDecryptedAccessToken(calendar.id)

        assertEquals("plain-access-token", result)
    }

    @Test
    fun `updateAccessToken updates encrypted tokens`() {
        val calendar = createCalendar()
        every { repository.findById(any()) } returns calendar
        every { encryptionService.encrypt("new-access") } returns "encrypted-new-access"
        every { encryptionService.encrypt("new-refresh") } returns "encrypted-new-refresh"
        every { repository.save(any()) } returns calendar

        service.updateAccessToken(
            calendar.id,
            "new-access",
            "new-refresh",
            OffsetDateTime.now().plusHours(1)
        )

        verify { repository.save(any()) }
    }
}
