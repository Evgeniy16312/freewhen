package com.freewhen.feature.auth.presentation.compose

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.auth.R
import com.freewhen.feature.auth.presentation.AuthViewModel
import com.freewhen.feature.auth.presentation.google.GoogleSignInHelper
import com.freewhen.feature.auth.presentation.google.GoogleSignInOutcome
import com.freewhen.feature.auth.presentation.mvi.effect.AuthEffect
import com.freewhen.feature.auth.presentation.mvi.intent.AuthIntent
import com.freewhen.feature.auth.presentation.mvi.state.AuthState
import com.freewhen.navigation.AuthRoutes
import com.freewhen.navigation.MainRoutes
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.FreeWhenBrandHero
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.FreeWhenOutlinedField
import com.freewhen.ui.designsystem.FreeWhenPrimaryButton
import com.freewhen.ui.designsystem.FreeWhenTextAction
import com.freewhen.ui.designsystem.FreeWhenTextActionTone
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.launch

@Composable
fun AuthScreen() {
    InternalAuthScreen()
}

@Composable
internal fun InternalAuthScreen(
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val googleSignInHelper = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            GoogleSignInEntryPoint::class.java,
        ).googleSignInHelper()
    }

    ObserveAsEvents(viewModel.effect) { effect ->
        when (effect) {
            is AuthEffect.NavigateHome ->
                navigator.navigateAndClearBackStack(
                    route = MainRoutes.Root.route,
                    popUpToRoute = AuthRoutes.Root.route,
                )
            is AuthEffect.LaunchGoogleSignIn -> {
                val activity = context as? Activity
                if (activity == null) {
                    viewModel.onIntent(
                        AuthIntent.OnGoogleSignInFailure(
                            message = context.getString(R.string.auth_google_activity_error),
                        ),
                    )
                } else {
                    scope.launch {
                        when (val outcome = googleSignInHelper.signIn(activity)) {
                            is GoogleSignInOutcome.Success ->
                                viewModel.onIntent(
                                    AuthIntent.OnGoogleSignInSuccess(
                                        idToken = outcome.result.idToken,
                                        email = outcome.result.email,
                                        displayName = outcome.result.displayName,
                                        phoneNumber = outcome.result.phoneNumber,
                                        profilePictureUrl = outcome.result.profilePictureUrl,
                                    ),
                                )
                            is GoogleSignInOutcome.Cancelled ->
                                viewModel.onIntent(AuthIntent.OnGoogleSignInCancelled)
                            is GoogleSignInOutcome.Failure ->
                                viewModel.onIntent(
                                    AuthIntent.OnGoogleSignInFailure(outcome.message),
                                )
                        }
                    }
                }
            }
        }
    }

    val eventHandlers = remember(viewModel) {
        AuthEventHandlers(
            onGoogleSignInClick = { viewModel.onIntent(AuthIntent.OnGoogleSignInClick) },
            onEmailChange = { viewModel.onIntent(AuthIntent.OnEmailChange(it)) },
            onPasswordChange = { viewModel.onIntent(AuthIntent.OnPasswordChange(it)) },
            onDisplayNameChange = { viewModel.onIntent(AuthIntent.OnDisplayNameChange(it)) },
            onToggleMode = { viewModel.onIntent(AuthIntent.OnToggleRegisterMode) },
            onPasswordAuthClick = { viewModel.onIntent(AuthIntent.OnPasswordAuthClick) },
            onDevTestClick = { viewModel.onIntent(AuthIntent.OnDevTestClick) },
            onHideErrorAlert = { viewModel.onIntent(AuthIntent.OnHideErrorAlert) },
        )
    }

    AuthContent(
        state = state,
        handlers = eventHandlers,
    )
}

@Composable
private fun AuthContent(
    state: AuthState,
    handlers: AuthEventHandlers,
) {
    val loading = state.status is StatusState.Loading
    FreeWhenScaffold(
        containerColor = Color.Transparent,
        topBar = {},
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Size.dp16),
            verticalArrangement = Arrangement.spacedBy(Size.dp16),
            horizontalAlignment = Alignment.Start,
        ) {
            FreeWhenBrandHero(
                brand = stringResource(R.string.auth_brand),
                subtitle = stringResource(R.string.auth_subtitle),
            )

            FreeWhenOutlinedField(
                value = state.email,
                onValueChange = handlers.onEmailChange,
                label = stringResource(R.string.auth_email_label),
                enabled = !loading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            if (state.isRegisterMode) {
                FreeWhenOutlinedField(
                    value = state.displayName,
                    onValueChange = handlers.onDisplayNameChange,
                    label = stringResource(R.string.auth_name_optional_label),
                    enabled = !loading,
                )
            }
            FreeWhenOutlinedField(
                value = state.password,
                onValueChange = handlers.onPasswordChange,
                label = stringResource(R.string.auth_password_label),
                enabled = !loading,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                supportingText = {
                    if (state.isRegisterMode) {
                        Text(stringResource(R.string.auth_password_hint))
                    }
                },
            )
            FreeWhenPrimaryButton(
                label = stringResource(
                    if (state.isRegisterMode) R.string.auth_register else R.string.auth_login,
                ),
                onClick = handlers.onPasswordAuthClick,
                enabled = !loading,
                loading = loading,
            )
            FreeWhenTextAction(
                label = stringResource(R.string.auth_google),
                onClick = handlers.onGoogleSignInClick,
                enabled = !loading,
            )
            FreeWhenTextAction(
                label = stringResource(
                    if (state.isRegisterMode) {
                        R.string.auth_switch_to_login
                    } else {
                        R.string.auth_switch_to_register
                    },
                ),
                onClick = handlers.onToggleMode,
                enabled = !loading,
            )
            if (state.allowDevTestLogin) {
                FreeWhenTextAction(
                    label = stringResource(R.string.auth_dev_test),
                    onClick = handlers.onDevTestClick,
                    enabled = !loading,
                    tone = FreeWhenTextActionTone.Neutral,
                )
            }

            if (state.isErrorAlertVisible) {
                Text(
                    text = state.errorMessage,
                    color = FreeWhenColors.Danger,
                )
                FreeWhenTextAction(
                    label = stringResource(R.string.auth_error_dismiss),
                    onClick = handlers.onHideErrorAlert,
                )
            }
        }
    }
}

private data class AuthEventHandlers(
    val onGoogleSignInClick: () -> Unit,
    val onEmailChange: (String) -> Unit,
    val onPasswordChange: (String) -> Unit,
    val onDisplayNameChange: (String) -> Unit,
    val onToggleMode: () -> Unit,
    val onPasswordAuthClick: () -> Unit,
    val onDevTestClick: () -> Unit,
    val onHideErrorAlert: () -> Unit,
)

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface GoogleSignInEntryPoint {
    fun googleSignInHelper(): GoogleSignInHelper
}
