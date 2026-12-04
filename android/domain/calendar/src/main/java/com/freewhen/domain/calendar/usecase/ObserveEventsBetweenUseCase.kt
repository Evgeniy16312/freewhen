package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.repository.CalendarRepository
import java.time.LocalDate
import javax.inject.Inject

interface ObserveEventsBetweenUseCase {
    operator fun invoke(params: ObserveEventsBetweenParams): FlowBaseErrorWrapper<List<CalendarEvent>>
}

data class ObserveEventsBetweenParams(
    val fromInclusive: LocalDate,
    val toInclusive: LocalDate,
)

class ObserveEventsBetweenUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : ObserveEventsBetweenUseCase {
    override fun invoke(params: ObserveEventsBetweenParams): FlowBaseErrorWrapper<List<CalendarEvent>> =
        repository.observeEventsBetween(params.fromInclusive, params.toInclusive)
}
