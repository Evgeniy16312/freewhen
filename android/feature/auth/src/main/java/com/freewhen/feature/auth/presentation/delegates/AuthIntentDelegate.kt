package com.freewhen.feature.auth.presentation.delegates

import com.freewhen.core.either.collectEither
import com.freewhen.domain.auth.usecase.RequestOtpParams
import com.freewhen.domain.auth.usecase.RequestOtpUseCase
import com.freewhen.domain.auth.usecase.VerifyOtpParams
import com.freewhen.domain.auth.usecase.VerifyOtpUseCase
import com.freewhen.feature.auth.presentation.mapper.ErrorUiMapper
import com.freewhen.feature.auth.presentation.mvi.action.AuthAction
import com.freewhen.feature.auth.presentation.mvi.effect.AuthEffect
import com.freewhen.feature.auth.presentation.mvi.state.AuthState
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import javax.inject.Inject

internal class AuthIntentDelegate @Inject constructor(
    private val requestOtpUseCase: RequestOtpUseCase,
    private val verifyOtpUseCase: VerifyOtpUseCase,
    private val errorUiMapper: ErrorUiMapper,
) : IntentDelegate<AuthAction, AuthEffect>() {

    fun onPhoneChanged(value: String) {
        onAction(AuthAction.SetPhone(value = value))
    }

    fun onCodeChanged(value: String) {
        onAction(AuthAction.SetCode(value = value))
    }

    fun requestCode(state: AuthState) {
        launchRequest(
            key = REQUEST_KEY_OTP,
            strategy = RequestStrategy.IGNORE_IF_RUNNING,
        ) {
            requestOtpUseCase(RequestOtpParams(phone = state.phone))
                .collectEither(
                    onStart = { onAction(AuthAction.SetLoading) },
                    onLeft = { error ->
                        onAction(AuthAction.SetError(message = errorUiMapper(error)))
                    },
                    onRight = {
                        onAction(AuthAction.SetCodeStep)
                    },
                )
        }
    }

    fun verify(state: AuthState) {
        launchRequest(
            key = REQUEST_KEY_VERIFY,
            strategy = RequestStrategy.IGNORE_IF_RUNNING,
        ) {
            verifyOtpUseCase(
                VerifyOtpParams(
                    phone = state.phone,
                    code = state.code,
                ),
            ).collectEither(
                onStart = { onAction(AuthAction.SetLoading) },
                onLeft = { error ->
                    onAction(AuthAction.SetError(message = errorUiMapper(error)))
                },
                onRight = {
                    onAction(AuthAction.SetSuccess)
                    onEffect(AuthEffect.NavigateHome)
                },
            )
        }
    }

    fun skip() {
        onEffect(AuthEffect.NavigateHome)
    }

    fun hideErrorAlert() {
        onAction(AuthAction.HideErrorAlert)
    }

    private companion object {
        const val REQUEST_KEY_OTP = "request_otp"
        const val REQUEST_KEY_VERIFY = "verify_otp"
    }
}
