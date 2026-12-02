package com.freewhen.feature.auth.presentation.mvi.action

import androidx.compose.runtime.Stable
import com.freewhen.ui.mvi.MviAction

@Stable
internal sealed interface AuthAction : MviAction {
    data class SetAllowSkip(val value: Boolean) : AuthAction
    data object SetLoading : AuthAction
    data object SetIdle : AuthAction
    data object SetSuccess : AuthAction
    data class SetError(val message: String) : AuthAction
    data object HideErrorAlert : AuthAction
}
