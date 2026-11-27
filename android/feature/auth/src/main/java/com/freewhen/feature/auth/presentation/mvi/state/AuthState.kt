package com.freewhen.feature.auth.presentation.mvi.state

import androidx.compose.runtime.Immutable
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState

@Immutable
internal data class AuthState(
    val phone: String = "",
    val code: String = "",
    val isCodeStep: Boolean = false,
    val status: StatusState<Unit> = StatusState.Idle,
    val isErrorAlertVisible: Boolean = false,
    val errorMessage: String = "",
) : MviState
