package com.freewhen.feature.calendar.presentation.month

import com.freewhen.ui.mvi.Reducer
import com.freewhen.ui.mvi.StatusState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MonthReducer @Inject constructor() : Reducer<MonthAction, MonthState> {
    override fun invoke(
        action: MonthAction,
        state: MonthState,
    ): MonthState =
        when (action) {
            is MonthAction.SetViewer -> state.copy(
                isViewer = true,
                friendId = action.friendId,
                friendName = action.friendName,
                screenTitle = action.screenTitle,
            )
            is MonthAction.SetOwnerTitle -> state.copy(
                isViewer = false,
                friendId = null,
                friendName = null,
                screenTitle = action.screenTitle,
            )
            is MonthAction.SetMonth -> state.copy(month = action.month)
            is MonthAction.SetLoading -> state.copy(status = StatusState.Loading)
            is MonthAction.SetModel -> state.copy(
                model = action.model,
                status = StatusState.Success(Unit),
                errorMessage = "",
            )
            is MonthAction.SetError -> state.copy(
                status = StatusState.Error(action.message),
                errorMessage = action.message,
            )
        }
}
