package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.repository.CalendarRepository
import com.freewhen.domain.calendar.repository.DaySnapshot
import java.time.LocalDate
import javax.inject.Inject

interface ObserveDaySnapshotUseCase {
    operator fun invoke(
        day: LocalDate,
        asViewer: Boolean = false,
        grant: FriendGrant = FriendGrant.FULL,
        ownerUserId: String? = null,
    ): FlowBaseErrorWrapper<DaySnapshot>
}

class ObserveDaySnapshotUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : ObserveDaySnapshotUseCase {
    override fun invoke(
        day: LocalDate,
        asViewer: Boolean,
        grant: FriendGrant,
        ownerUserId: String?,
    ): FlowBaseErrorWrapper<DaySnapshot> =
        repository.observeDaySnapshot(
            day = day,
            asViewer = asViewer,
            grant = grant,
            ownerUserId = ownerUserId,
        )
}
