package com.freewhen.feature.calendar.presentation.friends

import com.freewhen.ui.mvi.Reducer
import com.freewhen.ui.mvi.StatusState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FriendsReducer @Inject constructor() : Reducer<FriendsAction, FriendsState> {
    override fun invoke(
        action: FriendsAction,
        state: FriendsState,
    ): FriendsState =
        when (action) {
            FriendsAction.SetLoading -> state.copy(status = StatusState.Loading)
            is FriendsAction.SetSyncing -> state.copy(
                isSyncing = action.syncing,
                errorMessage = if (action.syncing) "" else state.errorMessage,
            )
            is FriendsAction.SetFriends -> state.copy(
                friends = action.friends,
                status = StatusState.Success(Unit),
                errorMessage = "",
                showContactsRationale = false,
            )
            is FriendsAction.SetError -> state.copy(
                status = StatusState.Error(action.message),
                errorMessage = action.message,
                errorEpoch = if (action.message.isBlank()) state.errorEpoch else state.errorEpoch + 1,
                isSyncing = false,
                showContactsRationale = false,
            )
            is FriendsAction.SetContactsRationale -> state.copy(
                showContactsRationale = action.visible,
            )
            is FriendsAction.SetQuery -> state.copy(query = action.query)
        }
}
