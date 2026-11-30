package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.repository.CalendarRepository
import java.time.LocalDate
import javax.inject.Inject

interface SetDayNoteUseCase {
    operator fun invoke(
        day: LocalDate,
        note: String,
    ): FlowBaseErrorWrapper<Unit>
}

class SetDayNoteUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : SetDayNoteUseCase {
    override fun invoke(
        day: LocalDate,
        note: String,
    ): FlowBaseErrorWrapper<Unit> = repository.setDayNote(day, note)
}
