package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.repository.CalendarRepository
import javax.inject.Inject

interface DeleteEventUseCase {
    operator fun invoke(params: DeleteEventParams): FlowBaseErrorWrapper<Unit>
}

data class DeleteEventParams(
    val eventId: String,
)

class DeleteEventUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : DeleteEventUseCase {
    override fun invoke(params: DeleteEventParams): FlowBaseErrorWrapper<Unit> =
        repository.deleteEvent(params.eventId)
}
