package com.freewhen.data.repository.calendar

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.repository.CalendarRepository
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarRepositoryImpl @Inject constructor(
    private val store: InMemoryCalendarStore,
) : CalendarRepository {

    override fun observeEventsForDay(day: LocalDate): FlowBaseErrorWrapper<List<CalendarEvent>> =
        store.events.map { Either.Right(store.eventsForDay(day)) }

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
        val created = store.add(
            startAt = startAt,
            endAt = endAt,
            occupancy = occupancy,
            title = title,
            note = note,
        )
        emit(Either.Right(created))
    }

    override fun deleteEvent(eventId: String): FlowBaseErrorWrapper<Unit> = flow {
        if (!store.remove(eventId)) {
            emit(Either.Left(MessageError("Событие не найдено")))
        } else {
            emit(Either.Right(Unit))
        }
    }
}
