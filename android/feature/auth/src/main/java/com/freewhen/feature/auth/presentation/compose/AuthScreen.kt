package com.freewhen.feature.auth.presentation.compose

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.freewhen.ui.components.FreeWhenTopBar
import com.freewhen.ui.designsystem.ButtonContentLoader
import com.freewhen.ui.designsystem.FreeWhenColors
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
            onSkipClick = { viewModel.onIntent(AuthIntent.OnSkipClick) },
            onHideErrorAlert = { viewModel.onIntent(AuthIntent.OnHideErrorAlert) },
        )
    }

    AuthContent(
        state = state,
        onGoogleSignInClick = eventHandlers.onGoogleSignInClick,
        onSkipClick = eventHandlers.onSkipClick,
        onHideErrorAlert = eventHandlers.onHideErrorAlert,
    )
}

@Composable
private fun AuthContent(
    state: AuthState,
    onGoogleSignInClick: () -> Unit,
    onSkipClick: () -> Unit,
    onHideErrorAlert: () -> Unit,
) {
    FreeWhenScaffold(
        containerColor = Color.Transparent,
            topBar = { FreeWhenTopBar(title = stringResource(R.string.auth_title)) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Size.dp16),
            verticalArrangement = Arrangement.spacedBy(Size.dp16),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = stringResource(R.string.auth_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
            )
            Text(
                text = stringResource(R.string.auth_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = FreeWhenColors.Ink.copy(alpha = 0.65f),
            )

            Button(
                onClick = onGoogleSignInClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.status !is StatusState.Loading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FreeWhenColors.Olive,
                    contentColor = FreeWhenColors.OnOlive,
                ),
            ) {
                if (state.status is StatusState.Loading) {
                    ButtonContentLoader(size = 20.dp)
                } else {
                    Text(stringResource(R.string.auth_google))
                }
            }

            if (state.allowSkipAuth) {
                OutlinedButton(
                    onClick = onSkipClick,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.status !is StatusState.Loading,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = FreeWhenColors.Olive,
                    ),
                ) {
                    Text(stringResource(R.string.auth_skip))
                }
                Text(
                    text = stringResource(R.string.auth_dev_account_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                )
            }

            if (state.isErrorAlertVisible) {
                Text(
                    text = state.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = onHideErrorAlert) {
                    Text(stringResource(R.string.auth_error_dismiss))
                }
            }
        }
    }
}

private data class AuthEventHandlers(
    val onGoogleSignInClick: () -> Unit,
    val onSkipClick: () -> Unit,
    val onHideErrorAlert: () -> Unit,
)

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface GoogleSignInEntryPoint {
    fun googleSignInHelper(): GoogleSignInHelper
}
