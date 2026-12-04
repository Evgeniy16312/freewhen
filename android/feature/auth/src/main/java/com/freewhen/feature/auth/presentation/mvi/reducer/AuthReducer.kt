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
            is AuthAction.SetEmail -> state.copy(email = action.value)
            is AuthAction.SetPassword -> state.copy(password = action.value)
            is AuthAction.SetDisplayName -> state.copy(displayName = action.value)
            is AuthAction.SetRegisterMode -> state.copy(
                isRegisterMode = action.value,
                isErrorAlertVisible = false,
                errorMessage = "",
            )
            is AuthAction.SetLoading -> state.copy(
                status = StatusState.Loading,
                isErrorAlertVisible = false,
            )
            is AuthAction.SetIdle -> state.copy(
                status = StatusState.Idle,
                isErrorAlertVisible = false,
            )
            is AuthAction.SetSuccess -> state.copy(
                status = StatusState.Success(Unit),
                isErrorAlertVisible = false,
                errorMessage = "",
            )
            is AuthAction.SetError -> state.copy(
                status = StatusState.Error(action.message),
                isErrorAlertVisible = true,
                errorMessage = action.message,
                errorEpoch = state.errorEpoch + 1,
            )
            is AuthAction.HideErrorAlert -> state.copy(isErrorAlertVisible = false)
        }
}
