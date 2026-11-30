package com.freewhen.data.repository.calendar

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.data.local.CalendarLocalDataSource
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.repository.CalendarRepository
import com.freewhen.domain.calendar.repository.DaySnapshot
import kotlinx.coroutines.flow.combine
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

    override fun observeMonthMarkers(month: YearMonth): FlowBaseErrorWrapper<List<DayMarker>> =
        seededFlow {
            local.observeMonthMarkers(month).map { Either.Right(it) }
        }

    override fun observeDaySnapshot(day: LocalDate): FlowBaseErrorWrapper<DaySnapshot> =
        seededFlow {
            val dayStart = day.atStartOfDay(zone).toInstant()
            val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant()
            combine(
                local.observeSlotsBetween(dayStart, dayEnd),
                local.observeNote(day),
                local.observeAllComments(),
            ) { events, note, comments ->
                val counts = events.associate { event ->
                    event.id to comments.count { comment ->
                        when (val target = comment.target) {
                            is CommentTarget.Slot -> target.slotId == event.id
                            is CommentTarget.Day -> false
                        }
                    }
                }
                val dayCount = comments.count { comment ->
                    when (val target = comment.target) {
                        is CommentTarget.Day -> target.date == day
                        is CommentTarget.Slot -> false
                    }
                }
                Either.Right(
                    DaySnapshot(
                        note = note,
                        events = events,
                        commentCountBySlotId = counts,
                        dayCommentCount = dayCount,
                    ),
                )
            }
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
    ): FlowBaseErrorWrapper<CalendarEvent> = flow {
        if (!endAt.isAfter(startAt)) {
            emit(Either.Left(MessageError("Конец должен быть позже начала")))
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

    private fun <T> seededFlow(
        block: () -> FlowBaseErrorWrapper<T>,
    ): FlowBaseErrorWrapper<T> = flow {
        local.ensureSeeded()
        block().collect { emit(it) }
    }
}
