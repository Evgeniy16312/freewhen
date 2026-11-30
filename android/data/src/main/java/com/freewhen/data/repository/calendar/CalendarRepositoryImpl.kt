package com.freewhen.data.repository.calendar

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.data.local.CalendarLocalDataSource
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
import com.freewhen.domain.calendar.repository.CalendarRepository
import com.freewhen.domain.calendar.repository.DaySnapshot
import com.freewhen.domain.calendar.repository.SlotThreadSnapshot
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarRepositoryImpl @Inject constructor(
    private val local: CalendarLocalDataSource,
) : CalendarRepository {

    private val zone = ZoneId.systemDefault()

    override fun observeMonthMarkers(
        month: YearMonth,
        asViewer: Boolean,
        grant: FriendGrant,
    ): FlowBaseErrorWrapper<List<DayMarker>> =
        seededFlow {
            local.observeMonthMarkers(month, asViewer, grant).map { Either.Right(it) }
        }

    override fun observeDaySnapshot(
        day: LocalDate,
        asViewer: Boolean,
        grant: FriendGrant,
    ): FlowBaseErrorWrapper<DaySnapshot> =
        seededFlow {
            local.observeDaySnapshot(day, asViewer, grant).map { Either.Right(it) }
        }

    override fun observeEventsForDay(day: LocalDate): FlowBaseErrorWrapper<List<CalendarEvent>> =
        seededFlow {
            val dayStart = day.atStartOfDay(zone).toInstant()
            val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant()
            local.observeSlotsBetween(dayStart, dayEnd).map { Either.Right(it) }
        }

    override fun observeDayNote(day: LocalDate): FlowBaseErrorWrapper<String> =
        seededFlow {
            local.observeNote(day).map { Either.Right(it) }
        }

    override fun setDayNote(
        day: LocalDate,
        note: String,
    ): FlowBaseErrorWrapper<Unit> = flow {
        local.ensureSeeded()
        local.setNote(day, note)
        emit(Either.Right(Unit))
    }

    override fun createEvent(
        startAt: Instant,
        endAt: Instant,
        occupancy: EventOccupancy,
        title: String?,
        note: String?,
        visibility: SlotVisibility,
    ): FlowBaseErrorWrapper<CalendarEvent> = flow {
        if (!endAt.isAfter(startAt)) {
            emit(Either.Left(MessageError("Конец должен быть позже начала")))
            return@flow
        }
        if (occupancy == EventOccupancy.MEETING) {
            emit(Either.Left(MessageError("Встречу создают подтверждением предложения")))
            return@flow
        }
        local.ensureSeeded()
        emit(
            Either.Right(
                local.addEvent(
                    startAt = startAt,
                    endAt = endAt,
                    occupancy = occupancy,
                    title = title,
                    note = note,
                    visibility = visibility,
                ),
            ),
        )
    }

    override fun deleteEvent(eventId: String): FlowBaseErrorWrapper<Unit> = flow {
        local.ensureSeeded()
        if (!local.removeEvent(eventId)) {
            emit(Either.Left(MessageError("Событие не найдено")))
        } else {
            emit(Either.Right(Unit))
        }
    }

    override fun observeComments(target: CommentTarget): FlowBaseErrorWrapper<List<Comment>> =
        seededFlow {
            local.observeComments(target).map { Either.Right(it) }
        }

    override fun observeSlotThread(slotId: String): FlowBaseErrorWrapper<SlotThreadSnapshot> =
        seededFlow {
            local.observeSlotThread(slotId).map { Either.Right(it) }
        }

    override fun addComment(
        target: CommentTarget,
        body: String,
    ): FlowBaseErrorWrapper<Comment> = flow {
        if (body.isBlank()) {
            emit(Either.Left(MessageError("Введите текст комментария")))
            return@flow
        }
        local.ensureSeeded()
        emit(Either.Right(local.addComment(target, body)))
    }

    override fun confirmProposal(proposalId: String): FlowBaseErrorWrapper<SlotProposal> = flow {
        local.ensureSeeded()
        runCatching { local.confirmProposal(proposalId) }
            .onSuccess { emit(Either.Right(it)) }
            .onFailure { emit(Either.Left(MessageError(it.message ?: "Не удалось подтвердить"))) }
    }

    override fun declineProposal(proposalId: String): FlowBaseErrorWrapper<SlotProposal> = flow {
        local.ensureSeeded()
        runCatching { local.declineProposal(proposalId) }
            .onSuccess { emit(Either.Right(it)) }
            .onFailure { emit(Either.Left(MessageError(it.message ?: "Не удалось отклонить"))) }
    }

    override fun joinMeeting(slotId: String): FlowBaseErrorWrapper<MeetingParticipant> = flow {
        local.ensureSeeded()
        runCatching { local.joinMeeting(slotId) }
            .onSuccess { emit(Either.Right(it)) }
            .onFailure { emit(Either.Left(MessageError(it.message ?: "Не удалось присоединиться"))) }
    }

    override fun observeNotifications(): FlowBaseErrorWrapper<List<AppNotification>> =
        seededFlow {
            local.observeNotifications().map { Either.Right(it) }
        }

    override fun markNotificationsRead(): FlowBaseErrorWrapper<Unit> = flow {
        local.ensureSeeded()
        local.markNotificationsRead()
        emit(Either.Right(Unit))
    }

    private fun <T> seededFlow(
        block: () -> FlowBaseErrorWrapper<T>,
    ): FlowBaseErrorWrapper<T> = flow {
        local.ensureSeeded()
        block().collect { emit(it) }
    }
}
