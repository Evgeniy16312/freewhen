package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.repository.CalendarRepository
import java.time.LocalDate
import javax.inject.Inject

interface ObserveDayNoteUseCase {
    operator fun invoke(day: LocalDate): FlowBaseErrorWrapper<String>
}

class ObserveDayNoteUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : ObserveDayNoteUseCase {
    override fun invoke(day: LocalDate): FlowBaseErrorWrapper<String> =
        repository.observeDayNote(day)
}
