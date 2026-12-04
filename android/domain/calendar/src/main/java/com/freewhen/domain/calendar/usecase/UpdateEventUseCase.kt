package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.domain.calendar.repository.CalendarRepository
import java.time.Instant
import javax.inject.Inject

interface UpdateEventUseCase {
    operator fun invoke(params: UpdateEventParams): FlowBaseErrorWrapper<CalendarEvent>
}

data class UpdateEventParams(
    val eventId: String,
    val startAt: Instant,
    val endAt: Instant,
    val occupancy: EventOccupancy,
    val title: String?,
    val note: String?,
    val visibility: SlotVisibility = SlotVisibility.FRIENDS,
)

class UpdateEventUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : UpdateEventUseCase {
    override fun invoke(params: UpdateEventParams): FlowBaseErrorWrapper<CalendarEvent> =
        repository.updateEvent(
            eventId = params.eventId,
            startAt = params.startAt,
            endAt = params.endAt,
            occupancy = params.occupancy,
            title = params.title,
            note = params.note,
            visibility = params.visibility,
        )
}
