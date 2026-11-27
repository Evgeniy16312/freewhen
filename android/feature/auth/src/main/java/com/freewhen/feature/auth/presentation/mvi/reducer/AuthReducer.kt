package com.freewhen.feature.auth.presentation.mvi.reducer

import com.freewhen.feature.auth.presentation.mvi.action.AuthAction
import com.freewhen.feature.auth.presentation.mvi.state.AuthState
import com.freewhen.ui.mvi.Reducer
import com.freewhen.ui.mvi.StatusState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class AuthReducer @Inject constructor() : Reducer<AuthAction, AuthState> {

    override fun invoke(
        action: AuthAction,
        state: AuthState,
    ): AuthState =
        when (action) {
            is AuthAction.SetPhone -> onSetPhone(action, state)
            is AuthAction.SetCode -> onSetCode(action, state)
            is AuthAction.SetCodeStep -> onSetCodeStep(state)
            is AuthAction.SetLoading -> onSetLoading(state)
            is AuthAction.SetSuccess -> onSetSuccess(state)
            is AuthAction.SetError -> onSetError(action, state)
            is AuthAction.HideErrorAlert -> onHideErrorAlert(state)
        }

    private fun onSetPhone(
        action: AuthAction.SetPhone,
        state: AuthState,
    ): AuthState = state.copy(phone = action.value)

    private fun onSetCode(
        action: AuthAction.SetCode,
        state: AuthState,
    ): AuthState = state.copy(code = action.value)

    private fun onSetCodeStep(state: AuthState): AuthState =
        state.copy(
            isCodeStep = true,
            status = StatusState.Idle,
            isErrorAlertVisible = false,
        )

    private fun onSetLoading(state: AuthState): AuthState =
        state.copy(
            status = StatusState.Loading,
            isErrorAlertVisible = false,
        )

    private fun onSetSuccess(state: AuthState): AuthState =
        state.copy(
            status = StatusState.Success(Unit),
            isErrorAlertVisible = false,
            errorMessage = "",
        )

    private fun onSetError(
        action: AuthAction.SetError,
        state: AuthState,
    ): AuthState =
        state.copy(
            status = StatusState.Error(action.message),
            isErrorAlertVisible = true,
            errorMessage = action.message,
        )

    private fun onHideErrorAlert(state: AuthState): AuthState =
        state.copy(isErrorAlertVisible = false)
}
