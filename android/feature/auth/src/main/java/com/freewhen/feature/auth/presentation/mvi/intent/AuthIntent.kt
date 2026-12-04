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
        val phoneNumber: String = "",
        val profilePictureUrl: String? = null,
    ) : AuthIntent
    data class OnGoogleSignInFailure(val message: String) : AuthIntent
    data object OnGoogleSignInCancelled : AuthIntent
    data class OnEmailChange(val value: String) : AuthIntent
    data class OnPasswordChange(val value: String) : AuthIntent
    data class OnDisplayNameChange(val value: String) : AuthIntent
    data object OnToggleRegisterMode : AuthIntent
    data object OnPasswordAuthClick : AuthIntent
    data object OnDevTestClick : AuthIntent
    data object OnHideErrorAlert : AuthIntent
}
