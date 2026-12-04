package com.freewhen.domain.calendar.repository

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.AppNotification
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.model.MeetingParticipant
import com.freewhen.domain.calendar.model.SlotProposal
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
    val proposalBySlotId: Map<String, SlotProposal?> = emptyMap(),
    val participantCountBySlotId: Map<String, Int> = emptyMap(),
    val joinedByMeBySlotId: Map<String, Boolean> = emptyMap(),
)

data class SlotThreadSnapshot(
    val comments: List<Comment>,
    val proposals: List<SlotProposal>,
    val participants: List<MeetingParticipant>,
    val slot: CalendarEvent?,
)

interface CalendarRepository {
    fun observeMonthMarkers(
        month: YearMonth,
        asViewer: Boolean = false,
        grant: FriendGrant = FriendGrant.FULL,
        ownerUserId: String? = null,
    ): FlowBaseErrorWrapper<List<DayMarker>>

    fun observeDaySnapshot(
        day: LocalDate,
        asViewer: Boolean = false,
        grant: FriendGrant = FriendGrant.FULL,
        ownerUserId: String? = null,
    ): FlowBaseErrorWrapper<DaySnapshot>

    /**
     * Тянет события/заметки с сервера в Room.
     * [force]=true игнорирует TTL-кэш (pull-to-refresh / чужой календарь).
     */
    fun refreshOwnerCalendar(
        month: YearMonth,
        ownerUserId: String? = null,
        force: Boolean = true,
    ): FlowBaseErrorWrapper<Unit>

    fun observeEventsForDay(day: LocalDate): FlowBaseErrorWrapper<List<CalendarEvent>>

    /** События с [fromInclusive] по [toInclusive] включительно (локальная TZ). */
    fun observeEventsBetween(
        fromInclusive: LocalDate,
        toInclusive: LocalDate,
    ): FlowBaseErrorWrapper<List<CalendarEvent>>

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

    fun updateEvent(
        eventId: String,
        startAt: Instant,
        endAt: Instant,
        occupancy: EventOccupancy,
        title: String?,
        note: String?,
        visibility: SlotVisibility = SlotVisibility.FRIENDS,
    ): FlowBaseErrorWrapper<CalendarEvent>

    fun deleteEvent(eventId: String): FlowBaseErrorWrapper<Unit>

    fun observeComments(target: CommentTarget): FlowBaseErrorWrapper<List<Comment>>

    fun observeSlotThread(slotId: String): FlowBaseErrorWrapper<SlotThreadSnapshot>

    fun addComment(
        target: CommentTarget,
        body: String,
    ): FlowBaseErrorWrapper<Comment>

    fun confirmProposal(proposalId: String): FlowBaseErrorWrapper<SlotProposal>

    fun declineProposal(proposalId: String): FlowBaseErrorWrapper<SlotProposal>

    fun joinMeeting(slotId: String): FlowBaseErrorWrapper<MeetingParticipant>

    fun observeNotifications(): FlowBaseErrorWrapper<List<AppNotification>>

    fun markNotificationsRead(): FlowBaseErrorWrapper<Unit>
}
