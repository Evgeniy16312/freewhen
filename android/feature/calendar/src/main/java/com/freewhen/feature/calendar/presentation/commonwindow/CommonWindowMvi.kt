package com.freewhen.feature.calendar.presentation.commonwindow

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.ui.mvi.MviAction
import com.freewhen.ui.mvi.MviEffect
import com.freewhen.ui.mvi.MviIntent
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState
import java.time.Instant

enum class CommonWindowStep {
    Picker,
    Results,
    Done,
}

@Immutable
data class CommonWindowFriendUi(
    val id: String,
    val name: String,
    val todayHint: String,
    val grant: FriendGrant,
    val selected: Boolean = false,
    val enabled: Boolean = true,
)

@Immutable
data class CommonWindowSlotUi(
    val startAt: Instant,
    val endAt: Instant,
    val durationMinutes: Int,
    val title: String,
    val subtitle: String,
    val partial: Boolean,
    val selected: Boolean = false,
)

@Immutable
data class CommonWindowState(
    val step: CommonWindowStep = CommonWindowStep.Picker,
    val friends: List<CommonWindowFriendUi> = emptyList(),
    val query: String = "",
    val windows: List<CommonWindowSlotUi> = emptyList(),
    val proposeBody: String = "",
    val showProposeSheet: Boolean = false,
    val status: StatusState<Unit> = StatusState.Idle,
    val proposing: Boolean = false,
    val errorMessage: String = "",
    val errorEpoch: Int = 0,
    val doneSummary: String = "",
) : MviState {
    val filteredFriends: List<CommonWindowFriendUi>
        get() {
            val q = query.trim()
            if (q.isEmpty()) return friends
            return friends.filter { it.name.contains(q, ignoreCase = true) }
        }

    val selectedIds: List<String>
        get() = friends.filter { it.selected && it.enabled }.map { it.id }

    val selectedCount: Int get() = selectedIds.size

    val selectedWindow: CommonWindowSlotUi?
        get() = windows.firstOrNull { it.selected } ?: windows.firstOrNull()
}

@Stable
sealed interface CommonWindowIntent : MviIntent {
    data object OnBack : CommonWindowIntent
    data class OnQueryChanged(val query: String) : CommonWindowIntent
    data class OnToggleFriend(val friendId: String) : CommonWindowIntent
    data object OnFindClick : CommonWindowIntent
    data class OnSelectWindow(val index: Int) : CommonWindowIntent
    data object OnProposeClick : CommonWindowIntent
    data object OnProposeDismiss : CommonWindowIntent
    data class OnProposeBodyChanged(val value: String) : CommonWindowIntent
    data object OnProposeConfirm : CommonWindowIntent
    data object OnOpenThread : CommonWindowIntent
    data object OnDoneToFeed : CommonWindowIntent
}

@Stable
sealed interface CommonWindowAction : MviAction {
    data object SetLoading : CommonWindowAction
    data class SetFriends(val friends: List<CommonWindowFriendUi>) : CommonWindowAction
    data class SetQuery(val query: String) : CommonWindowAction
    data class ToggleFriend(val friendId: String) : CommonWindowAction
    data class SetWindows(val windows: List<CommonWindowSlotUi>) : CommonWindowAction
    data class SelectWindow(val index: Int) : CommonWindowAction
    data class SetStep(val step: CommonWindowStep) : CommonWindowAction
    data class SetProposeSheet(val visible: Boolean) : CommonWindowAction
    data class SetProposeBody(val value: String) : CommonWindowAction
    data class SetProposing(val value: Boolean) : CommonWindowAction
    data class SetDone(val summary: String) : CommonWindowAction
    data class SetError(val message: String) : CommonWindowAction
}

@Stable
sealed interface CommonWindowEffect : MviEffect {
    data object NavigateBack : CommonWindowEffect
    data class OpenThread(val slotId: String) : CommonWindowEffect
    data object OpenFeed : CommonWindowEffect
}
