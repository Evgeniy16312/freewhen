package com.freewhen.feature.calendar.presentation

import com.freewhen.feature.calendar.presentation.delegates.CalendarIntentDelegate
import com.freewhen.feature.calendar.presentation.mvi.action.CalendarAction
import com.freewhen.feature.calendar.presentation.mvi.effect.CalendarEffect
import com.freewhen.feature.calendar.presentation.mvi.intent.CalendarIntent
import com.freewhen.feature.calendar.presentation.mvi.reducer.CalendarReducer
import com.freewhen.feature.calendar.presentation.mvi.state.CalendarState
import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
internal class CalendarViewModel @Inject constructor(
    delegate: CalendarIntentDelegate,
    reducer: CalendarReducer,
) : MviViewModel<
    CalendarState,
    CalendarAction,
    CalendarIntent,
    CalendarEffect,
    CalendarIntentDelegate,
>(
    initState = CalendarState(),
    reducer = reducer,
    delegate = delegate,
) {
    init {
        delegate.loadToday()
    }

    override fun handleIntent(intent: CalendarIntent) {
        when (intent) {
            is CalendarIntent.OnAddBusyClick -> delegate.addBusyBlock()
            is CalendarIntent.OnAddFreeClick -> delegate.addFreeEvening()
            is CalendarIntent.OnDeleteClick -> delegate.deleteEvent(intent.eventId)
            is CalendarIntent.OnHideErrorAlert -> delegate.hideErrorAlert()
        }
    }
}
