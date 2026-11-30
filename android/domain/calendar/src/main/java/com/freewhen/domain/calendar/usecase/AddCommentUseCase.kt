package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.repository.CalendarRepository
import javax.inject.Inject

interface AddCommentUseCase {
    operator fun invoke(
        target: CommentTarget,
        body: String,
    ): FlowBaseErrorWrapper<Comment>
}

class AddCommentUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : AddCommentUseCase {
    override fun invoke(
        target: CommentTarget,
        body: String,
    ): FlowBaseErrorWrapper<Comment> = repository.addComment(target, body)
}
