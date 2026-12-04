package com.freewhen.feature.calendar.presentation.thread

import com.freewhen.ui.mvi.Reducer
import com.freewhen.ui.mvi.StatusState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ThreadReducer @Inject constructor() : Reducer<ThreadAction, ThreadState> {
    override fun invoke(
        action: ThreadAction,
        state: ThreadState,
    ): ThreadState =
        when (action) {
            is ThreadAction.SetTitle -> state.copy(title = action.title)
            ThreadAction.SetLoading -> state.copy(status = StatusState.Loading)
            is ThreadAction.SetComments -> state.copy(
                comments = action.comments,
                proposals = emptyList(),
                participants = emptyList(),
                canJoin = false,
                joinedByMe = false,
                status = StatusState.Success(Unit),
                errorMessage = "",
            )
            is ThreadAction.SetSlotThread -> state.copy(
                title = action.headerTitle.ifBlank { state.title },
                slotContextMeta = action.contextMeta,
                slotContextTitle = action.contextTitle,
                comments = action.comments,
                proposals = action.proposals,
                participants = action.participants,
                canJoin = action.canJoin,
                joinedByMe = action.joinedByMe,
                isSlotThread = true,
                status = StatusState.Success(Unit),
                errorMessage = "",
            )
            ThreadAction.MarkSlotThread -> state.copy(isSlotThread = true)
            is ThreadAction.SetDraft -> state.copy(draft = action.value)
            is ThreadAction.SetError -> state.copy(
                status = StatusState.Error(action.message),
                errorMessage = action.message,
                errorEpoch = if (action.message.isBlank()) state.errorEpoch else state.errorEpoch + 1,
            )
        }
}
