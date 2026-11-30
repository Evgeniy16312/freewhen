package com.freewhen.domain.calendar.repository

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.EventOccupancy
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

data class DaySnapshot(
    val note: String,
    val events: List<CalendarEvent>,
    val commentCountBySlotId: Map<String, Int>,
    val dayCommentCount: Int,
)

interface CalendarRepository {
    fun observeMonthMarkers(month: YearMonth): FlowBaseErrorWrapper<List<DayMarker>>

    fun observeDaySnapshot(day: LocalDate): FlowBaseErrorWrapper<DaySnapshot>

    fun observeEventsForDay(day: LocalDate): FlowBaseErrorWrapper<List<CalendarEvent>>

    fun observeDayNote(day: LocalDate): FlowBaseErrorWrapper<String>

    fun setDayNote(
        day: LocalDate,
        note: String,
    ): FlowBaseErrorWrapper<Unit>

    fun createEvent(
        startAt: Instant,
        endAt: Instant,
        occupancy: EventOccupancy,
        title: String?,
        note: String?,
    ): FlowBaseErrorWrapper<CalendarEvent>

    fun deleteEvent(eventId: String): FlowBaseErrorWrapper<Unit>

    fun observeComments(target: CommentTarget): FlowBaseErrorWrapper<List<Comment>>

    fun addComment(
        target: CommentTarget,
        body: String,
    ): FlowBaseErrorWrapper<Comment>
}
