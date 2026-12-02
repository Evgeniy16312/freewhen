package com.freewhen.feature.auth.presentation.mvi.intent

import androidx.compose.runtime.Stable
import com.freewhen.ui.mvi.MviIntent

@Stable
internal sealed interface AuthIntent : MviIntent {
    data object OnGoogleSignInClick : AuthIntent
    data class OnGoogleSignInSuccess(
        val idToken: String,
        val email: String,
        val displayName: String,
    ) : AuthIntent
    data class OnGoogleSignInFailure(val message: String) : AuthIntent
    data object OnGoogleSignInCancelled : AuthIntent
    data object OnSkipClick : AuthIntent
    data object OnHideErrorAlert : AuthIntent
}
