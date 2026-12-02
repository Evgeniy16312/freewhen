package com.freewhen.feature.calendar.presentation.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.navigation.AuthRoutes
import com.freewhen.navigation.MainRoutes
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.ButtonContentLoader
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState

@Composable
fun SettingsScreen(
    versionName: String,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current
    val context = LocalContext.current

    LaunchedEffect(versionName) {
        viewModel.bindVersion(versionName)
    }

    ObserveAsEvents(viewModel.effect) { effect ->
        when (effect) {
            is SettingsEffect.OpenUrl -> {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(effect.url)),
                )
            }
            SettingsEffect.NavigateToAuth ->
                navigator.navigateAndClearBackStack(
                    route = AuthRoutes.Root.route,
                    popUpToRoute = MainRoutes.Root.route,
                )
        }
    }

    val handlers = remember(viewModel) {
        SettingsHandlers(
            onPrivacy = { viewModel.onIntent(SettingsIntent.OnOpenPrivacy) },
            onDelete = { viewModel.onIntent(SettingsIntent.OnDeleteClick) },
            onDismissDelete = { viewModel.onIntent(SettingsIntent.OnDeleteDismiss) },
            onConfirmDelete = { viewModel.onIntent(SettingsIntent.OnDeleteConfirm) },
        )
    }

    FreeWhenScaffold(containerColor = androidx.compose.ui.graphics.Color.Transparent) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.Transparent)
                .padding(it)
                .padding(Size.dp16),
            verticalArrangement = Arrangement.spacedBy(Size.dp12),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
            )
            Text(
                text = stringResource(R.string.settings_subtitle),
                color = FreeWhenColors.Ink.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodyMedium,
            )

            if (state.accountLabel.isNotBlank()) {
                Text(
                    text = stringResource(R.string.settings_account, state.accountLabel),
                    color = FreeWhenColors.Ink.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            SettingsRow(
                title = stringResource(R.string.settings_privacy),
                subtitle = stringResource(R.string.settings_privacy_hint),
                onClick = handlers.onPrivacy,
            )
            SettingsRow(
                title = stringResource(R.string.settings_delete),
                subtitle = stringResource(R.string.settings_delete_hint),
                onClick = handlers.onDelete,
                danger = true,
            )
            if (state.errorMessage.isNotBlank()) {
                Text(text = state.errorMessage, color = FreeWhenColors.Danger)
            }
            if (state.appVersion.isNotBlank()) {
                Text(
                    text = stringResource(R.string.settings_version, state.appVersion),
                    color = FreeWhenColors.Ink.copy(alpha = 0.45f),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }

    if (state.showDeleteConfirm) {
        val deleting = state.status is StatusState.Loading
        AlertDialog(
            onDismissRequest = {
                if (!deleting) handlers.onDismissDelete()
            },
            containerColor = FreeWhenColors.Surface,
            title = {
                Text(stringResource(R.string.settings_delete_title), color = FreeWhenColors.Ink)
            },
            text = {
                Text(stringResource(R.string.settings_delete_body), color = FreeWhenColors.Ink)
            },
            confirmButton = {
                TextButton(
                    onClick = handlers.onConfirmDelete,
                    enabled = !deleting,
                ) {
                    if (deleting) {
                        ButtonContentLoader(
                            size = 18.dp,
                            color = FreeWhenColors.Danger,
                        )
                    } else {
                        Text(
                            stringResource(R.string.settings_delete_confirm),
                            color = FreeWhenColors.Danger,
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = handlers.onDismissDelete) {
                    Text(stringResource(R.string.calendar_cancel), color = FreeWhenColors.Olive)
                }
            },
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    danger: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Size.dp12))
            .background(FreeWhenColors.Surface)
            .clickable(onClick = onClick)
            .padding(Size.dp16),
        verticalArrangement = Arrangement.spacedBy(Size.dp4),
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.SemiBold,
            color = if (danger) FreeWhenColors.Danger else FreeWhenColors.Ink,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = FreeWhenColors.Ink.copy(alpha = 0.6f),
        )
    }
}

private data class SettingsHandlers(
    val onPrivacy: () -> Unit,
    val onDelete: () -> Unit,
    val onDismissDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
)
