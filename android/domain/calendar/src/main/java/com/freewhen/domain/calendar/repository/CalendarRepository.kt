package com.freewhen.domain.calendar.repository

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.model.SlotVisibility
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

data class DaySnapshot(
    val note: String,
    val events: List<CalendarEvent>,
    val commentCountBySlotId: Map<String, Int>,
    val dayCommentCount: Int,
    val commentsAllowedBySlotId: Map<String, Boolean> = emptyMap(),
)

interface CalendarRepository {
    fun observeMonthMarkers(
        month: YearMonth,
        asViewer: Boolean = false,
        grant: FriendGrant = FriendGrant.FULL,
    ): FlowBaseErrorWrapper<List<DayMarker>>

    fun observeDaySnapshot(
        day: LocalDate,
        asViewer: Boolean = false,
        grant: FriendGrant = FriendGrant.FULL,
    ): FlowBaseErrorWrapper<DaySnapshot>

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
        visibility: SlotVisibility = SlotVisibility.FRIENDS,
    ): FlowBaseErrorWrapper<CalendarEvent>

    fun deleteEvent(eventId: String): FlowBaseErrorWrapper<Unit>

    fun observeComments(target: CommentTarget): FlowBaseErrorWrapper<List<Comment>>

    fun addComment(
        target: CommentTarget,
        body: String,
    ): FlowBaseErrorWrapper<Comment>
}
