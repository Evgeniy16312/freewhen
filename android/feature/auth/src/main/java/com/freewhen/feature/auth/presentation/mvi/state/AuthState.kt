package com.freewhen.feature.auth.presentation.mvi.state

import androidx.compose.runtime.Immutable
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState

@Immutable
internal data class AuthState(
    val email: String = "",
    val password: String = "",
    val displayName: String = "",
    val isRegisterMode: Boolean = false,
    /** Только DevDebug: кнопка входа тестовым аккаунтом. */
    val allowDevTestLogin: Boolean = false,
    val status: StatusState<Unit> = StatusState.Idle,
    val isErrorAlertVisible: Boolean = false,
    val errorMessage: String = "",
    val errorEpoch: Int = 0,
) : MviState
