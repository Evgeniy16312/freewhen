package com.freewhen.feature.auth.presentation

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
) : MviViewModel<
    AuthState,
    AuthAction,
    AuthIntent,
    AuthEffect,
    AuthIntentDelegate,
>(
    initState = AuthState(),
    reducer = reducer,
    delegate = delegate,
) {
    init {
        delegate.bootstrap()
    }

    override fun handleIntent(intent: AuthIntent) {
        when (intent) {
            is AuthIntent.OnGoogleSignInClick -> delegate.onGoogleSignInClick()
            is AuthIntent.OnGoogleSignInSuccess ->
                delegate.onGoogleSignInSuccess(
                    idToken = intent.idToken,
                    email = intent.email,
                    displayName = intent.displayName,
                )
            is AuthIntent.OnGoogleSignInFailure ->
                delegate.onGoogleSignInFailure(intent.message)
            is AuthIntent.OnGoogleSignInCancelled -> delegate.onGoogleSignInCancelled()
            is AuthIntent.OnSkipClick -> delegate.skip()
            is AuthIntent.OnHideErrorAlert -> delegate.hideErrorAlert()
        }
    }
}
