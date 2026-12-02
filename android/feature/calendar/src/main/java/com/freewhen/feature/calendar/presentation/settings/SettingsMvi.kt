package com.freewhen.feature.calendar.presentation.settings

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.ui.mvi.MviAction
import com.freewhen.ui.mvi.MviEffect
import com.freewhen.ui.mvi.MviIntent
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState

@Immutable
data class SettingsState(
    val accountLabel: String = "",
    val showDeleteConfirm: Boolean = false,
    val status: StatusState<Unit> = StatusState.Idle,
    val errorMessage: String = "",
    val appVersion: String = "",
) : MviState

@Stable
sealed interface SettingsIntent : MviIntent {
    data object OnOpenPrivacy : SettingsIntent
    data object OnDeleteClick : SettingsIntent
    data object OnDeleteDismiss : SettingsIntent
    data object OnDeleteConfirm : SettingsIntent
}

@Stable
sealed interface SettingsAction : MviAction {
    data class SetVersion(val version: String) : SettingsAction
    data class SetAccountLabel(val label: String) : SettingsAction
    data object ShowDeleteConfirm : SettingsAction
    data object HideDeleteConfirm : SettingsAction
    data object SetDeleting : SettingsAction
    data class SetError(val message: String) : SettingsAction
}

@Stable
sealed interface SettingsEffect : MviEffect {
    data class OpenUrl(val url: String) : SettingsEffect
    data object NavigateToAuth : SettingsEffect
}
