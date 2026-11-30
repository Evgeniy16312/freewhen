package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.repository.CalendarRepository
import java.time.LocalDate
import javax.inject.Inject

interface ObserveDayEventsUseCase {
    operator fun invoke(params: ObserveDayEventsParams): FlowBaseErrorWrapper<List<CalendarEvent>>
}

data class ObserveDayEventsParams(
    val day: LocalDate,
)

class ObserveDayEventsUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : ObserveDayEventsUseCase {
    override fun invoke(params: ObserveDayEventsParams): FlowBaseErrorWrapper<List<CalendarEvent>> =
        repository.observeEventsForDay(params.day)
}
