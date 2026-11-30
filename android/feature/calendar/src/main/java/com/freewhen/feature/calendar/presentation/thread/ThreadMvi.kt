package com.freewhen.feature.calendar.presentation.thread

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.feature.calendar.presentation.model.CommentUiModel
import com.freewhen.ui.mvi.MviAction
import com.freewhen.ui.mvi.MviEffect
import com.freewhen.ui.mvi.MviIntent
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState

@Immutable
data class ThreadState(
    val title: String = "",
    val comments: List<CommentUiModel> = emptyList(),
    val draft: String = "",
    val status: StatusState<Unit> = StatusState.Idle,
    val errorMessage: String = "",
) : MviState

@Stable
sealed interface ThreadIntent : MviIntent {
    data class OnDraftChanged(val value: String) : ThreadIntent
    data object OnSend : ThreadIntent
    data object OnBack : ThreadIntent
}

@Stable
sealed interface ThreadAction : MviAction {
    data class SetTitle(val title: String) : ThreadAction
    data object SetLoading : ThreadAction
    data class SetComments(val comments: List<CommentUiModel>) : ThreadAction
    data class SetDraft(val value: String) : ThreadAction
    data class SetError(val message: String) : ThreadAction
}

@Stable
sealed interface ThreadEffect : MviEffect {
    data object NavigateBack : ThreadEffect
}
