package com.freewhen.data.repository.calendar

import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.EventOccupancy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InMemoryCalendarStore @Inject constructor() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val _events = MutableStateFlow(seedToday())
    val events: StateFlow<List<CalendarEvent>> = _events.asStateFlow()

    fun eventsForDay(day: LocalDate): List<CalendarEvent> =
        _events.value
            .filter { event ->
                val localDate = event.startAt.atZone(zone).toLocalDate()
                localDate == day
            }
            .sortedBy { it.startAt }

    fun add(
        startAt: Instant,
        endAt: Instant,
        occupancy: EventOccupancy,
        title: String?,
        note: String?,
    ): CalendarEvent {
        val event = CalendarEvent(
            id = UUID.randomUUID().toString(),
            startAt = startAt,
            endAt = endAt,
            occupancy = occupancy,
            title = title,
            note = note,
        )
        _events.update { current -> current + event }
        return event
    }

    fun remove(eventId: String): Boolean {
        var removed = false
        _events.update { current ->
            val next = current.filterNot { it.id == eventId }
            removed = next.size != current.size
            next
        }
        return removed
    }

    private fun seedToday(): List<CalendarEvent> {
        val today = LocalDate.now(zone)
        val workStart = today.atTime(LocalTime.of(10, 0)).atZone(zone).toInstant()
        val workEnd = today.atTime(LocalTime.of(18, 0)).atZone(zone).toInstant()
        val freeStart = today.atTime(LocalTime.of(19, 0)).atZone(zone).toInstant()
        val freeEnd = today.atTime(LocalTime.of(21, 0)).atZone(zone).toInstant()
        return listOf(
            CalendarEvent(
                id = "seed-busy",
                startAt = workStart,
                endAt = workEnd,
                occupancy = EventOccupancy.BUSY,
                title = "Работа",
                note = null,
            ),
            CalendarEvent(
                id = "seed-free",
                startAt = freeStart,
                endAt = freeEnd,
                occupancy = EventOccupancy.FREE,
                title = "Свободен",
                note = "можно центр",
            ),
        )
    }
}
