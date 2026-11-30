package com.freewhen.data.repository.calendar

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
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
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarRepositoryImpl @Inject constructor(
    private val store: InMemoryCalendarStore,
) : CalendarRepository {

    override fun observeMonthMarkers(month: YearMonth): FlowBaseErrorWrapper<List<DayMarker>> =
        combine(store.events, store.comments) { _, _ ->
            Either.Right(store.markersForMonth(month))
        }

    override fun observeDaySnapshot(day: LocalDate): FlowBaseErrorWrapper<DaySnapshot> =
        combine(store.events, store.dayNotes, store.comments) { _, _, comments ->
            val events = store.eventsForDay(day)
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
                    note = store.noteForDay(day),
                    events = events,
                    commentCountBySlotId = counts,
                    dayCommentCount = dayCount,
                ),
            )
        }

    override fun observeEventsForDay(day: LocalDate): FlowBaseErrorWrapper<List<CalendarEvent>> =
        store.events.map { Either.Right(store.eventsForDay(day)) }

    override fun observeDayNote(day: LocalDate): FlowBaseErrorWrapper<String> =
        store.dayNotes.map { Either.Right(store.noteForDay(day)) }

    override fun setDayNote(
        day: LocalDate,
        note: String,
    ): FlowBaseErrorWrapper<Unit> = flow {
        store.setNote(day, note)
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
        emit(
            Either.Right(
                store.addEvent(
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
        if (!store.removeEvent(eventId)) {
            emit(Either.Left(MessageError("Событие не найдено")))
        } else {
            emit(Either.Right(Unit))
        }
    }

    override fun observeComments(target: CommentTarget): FlowBaseErrorWrapper<List<Comment>> =
        store.comments.map { Either.Right(store.commentsFor(target)) }

    override fun addComment(
        target: CommentTarget,
        body: String,
    ): FlowBaseErrorWrapper<Comment> = flow {
        if (body.isBlank()) {
            emit(Either.Left(MessageError("Введите текст комментария")))
            return@flow
        }
        emit(Either.Right(store.addComment(target, body)))
    }
}
