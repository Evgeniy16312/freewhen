package com.freewhen.feature.calendar.presentation.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.navigation.AuthRoutes
import com.freewhen.navigation.MainRoutes
import com.freewhen.ui.designsystem.ButtonContentLoader
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState

@Composable
fun ProfileScreen(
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
        ProfileHandlers(
            onPrivacy = { viewModel.onIntent(SettingsIntent.OnOpenPrivacy) },
            onDelete = { viewModel.onIntent(SettingsIntent.OnDeleteClick) },
            onDismissDelete = { viewModel.onIntent(SettingsIntent.OnDeleteDismiss) },
            onConfirmDelete = { viewModel.onIntent(SettingsIntent.OnDeleteConfirm) },
            onDismissEdit = { viewModel.onIntent(SettingsIntent.OnEditDismiss) },
            onSaveEdit = { viewModel.onIntent(SettingsIntent.OnEditSave) },
            onEditName = { viewModel.onIntent(SettingsIntent.OnEditNameChanged(it)) },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Size.dp16)
            .padding(top = Size.dp8, bottom = Size.dp16),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        Spacer(modifier = Modifier.height(Size.dp8))
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(FreeWhenColors.OliveMuted),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = state.avatarLetter,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Olive,
            )
        }
        Text(
            text = state.displayName.ifBlank { stringResource(R.string.profile_name_placeholder) },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (state.email.isNotBlank()) {
            Text(
                text = state.email,
                style = MaterialTheme.typography.bodyMedium,
                color = FreeWhenColors.Ink.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Size.dp8),
        ) {
            StatCard(
                value = state.friendsCount.toString(),
                label = stringResource(R.string.profile_stat_friends),
                modifier = Modifier.weight(1f),
            )
            StatCard(
                value = state.freeTodayCount.toString(),
                label = stringResource(R.string.profile_stat_free),
                modifier = Modifier.weight(1f),
            )
            StatCard(
                value = state.requestsCount.toString(),
                label = stringResource(R.string.profile_stat_requests),
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Size.dp16))
                .background(FreeWhenColors.Surface)
                .padding(horizontal = Size.dp4, vertical = Size.dp4),
        ) {
            ProfileRow(
                title = stringResource(R.string.settings_privacy),
                subtitle = stringResource(R.string.settings_privacy_hint),
                onClick = handlers.onPrivacy,
            )
            HorizontalDivider(color = FreeWhenColors.Line.copy(alpha = 0.28f))
            ProfileRow(
                title = stringResource(R.string.settings_delete),
                subtitle = stringResource(R.string.settings_delete_hint),
                onClick = handlers.onDelete,
                danger = true,
            )
        }

        if (state.errorMessage.isNotBlank() && !state.showEditProfile) {
            Text(
                text = state.errorMessage,
                color = FreeWhenColors.Danger,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.appVersion.isNotBlank()) {
            Text(
                text = stringResource(R.string.settings_version, state.appVersion),
                color = FreeWhenColors.Ink.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = Size.dp8),
            )
        }
    }

    if (state.showEditProfile) {
        val saving = state.status is StatusState.Loading
        AlertDialog(
            onDismissRequest = {
                if (!saving) handlers.onDismissEdit()
            },
            containerColor = FreeWhenColors.Surface,
            title = {
                Text(stringResource(R.string.profile_edit_title), color = FreeWhenColors.Ink)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Size.dp8)) {
                    OutlinedTextField(
                        value = state.editNameDraft,
                        onValueChange = handlers.onEditName,
                        singleLine = true,
                        enabled = !saving,
                        label = { Text(stringResource(R.string.profile_edit_name_label)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FreeWhenColors.Olive,
                            unfocusedBorderColor = FreeWhenColors.Line,
                            cursorColor = FreeWhenColors.Olive,
                            focusedTextColor = FreeWhenColors.Ink,
                            unfocusedTextColor = FreeWhenColors.Ink,
                            focusedLabelColor = FreeWhenColors.Olive,
                            unfocusedLabelColor = FreeWhenColors.Ink.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (state.errorMessage.isNotBlank()) {
                        Text(
                            text = state.errorMessage,
                            color = FreeWhenColors.Danger,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = handlers.onSaveEdit,
                    enabled = !saving && state.editNameDraft.isNotBlank(),
                ) {
                    if (saving) {
                        ButtonContentLoader(size = 18.dp, color = FreeWhenColors.Olive)
                    } else {
                        Text(stringResource(R.string.profile_edit_save), color = FreeWhenColors.Olive)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = handlers.onDismissEdit,
                    enabled = !saving,
                ) {
                    Text(stringResource(R.string.calendar_cancel), color = FreeWhenColors.Ink.copy(alpha = 0.7f))
                }
            },
        )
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
private fun StatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(Size.dp16))
            .background(FreeWhenColors.Surface)
            .padding(vertical = Size.dp12, horizontal = Size.dp8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Olive,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FreeWhenColors.Ink.copy(alpha = 0.55f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ProfileRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    danger: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Size.dp12, vertical = Size.dp12),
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

private data class ProfileHandlers(
    val onPrivacy: () -> Unit,
    val onDelete: () -> Unit,
    val onDismissDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onDismissEdit: () -> Unit,
    val onSaveEdit: () -> Unit,
    val onEditName: (String) -> Unit,
)
