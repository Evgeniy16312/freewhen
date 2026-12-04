package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.repository.CalendarRepository
import java.time.YearMonth
import javax.inject.Inject

interface RefreshCalendarUseCase {
    operator fun invoke(params: RefreshCalendarParams): FlowBaseErrorWrapper<Unit>
}

data class RefreshCalendarParams(
    val month: YearMonth,
    val ownerUserId: String? = null,
    val force: Boolean = true,
)

class RefreshCalendarUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : RefreshCalendarUseCase {
    override fun invoke(params: RefreshCalendarParams): FlowBaseErrorWrapper<Unit> =
        repository.refreshOwnerCalendar(
            month = params.month,
            ownerUserId = params.ownerUserId,
            force = params.force,
        )
}
