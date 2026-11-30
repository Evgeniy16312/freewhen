package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.repository.CalendarRepository
import javax.inject.Inject

interface ObserveCommentsUseCase {
    operator fun invoke(target: CommentTarget): FlowBaseErrorWrapper<List<Comment>>
}

class ObserveCommentsUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : ObserveCommentsUseCase {
    override fun invoke(target: CommentTarget): FlowBaseErrorWrapper<List<Comment>> =
        repository.observeComments(target)
}
