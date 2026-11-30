package com.freewhen.feature.auth.presentation.mvi.intent

import androidx.compose.runtime.Stable
import com.freewhen.ui.mvi.MviIntent

@Stable
internal sealed interface AuthIntent : MviIntent {
    data class OnPhoneChanged(val value: String) : AuthIntent
    data class OnCodeChanged(val value: String) : AuthIntent
    data object OnRequestCodeClick : AuthIntent
    data object OnVerifyClick : AuthIntent
    data object OnSkipClick : AuthIntent
    data object OnHideErrorAlert : AuthIntent
}
