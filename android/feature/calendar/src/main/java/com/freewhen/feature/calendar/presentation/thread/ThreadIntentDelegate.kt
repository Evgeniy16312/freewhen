package com.freewhen.feature.calendar.presentation.thread

import android.content.Context
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError
import com.freewhen.core.either.collectEither
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.usecase.AddCommentUseCase
import com.freewhen.domain.calendar.usecase.ObserveCommentsUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.mapper.CalendarUiMappers
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject

class ThreadIntentDelegate @Inject constructor(
    private val observeCommentsUseCase: ObserveCommentsUseCase,
    private val addCommentUseCase: AddCommentUseCase,
    private val mapper: CalendarUiMappers,
    @ApplicationContext private val context: Context,
) : IntentDelegate<ThreadAction, ThreadEffect>() {

    private var target: CommentTarget = CommentTarget.Day(LocalDate.now())

    fun loadDay(date: LocalDate) {
        target = CommentTarget.Day(date)
        onAction(ThreadAction.SetTitle(context.getString(R.string.calendar_day_comments)))
        observe()
    }

    fun loadSlot(slotId: String) {
        target = CommentTarget.Slot(slotId)
        onAction(ThreadAction.SetTitle(context.getString(R.string.calendar_slot_comments)))
        observe()
    }

    private fun observe() {
        launchRequest(
            key = REQUEST_OBSERVE,
            strategy = RequestStrategy.CANCEL_PREVIOUS,
        ) {
            observeCommentsUseCase(target).collectEither(
                onStart = { onAction(ThreadAction.SetLoading) },
                onLeft = { onAction(ThreadAction.SetError(mapError(it))) },
                onRight = { comments ->
                    onAction(ThreadAction.SetComments(comments.map(mapper::mapComment)))
                },
            )
        }
    }

    fun onDraftChanged(value: String) = onAction(ThreadAction.SetDraft(value))

    fun send(draft: String) {
        val body = draft.trim()
        if (body.isBlank()) return
        launchRequest(REQUEST_SEND, RequestStrategy.IGNORE_IF_RUNNING) {
            addCommentUseCase(target, body).collectEither(
                onLeft = { onAction(ThreadAction.SetError(mapError(it))) },
                onRight = { onAction(ThreadAction.SetDraft("")) },
            )
        }
    }

    fun back() = onEffect(ThreadEffect.NavigateBack)

    private fun mapError(error: BaseError): String =
        when (error) {
            is MessageError -> error.message
            is ThrowableError -> error.throwable.message
                ?: context.getString(R.string.calendar_load_error)
            else -> context.getString(R.string.calendar_load_error)
        }

    private companion object {
        const val REQUEST_OBSERVE = "thread_observe"
        const val REQUEST_SEND = "thread_send"
    }
}
