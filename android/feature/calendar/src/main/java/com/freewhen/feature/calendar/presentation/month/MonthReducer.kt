package com.freewhen.feature.calendar.presentation.month

import com.freewhen.domain.calendar.model.FriendGrant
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
                grant = action.grant,
                screenTitle = action.screenTitle,
            )
            is MonthAction.SetOwnerTitle -> state.copy(
                isViewer = false,
                friendId = null,
                friendName = null,
                grant = FriendGrant.FULL,
                screenTitle = action.screenTitle,
            )
            is MonthAction.SetMonth -> state.copy(month = action.month)
            is MonthAction.SetLoading ->
                if (state.model != null) {
                    state
                } else {
                    state.copy(status = StatusState.Loading)
                }
            is MonthAction.SetRefreshing -> state.copy(isRefreshing = action.refreshing)
            is MonthAction.SetModel -> state.copy(
                model = action.model,
                status = StatusState.Success(Unit),
                errorMessage = "",
            )
            is MonthAction.SetError -> state.copy(
                status = StatusState.Error(action.message),
                isRefreshing = false,
                errorMessage = action.message,
                errorEpoch = if (action.message.isBlank()) state.errorEpoch else state.errorEpoch + 1,
            )
        }
}
