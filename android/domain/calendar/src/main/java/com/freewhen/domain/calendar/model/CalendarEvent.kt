package com.freewhen.domain.calendar.model

import java.time.Instant

enum class EventOccupancy {
    FREE,
    BUSY,
}

data class CalendarEvent(
    val id: String,
    val startAt: Instant,
    val endAt: Instant,
    val occupancy: EventOccupancy,
    val title: String?,
    val note: String?,
    val visibility: SlotVisibility = SlotVisibility.FRIENDS,
)
