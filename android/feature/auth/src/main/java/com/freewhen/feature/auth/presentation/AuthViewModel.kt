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
    override fun handleIntent(intent: AuthIntent) {
        when (intent) {
            is AuthIntent.OnPhoneChanged -> delegate.onPhoneChanged(intent.value)
            is AuthIntent.OnCodeChanged -> delegate.onCodeChanged(intent.value)
            is AuthIntent.OnRequestCodeClick -> delegate.requestCode(viewState)
            is AuthIntent.OnVerifyClick -> delegate.verify(viewState)
            is AuthIntent.OnSkipClick -> delegate.skip()
            is AuthIntent.OnHideErrorAlert -> delegate.hideErrorAlert()
        }
    }
}
