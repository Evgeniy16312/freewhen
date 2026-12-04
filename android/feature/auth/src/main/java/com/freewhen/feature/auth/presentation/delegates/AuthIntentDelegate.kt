package com.freewhen.feature.auth.presentation.delegates

import com.freewhen.core.either.collectEither
import com.freewhen.domain.auth.usecase.SignInWithGoogleParams
import com.freewhen.domain.auth.usecase.SignInWithGoogleUseCase
import com.freewhen.domain.auth.usecase.SignInWithPasswordParams
import com.freewhen.domain.auth.usecase.SignInWithPasswordUseCase
import com.freewhen.domain.auth.usecase.SkipAuthUseCase
import com.freewhen.feature.auth.presentation.mapper.ErrorUiMapper
import com.freewhen.feature.auth.presentation.mvi.action.AuthAction
import com.freewhen.feature.auth.presentation.mvi.effect.AuthEffect
import com.freewhen.feature.auth.presentation.mvi.state.AuthState
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import javax.inject.Inject

internal class AuthIntentDelegate @Inject constructor(
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
    private val signInWithPasswordUseCase: SignInWithPasswordUseCase,
    private val skipAuthUseCase: SkipAuthUseCase,
    private val errorUiMapper: ErrorUiMapper,
) : IntentDelegate<AuthAction, AuthEffect>() {

    fun onGoogleSignInClick() {
        onAction(AuthAction.SetLoading)
        onEffect(AuthEffect.LaunchGoogleSignIn)
    }

    fun onGoogleSignInSuccess(
        idToken: String,
        email: String,
        displayName: String,
        phoneNumber: String,
        profilePictureUrl: String?,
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
                    phoneNumber = phoneNumber,
                    profilePictureUrl = profilePictureUrl,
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
        onAction(AuthAction.SetError(message = errorUiMapper.resolveMessage(message)))
    }

    fun onGoogleSignInCancelled() {
        onAction(AuthAction.SetIdle)
    }

    fun onEmailChange(value: String) {
        onAction(AuthAction.SetEmail(value))
    }

    fun onPasswordChange(value: String) {
        onAction(AuthAction.SetPassword(value))
    }

    fun onDisplayNameChange(value: String) {
        onAction(AuthAction.SetDisplayName(value))
    }

    fun toggleRegisterMode(current: Boolean) {
        onAction(AuthAction.SetRegisterMode(!current))
    }

    fun onPasswordAuth(state: AuthState) {
        launchRequest(
            key = REQUEST_KEY_PASSWORD,
            strategy = RequestStrategy.IGNORE_IF_RUNNING,
        ) {
            signInWithPasswordUseCase(
                SignInWithPasswordParams(
                    email = state.email,
                    password = state.password,
                    isRegister = state.isRegisterMode,
                    displayName = state.displayName,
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

    fun onDevTestClick() {
        launchRequest(
            key = REQUEST_KEY_DEV_TEST,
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
        const val REQUEST_KEY_PASSWORD = "password_auth"
        const val REQUEST_KEY_DEV_TEST = "dev_test_auth"
    }
}
