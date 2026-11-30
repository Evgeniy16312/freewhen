package com.freewhen.feature.auth.presentation.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.freewhen.ui.designsystem.FreeWhenColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.auth.R
import com.freewhen.feature.auth.presentation.AuthViewModel
import com.freewhen.feature.auth.presentation.mvi.effect.AuthEffect
import com.freewhen.feature.auth.presentation.mvi.intent.AuthIntent
import com.freewhen.feature.auth.presentation.mvi.state.AuthState
import com.freewhen.navigation.AuthRoutes
import com.freewhen.navigation.CalendarRoutes
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState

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

    ObserveAsEvents(viewModel.effect) { effect ->
        when (effect) {
            is AuthEffect.NavigateHome ->
                navigator.navigateAndClearBackStack(
                    route = CalendarRoutes.MyCalendar.route,
                    popUpToRoute = AuthRoutes.Root.route,
                )
        }
    }

    val eventHandlers = remember(viewModel) {
        AuthEventHandlers(
            onPhoneChanged = { viewModel.onIntent(AuthIntent.OnPhoneChanged(it)) },
            onCodeChanged = { viewModel.onIntent(AuthIntent.OnCodeChanged(it)) },
            onRequestCodeClick = { viewModel.onIntent(AuthIntent.OnRequestCodeClick) },
            onVerifyClick = { viewModel.onIntent(AuthIntent.OnVerifyClick) },
            onSkipClick = { viewModel.onIntent(AuthIntent.OnSkipClick) },
            onHideErrorAlert = { viewModel.onIntent(AuthIntent.OnHideErrorAlert) },
        )
    }

    AuthContent(
        state = state,
        onPhoneChanged = eventHandlers.onPhoneChanged,
        onCodeChanged = eventHandlers.onCodeChanged,
        onRequestCodeClick = eventHandlers.onRequestCodeClick,
        onVerifyClick = eventHandlers.onVerifyClick,
        onSkipClick = eventHandlers.onSkipClick,
        onHideErrorAlert = eventHandlers.onHideErrorAlert,
    )
}

@Composable
private fun AuthContent(
    state: AuthState,
    onPhoneChanged: (String) -> Unit,
    onCodeChanged: (String) -> Unit,
    onRequestCodeClick: () -> Unit,
    onVerifyClick: () -> Unit,
    onSkipClick: () -> Unit,
    onHideErrorAlert: () -> Unit,
) {
    FreeWhenScaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(it)
                .padding(Size.dp16),
            verticalArrangement = Arrangement.spacedBy(Size.dp16),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = stringResource(R.string.auth_title),
                style = MaterialTheme.typography.headlineMedium,
            )

            OutlinedTextField(
                value = state.phone,
                onValueChange = onPhoneChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.auth_phone_label)) },
                singleLine = true,
                enabled = !state.isCodeStep,
            )

            if (state.isCodeStep) {
                OutlinedTextField(
                    value = state.code,
                    onValueChange = onCodeChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.auth_code_label)) },
                    singleLine = true,
                )
                Text(text = stringResource(R.string.auth_hint_dev_code))
            }

            if (state.status is StatusState.Loading) {
                CircularProgressIndicator()
            }

            if (!state.isCodeStep) {
                Button(
                    onClick = onRequestCodeClick,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.status !is StatusState.Loading,
                ) {
                    Text(stringResource(R.string.auth_request_code))
                }
            } else {
                Button(
                    onClick = onVerifyClick,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.status !is StatusState.Loading,
                ) {
                    Text(stringResource(R.string.auth_verify))
                }
            }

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

            if (state.isErrorAlertVisible) {
                Text(
                    text = state.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = onHideErrorAlert) {
                    Text("OK")
                }
            }
        }
    }
}

private data class AuthEventHandlers(
    val onPhoneChanged: (String) -> Unit,
    val onCodeChanged: (String) -> Unit,
    val onRequestCodeClick: () -> Unit,
    val onVerifyClick: () -> Unit,
    val onSkipClick: () -> Unit,
    val onHideErrorAlert: () -> Unit,
)
