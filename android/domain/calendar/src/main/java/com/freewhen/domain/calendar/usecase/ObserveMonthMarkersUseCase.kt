package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.repository.CalendarRepository
import java.time.YearMonth
import javax.inject.Inject

interface ObserveMonthMarkersUseCase {
    operator fun invoke(params: ObserveMonthMarkersParams): FlowBaseErrorWrapper<List<DayMarker>>
}

data class ObserveMonthMarkersParams(
    val month: YearMonth,
)

class ObserveMonthMarkersUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : ObserveMonthMarkersUseCase {
    override fun invoke(params: ObserveMonthMarkersParams): FlowBaseErrorWrapper<List<DayMarker>> =
        repository.observeMonthMarkers(params.month)
}
