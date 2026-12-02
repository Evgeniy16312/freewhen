package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.repository.CalendarRepository
import java.time.YearMonth
import javax.inject.Inject

interface ObserveMonthMarkersUseCase {
    operator fun invoke(params: ObserveMonthMarkersParams): FlowBaseErrorWrapper<List<DayMarker>>
}

data class ObserveMonthMarkersParams(
    val month: YearMonth,
    val asViewer: Boolean = false,
    val grant: FriendGrant = FriendGrant.FULL,
    val ownerUserId: String? = null,
)

class ObserveMonthMarkersUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : ObserveMonthMarkersUseCase {
    override fun invoke(params: ObserveMonthMarkersParams): FlowBaseErrorWrapper<List<DayMarker>> =
        repository.observeMonthMarkers(
            month = params.month,
            asViewer = params.asViewer,
            grant = params.grant,
            ownerUserId = params.ownerUserId,
        )
}
