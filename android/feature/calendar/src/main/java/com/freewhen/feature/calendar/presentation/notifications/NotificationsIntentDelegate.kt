package com.freewhen.feature.calendar.presentation.notifications

import android.content.Context
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError
import com.freewhen.core.either.collectEither
import com.freewhen.domain.calendar.usecase.MarkNotificationsReadUseCase
import com.freewhen.domain.calendar.usecase.ObserveNotificationsUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.mapper.CalendarUiMappers
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class NotificationsIntentDelegate @Inject constructor(
    private val observeNotificationsUseCase: ObserveNotificationsUseCase,
    private val markNotificationsReadUseCase: MarkNotificationsReadUseCase,
    private val mapper: CalendarUiMappers,
    @ApplicationContext private val context: Context,
) : IntentDelegate<NotificationsAction, NotificationsEffect>() {

    fun load() {
        launchRequest(
            key = REQUEST_OBSERVE,
            strategy = RequestStrategy.CANCEL_PREVIOUS,
        ) {
            observeNotificationsUseCase().collectEither(
                onStart = { onAction(NotificationsAction.SetLoading) },
                onLeft = { onAction(NotificationsAction.SetError(mapError(it))) },
                onRight = { list ->
                    onAction(NotificationsAction.SetItems(list.map(mapper::mapNotification)))
                },
            )
        }
    }

    fun markRead() {
        launchRequest(REQUEST_MARK, RequestStrategy.IGNORE_IF_RUNNING) {
            markNotificationsReadUseCase().collectEither(
                onLeft = { onAction(NotificationsAction.SetError(mapError(it))) },
                onRight = {},
            )
        }
    }

    fun openFilter() = onAction(NotificationsAction.ShowFilterSheet)

    fun dismissFilter() = onAction(NotificationsAction.HideFilterSheet)

    fun selectFilter(filter: NotificationsFilter) = onAction(NotificationsAction.SetFilter(filter))

    private fun mapError(error: BaseError): String =
        when (error) {
            is MessageError -> error.message
            is ThrowableError -> error.throwable.message
                ?: context.getString(R.string.calendar_load_error)
            else -> context.getString(R.string.calendar_load_error)
        }

    private companion object {
        const val REQUEST_OBSERVE = "notifications_observe"
        const val REQUEST_MARK = "notifications_mark"
    }
}
