package com.freewhen.feature.calendar.presentation.notifications

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.feature.calendar.presentation.model.NotificationUiModel
import com.freewhen.ui.mvi.MviAction
import com.freewhen.ui.mvi.MviEffect
import com.freewhen.ui.mvi.MviIntent
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState

@Immutable
data class NotificationsState(
    val items: List<NotificationUiModel> = emptyList(),
    val unreadCount: Int = 0,
    val status: StatusState<Unit> = StatusState.Idle,
    val errorMessage: String = "",
) : MviState

@Stable
sealed interface NotificationsIntent : MviIntent {
    data object OnMarkRead : NotificationsIntent
}

@Stable
sealed interface NotificationsAction : MviAction {
    data object SetLoading : NotificationsAction
    data class SetItems(val items: List<NotificationUiModel>) : NotificationsAction
    data class SetError(val message: String) : NotificationsAction
}

@Stable
sealed interface NotificationsEffect : MviEffect
