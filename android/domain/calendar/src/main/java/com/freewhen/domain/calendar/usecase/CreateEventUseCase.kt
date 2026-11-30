package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.domain.calendar.repository.CalendarRepository
import java.time.Instant
import javax.inject.Inject

interface CreateEventUseCase {
    operator fun invoke(params: CreateEventParams): FlowBaseErrorWrapper<CalendarEvent>
}

data class CreateEventParams(
    val startAt: Instant,
    val endAt: Instant,
    val occupancy: EventOccupancy,
    val title: String?,
    val note: String?,
    val visibility: SlotVisibility = SlotVisibility.FRIENDS,
)

class CreateEventUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : CreateEventUseCase {
    override fun invoke(params: CreateEventParams): FlowBaseErrorWrapper<CalendarEvent> =
        repository.createEvent(
            startAt = params.startAt,
            endAt = params.endAt,
            occupancy = params.occupancy,
            title = params.title,
            note = params.note,
            visibility = params.visibility,
        )
}
