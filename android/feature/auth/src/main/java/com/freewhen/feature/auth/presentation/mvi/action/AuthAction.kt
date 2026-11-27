package com.freewhen.feature.auth.presentation.mvi.action

import androidx.compose.runtime.Stable
import com.freewhen.ui.mvi.MviAction

@Stable
internal sealed interface AuthAction : MviAction {
    data class SetPhone(val value: String) : AuthAction
    data class SetCode(val value: String) : AuthAction
    data object SetCodeStep : AuthAction
    data object SetLoading : AuthAction
    data object SetSuccess : AuthAction
    data class SetError(val message: String) : AuthAction
    data object HideErrorAlert : AuthAction
}
