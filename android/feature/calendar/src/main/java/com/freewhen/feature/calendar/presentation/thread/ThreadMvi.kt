package com.freewhen.feature.calendar.presentation.thread

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.feature.calendar.presentation.model.CommentUiModel
import com.freewhen.feature.calendar.presentation.model.ParticipantUiModel
import com.freewhen.feature.calendar.presentation.model.ProposalUiModel
import com.freewhen.ui.mvi.MviAction
import com.freewhen.ui.mvi.MviEffect
import com.freewhen.ui.mvi.MviIntent
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState

@Immutable
data class ThreadState(
    val title: String = "",
    val slotContextMeta: String = "",
    val slotContextTitle: String = "",
    val comments: List<CommentUiModel> = emptyList(),
    val proposals: List<ProposalUiModel> = emptyList(),
    val participants: List<ParticipantUiModel> = emptyList(),
    val isSlotThread: Boolean = false,
    val canJoin: Boolean = false,
    val joinedByMe: Boolean = false,
    val draft: String = "",
    val status: StatusState<Unit> = StatusState.Idle,
    val errorMessage: String = "",
    val errorEpoch: Int = 0,
) : MviState

@Stable
sealed interface ThreadIntent : MviIntent {
    data class OnDraftChanged(val value: String) : ThreadIntent
    data object OnSend : ThreadIntent
    data object OnBack : ThreadIntent
    data class OnConfirmProposal(val proposalId: String) : ThreadIntent
    data class OnDeclineProposal(val proposalId: String) : ThreadIntent
    data object OnJoinMeeting : ThreadIntent
}

@Stable
sealed interface ThreadAction : MviAction {
    data class SetTitle(val title: String) : ThreadAction
    data object SetLoading : ThreadAction
    data class SetComments(val comments: List<CommentUiModel>) : ThreadAction
    data class SetSlotThread(
        val comments: List<CommentUiModel>,
        val proposals: List<ProposalUiModel>,
        val participants: List<ParticipantUiModel>,
        val canJoin: Boolean,
        val joinedByMe: Boolean,
        val contextMeta: String = "",
        val contextTitle: String = "",
        val headerTitle: String = "",
    ) : ThreadAction
    data class SetDraft(val value: String) : ThreadAction
    data class SetError(val message: String) : ThreadAction
    data object MarkSlotThread : ThreadAction
}

@Stable
sealed interface ThreadEffect : MviEffect {
    data object NavigateBack : ThreadEffect
}
