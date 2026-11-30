package com.freewhen.feature.calendar.presentation.month

import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class MonthViewModel @Inject constructor(
    delegate: MonthIntentDelegate,
    reducer: MonthReducer,
) : MviViewModel<MonthState, MonthAction, MonthIntent, MonthEffect, MonthIntentDelegate>(
    initState = MonthState(),
    reducer = reducer,
    delegate = delegate,
) {
    init {
        delegate.load(YearMonth.now())
    }

    override fun handleIntent(intent: MonthIntent) {
        when (intent) {
            MonthIntent.OnPrevMonth -> delegate.prev(viewState.month)
            MonthIntent.OnNextMonth -> delegate.next(viewState.month)
            MonthIntent.OnTodayClick -> delegate.today()
            is MonthIntent.OnDayClick -> delegate.openDay(intent.date)
        }
    }
}
