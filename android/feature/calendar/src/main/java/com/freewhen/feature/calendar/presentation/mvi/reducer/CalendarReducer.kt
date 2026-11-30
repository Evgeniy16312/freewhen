package com.freewhen.feature.calendar.presentation.mvi.reducer

import com.freewhen.feature.calendar.presentation.mvi.action.CalendarAction
import com.freewhen.feature.calendar.presentation.mvi.state.CalendarState
import com.freewhen.ui.mvi.Reducer
import com.freewhen.ui.mvi.StatusState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class CalendarReducer @Inject constructor() : Reducer<CalendarAction, CalendarState> {

    override fun invoke(
        action: CalendarAction,
        state: CalendarState,
    ): CalendarState =
        when (action) {
            is CalendarAction.SetDayLabel -> onSetDayLabel(action, state)
            is CalendarAction.SetLoading -> onSetLoading(state)
            is CalendarAction.SetEvents -> onSetEvents(action, state)
            is CalendarAction.SetError -> onSetError(action, state)
            is CalendarAction.HideErrorAlert -> onHideErrorAlert(state)
        }

    private fun onSetDayLabel(
        action: CalendarAction.SetDayLabel,
        state: CalendarState,
    ): CalendarState = state.copy(dayLabel = action.label)

    private fun onSetLoading(state: CalendarState): CalendarState =
        state.copy(
            status = StatusState.Loading,
            isErrorAlertVisible = false,
        )

    private fun onSetEvents(
        action: CalendarAction.SetEvents,
        state: CalendarState,
    ): CalendarState =
        state.copy(
            status = StatusState.Success(Unit),
            events = action.events,
            isErrorAlertVisible = false,
            errorMessage = "",
        )

    private fun onSetError(
        action: CalendarAction.SetError,
        state: CalendarState,
    ): CalendarState =
        state.copy(
            status = StatusState.Error(action.message),
            isErrorAlertVisible = true,
            errorMessage = action.message,
        )

    private fun onHideErrorAlert(state: CalendarState): CalendarState =
        state.copy(isErrorAlertVisible = false)
}
