package com.freewhen.feature.auth.presentation.delegates

import com.freewhen.core.either.collectEither
import com.freewhen.domain.auth.model.AuthEnvironment
import com.freewhen.domain.auth.usecase.SignInWithGoogleParams
import com.freewhen.domain.auth.usecase.SignInWithGoogleUseCase
import com.freewhen.domain.auth.usecase.SkipAuthUseCase
import com.freewhen.feature.auth.presentation.mapper.ErrorUiMapper
import com.freewhen.feature.auth.presentation.mvi.action.AuthAction
import com.freewhen.feature.auth.presentation.mvi.effect.AuthEffect
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import javax.inject.Inject

internal class AuthIntentDelegate @Inject constructor(
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
    private val skipAuthUseCase: SkipAuthUseCase,
    private val authEnvironment: AuthEnvironment,
    private val errorUiMapper: ErrorUiMapper,
) : IntentDelegate<AuthAction, AuthEffect>() {

    fun bootstrap() {
        onAction(AuthAction.SetAllowSkip(authEnvironment.allowSkipAuth))
    }

    fun onGoogleSignInClick() {
        onAction(AuthAction.SetLoading)
        onEffect(AuthEffect.LaunchGoogleSignIn)
    }

    fun onGoogleSignInSuccess(
        idToken: String,
        email: String,
        displayName: String,
    ) {
        launchRequest(
            key = REQUEST_KEY_GOOGLE,
            strategy = RequestStrategy.IGNORE_IF_RUNNING,
        ) {
            signInWithGoogleUseCase(
                SignInWithGoogleParams(
                    idToken = idToken,
                    email = email,
                    displayName = displayName,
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

    fun onGoogleSignInFailure(message: String) {
        onAction(AuthAction.SetError(message = message))
    }

    fun onGoogleSignInCancelled() {
        onAction(AuthAction.SetIdle)
    }

    fun skip() {
        if (!authEnvironment.allowSkipAuth) {
            onAction(AuthAction.SetError(message = "Пропуск входа недоступен"))
            return
        }
        launchRequest(
            key = REQUEST_KEY_SKIP,
            strategy = RequestStrategy.IGNORE_IF_RUNNING,
        ) {
            skipAuthUseCase().collectEither(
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

    fun hideErrorAlert() {
        onAction(AuthAction.HideErrorAlert)
    }

    private companion object {
        const val REQUEST_KEY_GOOGLE = "google_sign_in"
        const val REQUEST_KEY_SKIP = "skip_auth"
    }
}
