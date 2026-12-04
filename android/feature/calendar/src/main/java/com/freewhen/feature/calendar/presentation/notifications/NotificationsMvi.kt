package com.freewhen.feature.calendar.presentation.notifications

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.feature.calendar.presentation.model.NotificationKind
import com.freewhen.feature.calendar.presentation.model.NotificationUiModel
import com.freewhen.ui.mvi.MviAction
import com.freewhen.ui.mvi.MviEffect
import com.freewhen.ui.mvi.MviIntent
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState

enum class NotificationsFilter {
    ALL,
    UNREAD,
    PROPOSALS,
    MEETINGS,
}

@Immutable
data class NotificationsState(
    val items: List<NotificationUiModel> = emptyList(),
    val unreadCount: Int = 0,
    val filter: NotificationsFilter = NotificationsFilter.ALL,
    val showFilterSheet: Boolean = false,
    val status: StatusState<Unit> = StatusState.Idle,
    val errorMessage: String = "",
    val errorEpoch: Int = 0,
) : MviState {
    val filteredItems: List<NotificationUiModel>
        get() = items.filter { item ->
            when (filter) {
                NotificationsFilter.ALL -> true
                NotificationsFilter.UNREAD -> !item.isRead
                NotificationsFilter.PROPOSALS -> item.kind == NotificationKind.PROPOSAL
                NotificationsFilter.MEETINGS -> item.kind == NotificationKind.MEETING
            }
        }

    val hasActiveFilter: Boolean
        get() = filter != NotificationsFilter.ALL
}

@Stable
sealed interface NotificationsIntent : MviIntent {
    data object OnMarkRead : NotificationsIntent
    data object OnFilterClick : NotificationsIntent
    data object OnFilterDismiss : NotificationsIntent
    data class OnFilterSelected(val filter: NotificationsFilter) : NotificationsIntent
}

@Stable
sealed interface NotificationsAction : MviAction {
    data object SetLoading : NotificationsAction
    data class SetItems(val items: List<NotificationUiModel>) : NotificationsAction
    data class SetError(val message: String) : NotificationsAction
    data object ShowFilterSheet : NotificationsAction
    data object HideFilterSheet : NotificationsAction
    data class SetFilter(val filter: NotificationsFilter) : NotificationsAction
}

@Stable
sealed interface NotificationsEffect : MviEffect
