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
            is AuthAction.SetAllowSkip -> state.copy(allowSkipAuth = action.value)
            is AuthAction.SetLoading -> onSetLoading(state)
            is AuthAction.SetIdle -> state.copy(
                status = StatusState.Idle,
                isErrorAlertVisible = false,
            )
            is AuthAction.SetSuccess -> onSetSuccess(state)
            is AuthAction.SetError -> onSetError(action, state)
            is AuthAction.HideErrorAlert -> state.copy(isErrorAlertVisible = false)
        }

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
}
