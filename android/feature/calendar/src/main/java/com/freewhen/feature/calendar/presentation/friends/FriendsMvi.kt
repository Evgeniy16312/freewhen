package com.freewhen.feature.calendar.presentation.friends

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.ui.mvi.MviAction
import com.freewhen.ui.mvi.MviEffect
import com.freewhen.ui.mvi.MviIntent
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState

@Immutable
data class FriendUiModel(
    val id: String,
    val name: String,
    val todayHint: String,
    val grant: FriendGrant,
) {
    val isOnMyTime: Boolean get() = grant != FriendGrant.NONE
}

@Immutable
data class FriendsState(
    val friends: List<FriendUiModel> = emptyList(),
    val query: String = "",
    val status: StatusState<Unit> = StatusState.Idle,
    val isSyncing: Boolean = false,
    val errorMessage: String = "",
    val errorEpoch: Int = 0,
    val showContactsRationale: Boolean = false,
) : MviState {
    val showListShimmer: Boolean
        get() = friends.isEmpty() && (isSyncing || status is StatusState.Loading)

    val filteredFriends: List<FriendUiModel>
        get() {
            val q = query.trim()
            if (q.isEmpty()) return friends
            return friends.filter { friend ->
                friend.name.contains(q, ignoreCase = true) ||
                    friend.todayHint.contains(q, ignoreCase = true)
            }
        }

    val myTimeFriends: List<FriendUiModel>
        get() = filteredFriends.filter { it.isOnMyTime }

    val phoneContacts: List<FriendUiModel>
        get() = filteredFriends.filter { !it.isOnMyTime }
}

@Stable
sealed interface FriendsIntent : MviIntent {
    data object OnSyncClick : FriendsIntent
    data object OnContactsPermissionGranted : FriendsIntent
    data class OnContactsPermissionDenied(val permanentlyDenied: Boolean) : FriendsIntent
    data object OnConfirmContactsRationale : FriendsIntent
    data object OnDismissContactsRationale : FriendsIntent
    data class OnFriendClick(val friend: FriendUiModel) : FriendsIntent
    data class OnInviteClick(val friend: FriendUiModel) : FriendsIntent
    data class OnQueryChanged(val query: String) : FriendsIntent
    data object OnCommonWindowClick : FriendsIntent
    data class OnCommonWindowWithFriend(val friend: FriendUiModel) : FriendsIntent
}

@Stable
sealed interface FriendsAction : MviAction {
    data object SetLoading : FriendsAction
    data class SetSyncing(val syncing: Boolean) : FriendsAction
    data class SetFriends(val friends: List<FriendUiModel>) : FriendsAction
    data class SetError(val message: String) : FriendsAction
    data class SetContactsRationale(val visible: Boolean) : FriendsAction
    data class SetQuery(val query: String) : FriendsAction
}

@Stable
sealed interface FriendsEffect : MviEffect {
    data class OpenFriendCalendar(
        val friendId: String,
        val friendName: String,
        val grant: FriendGrant,
    ) : FriendsEffect

    data object RequestContactsPermission : FriendsEffect

    data class ShareInvite(
        val text: String,
        val chooserTitle: String,
    ) : FriendsEffect

    data class OpenCommonWindow(
        val preselectFriendId: String = "",
    ) : FriendsEffect
}
