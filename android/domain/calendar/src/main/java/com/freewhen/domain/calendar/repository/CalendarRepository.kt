package com.freewhen.domain.calendar.repository

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.EventOccupancy
import java.time.Instant
import java.time.LocalDate

interface CalendarRepository {
    fun observeEventsForDay(day: LocalDate): FlowBaseErrorWrapper<List<CalendarEvent>>

    fun createEvent(
        startAt: Instant,
        endAt: Instant,
        occupancy: EventOccupancy,
        title: String?,
        note: String?,
    ): FlowBaseErrorWrapper<CalendarEvent>

    fun deleteEvent(eventId: String): FlowBaseErrorWrapper<Unit>
}
