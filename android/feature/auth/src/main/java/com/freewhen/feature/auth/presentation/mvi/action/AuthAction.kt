package com.freewhen.feature.auth.presentation.mvi.action

import androidx.compose.runtime.Stable
import com.freewhen.ui.mvi.MviAction

@Stable
internal sealed interface AuthAction : MviAction {
    data class SetEmail(val value: String) : AuthAction
    data class SetPassword(val value: String) : AuthAction
    data class SetDisplayName(val value: String) : AuthAction
    data class SetRegisterMode(val value: Boolean) : AuthAction
    data object SetLoading : AuthAction
    data object SetIdle : AuthAction
    data object SetSuccess : AuthAction
    data class SetError(val message: String) : AuthAction
    data object HideErrorAlert : AuthAction
}
