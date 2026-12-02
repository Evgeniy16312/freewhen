package com.freewhen.data.remote.mapper

import com.freewhen.data.remote.api.EventDto
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.SlotVisibility
import java.time.Instant

object EventDtoMapper {

    fun toDomain(dto: EventDto): CalendarEvent =
        CalendarEvent(
            id = dto.id,
            startAt = Instant.parse(dto.startAt),
            endAt = Instant.parse(dto.endAt),
            occupancy = occupancyFromApi(dto.occupancy),
            title = dto.title.takeIf { it.isNotBlank() },
            note = dto.note.takeIf { it.isNotBlank() },
            visibility = visibilityFromApi(dto.visibility),
        )

    fun occupancyToApi(value: EventOccupancy): String =
        when (value) {
            EventOccupancy.FREE -> "free"
            EventOccupancy.BUSY -> "busy"
            EventOccupancy.MEETING -> "meeting"
        }

    fun visibilityToApi(value: SlotVisibility): String =
        when (value) {
            SlotVisibility.FRIENDS -> "friends"
            SlotVisibility.FREE_BUSY -> "free_busy"
            SlotVisibility.PRIVATE -> "private"
        }

    private fun occupancyFromApi(raw: String): EventOccupancy =
        when (raw.lowercase()) {
            "busy" -> EventOccupancy.BUSY
            "meeting" -> EventOccupancy.MEETING
            else -> EventOccupancy.FREE
        }

    private fun visibilityFromApi(raw: String): SlotVisibility =
        when (raw.lowercase()) {
            "free_busy" -> SlotVisibility.FREE_BUSY
            "private" -> SlotVisibility.PRIVATE
            else -> SlotVisibility.FRIENDS
        }
}
