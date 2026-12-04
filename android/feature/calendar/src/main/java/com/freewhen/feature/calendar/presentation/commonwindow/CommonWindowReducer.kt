package com.freewhen.feature.calendar.presentation.commonwindow

import com.freewhen.ui.mvi.Reducer
import com.freewhen.ui.mvi.StatusState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CommonWindowReducer @Inject constructor() : Reducer<CommonWindowAction, CommonWindowState> {
    override fun invoke(
        action: CommonWindowAction,
        state: CommonWindowState,
    ): CommonWindowState =
        when (action) {
            CommonWindowAction.SetLoading -> state.copy(
                status = StatusState.Loading,
                errorMessage = "",
            )
            is CommonWindowAction.SetFriends -> state.copy(
                friends = action.friends,
                status = StatusState.Success(Unit),
            )
            is CommonWindowAction.SetQuery -> state.copy(query = action.query)
            is CommonWindowAction.ToggleFriend -> state.copy(
                friends = state.friends.map { friend ->
                    if (friend.id == action.friendId && friend.enabled) {
                        friend.copy(selected = !friend.selected)
                    } else {
                        friend
                    }
                },
            )
            is CommonWindowAction.SetWindows -> state.copy(
                windows = action.windows,
                step = CommonWindowStep.Results,
                status = StatusState.Success(Unit),
                errorMessage = "",
            )
            is CommonWindowAction.SelectWindow -> state.copy(
                windows = state.windows.mapIndexed { index, slot ->
                    slot.copy(selected = index == action.index)
                },
            )
            is CommonWindowAction.SetStep -> state.copy(step = action.step)
            is CommonWindowAction.SetProposeSheet -> state.copy(showProposeSheet = action.visible)
            is CommonWindowAction.SetProposeBody -> state.copy(proposeBody = action.value)
            is CommonWindowAction.SetProposing -> state.copy(proposing = action.value)
            is CommonWindowAction.SetDone -> state.copy(
                step = CommonWindowStep.Done,
                doneSummary = action.summary,
                showProposeSheet = false,
                proposing = false,
                status = StatusState.Success(Unit),
            )
            is CommonWindowAction.SetError -> state.copy(
                status = StatusState.Error(action.message),
                errorMessage = action.message,
                errorEpoch = if (action.message.isBlank()) state.errorEpoch else state.errorEpoch + 1,
                proposing = false,
            )
        }
}
