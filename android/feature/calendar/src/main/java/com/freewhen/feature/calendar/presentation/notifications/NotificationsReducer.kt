package com.freewhen.feature.calendar.presentation.notifications

import com.freewhen.ui.mvi.Reducer
import com.freewhen.ui.mvi.StatusState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationsReducer @Inject constructor() : Reducer<NotificationsAction, NotificationsState> {
    override fun invoke(
        action: NotificationsAction,
        state: NotificationsState,
    ): NotificationsState =
        when (action) {
            NotificationsAction.SetLoading -> state.copy(status = StatusState.Loading)
            is NotificationsAction.SetItems -> state.copy(
                items = action.items,
                unreadCount = action.items.count { !it.isRead },
                status = StatusState.Success(Unit),
                errorMessage = "",
            )
            is NotificationsAction.SetError -> state.copy(
                status = StatusState.Error(action.message),
                errorMessage = action.message,
                errorEpoch = if (action.message.isBlank()) state.errorEpoch else state.errorEpoch + 1,
            )
            NotificationsAction.ShowFilterSheet -> state.copy(showFilterSheet = true)
            NotificationsAction.HideFilterSheet -> state.copy(showFilterSheet = false)
            is NotificationsAction.SetFilter -> state.copy(
                filter = action.filter,
                showFilterSheet = false,
            )
        }
}
