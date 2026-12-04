package com.freewhen.feature.auth.presentation

import com.freewhen.domain.auth.model.AuthEnvironment
import com.freewhen.feature.auth.presentation.delegates.AuthIntentDelegate
import com.freewhen.feature.auth.presentation.mvi.action.AuthAction
import com.freewhen.feature.auth.presentation.mvi.effect.AuthEffect
import com.freewhen.feature.auth.presentation.mvi.intent.AuthIntent
import com.freewhen.feature.auth.presentation.mvi.reducer.AuthReducer
import com.freewhen.feature.auth.presentation.mvi.state.AuthState
import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
internal class AuthViewModel @Inject constructor(
    delegate: AuthIntentDelegate,
    reducer: AuthReducer,
    authEnvironment: AuthEnvironment,
) : MviViewModel<
    AuthState,
    AuthAction,
    AuthIntent,
    AuthEffect,
    AuthIntentDelegate,
>(
    initState = AuthState(allowDevTestLogin = authEnvironment.allowSkipAuth),
    reducer = reducer,
    delegate = delegate,
) {
    override fun handleIntent(intent: AuthIntent) {
        when (intent) {
            is AuthIntent.OnGoogleSignInClick -> delegate.onGoogleSignInClick()
            is AuthIntent.OnGoogleSignInSuccess ->
                delegate.onGoogleSignInSuccess(
                    idToken = intent.idToken,
                    email = intent.email,
                    displayName = intent.displayName,
                    phoneNumber = intent.phoneNumber,
                    profilePictureUrl = intent.profilePictureUrl,
                )
            is AuthIntent.OnGoogleSignInFailure ->
                delegate.onGoogleSignInFailure(intent.message)
            is AuthIntent.OnGoogleSignInCancelled -> delegate.onGoogleSignInCancelled()
            is AuthIntent.OnEmailChange -> delegate.onEmailChange(intent.value)
            is AuthIntent.OnPasswordChange -> delegate.onPasswordChange(intent.value)
            is AuthIntent.OnDisplayNameChange -> delegate.onDisplayNameChange(intent.value)
            is AuthIntent.OnToggleRegisterMode ->
                delegate.toggleRegisterMode(viewState.isRegisterMode)
            is AuthIntent.OnPasswordAuthClick -> delegate.onPasswordAuth(viewState)
            is AuthIntent.OnDevTestClick -> delegate.onDevTestClick()
            is AuthIntent.OnHideErrorAlert -> delegate.hideErrorAlert()
        }
    }
}
