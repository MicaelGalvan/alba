package com.orders.alba.app.calendars.domain

interface LinkedCalendarRepository {
    fun findById(id: LinkedCalendarId): LinkedCalendar?
    fun findByUserId(userId: String): List<LinkedCalendar>
    fun findAll(): List<LinkedCalendar>
    fun save(calendar: LinkedCalendar): LinkedCalendar
    fun deleteById(id: LinkedCalendarId)
}
