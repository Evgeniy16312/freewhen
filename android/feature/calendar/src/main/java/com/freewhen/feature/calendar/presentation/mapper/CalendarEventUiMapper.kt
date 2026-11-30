package com.freewhen.feature.calendar.presentation.mapper

import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.feature.calendar.presentation.model.CalendarEventUiModel
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class CalendarEventUiMapper @Inject constructor() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun map(event: CalendarEvent): CalendarEventUiModel {
        val start = event.startAt.atZone(zone)
        val end = event.endAt.atZone(zone)
        return CalendarEventUiModel(
            id = event.id,
            timeRange = "${start.format(timeFormatter)}–${end.format(timeFormatter)}",
            title = event.title.orEmpty().ifBlank {
                when (event.occupancy) {
                    EventOccupancy.FREE -> "Свободен"
                    EventOccupancy.BUSY -> "Занят"
                }
            },
            note = event.note.orEmpty(),
            isFree = event.occupancy == EventOccupancy.FREE,
        )
    }

    fun mapList(events: List<CalendarEvent>): List<CalendarEventUiModel> =
        events.map(::map)
}
