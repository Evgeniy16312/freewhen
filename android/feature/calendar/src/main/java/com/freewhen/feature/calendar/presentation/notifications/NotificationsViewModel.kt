package com.freewhen.feature.calendar.presentation.notifications

import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    delegate: NotificationsIntentDelegate,
    reducer: NotificationsReducer,
) : MviViewModel<
    NotificationsState,
    NotificationsAction,
    NotificationsIntent,
    NotificationsEffect,
    NotificationsIntentDelegate,
    >(
    initState = NotificationsState(),
    reducer = reducer,
    delegate = delegate,
) {
    init {
        delegate.load()
    }

    override fun handleIntent(intent: NotificationsIntent) {
        when (intent) {
            NotificationsIntent.OnMarkRead -> delegate.markRead()
            NotificationsIntent.OnFilterClick -> delegate.openFilter()
            NotificationsIntent.OnFilterDismiss -> delegate.dismissFilter()
            is NotificationsIntent.OnFilterSelected -> delegate.selectFilter(intent.filter)
        }
    }
}
