package com.freewhen.feature.calendar.presentation.settings

import android.Manifest
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.domain.auth.model.RuPhoneNumber
import com.freewhen.feature.calendar.R
import com.freewhen.navigation.AuthRoutes
import com.freewhen.navigation.MainRoutes
import com.freewhen.ui.designsystem.ButtonContentLoader
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.FreeWhenDangerButton
import com.freewhen.ui.designsystem.FreeWhenErrorSnackbar
import com.freewhen.ui.designsystem.FreeWhenOutlinedField
import com.freewhen.ui.designsystem.FreeWhenProfileHero
import com.freewhen.ui.designsystem.FreeWhenSectionLabel
import com.freewhen.ui.designsystem.FreeWhenSettingRow
import com.freewhen.ui.designsystem.FreeWhenSettingsGroup
import com.freewhen.ui.designsystem.FreeWhenShape
import com.freewhen.ui.designsystem.FreeWhenStatTile
import com.freewhen.ui.designsystem.FreeWhenTextAction
import com.freewhen.ui.designsystem.FreeWhenTextActionTone
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState
import java.io.File
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults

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

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.onIntent(SettingsIntent.OnCalendarPermissionGranted)
        } else {
            viewModel.onIntent(SettingsIntent.OnCalendarPermissionDenied)
        }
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
            SettingsEffect.RequestCalendarPermission ->
                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    val pickAvatar = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onIntent(SettingsIntent.OnAvatarPicked(uri.toString()))
        }
    }

    val handlers = remember(viewModel) {
        ProfileHandlers(
            onEdit = { viewModel.onIntent(SettingsIntent.OnEditClick) },
            onPrivacy = { viewModel.onIntent(SettingsIntent.OnOpenPrivacy) },
            onLogout = { viewModel.onIntent(SettingsIntent.OnLogoutClick) },
            onDismissLogout = { viewModel.onIntent(SettingsIntent.OnLogoutDismiss) },
            onConfirmLogout = { viewModel.onIntent(SettingsIntent.OnLogoutConfirm) },
            onDelete = { viewModel.onIntent(SettingsIntent.OnDeleteClick) },
            onDismissDelete = { viewModel.onIntent(SettingsIntent.OnDeleteDismiss) },
            onConfirmDelete = { viewModel.onIntent(SettingsIntent.OnDeleteConfirm) },
            onDismissEdit = { viewModel.onIntent(SettingsIntent.OnEditDismiss) },
            onSaveEdit = { viewModel.onIntent(SettingsIntent.OnEditSave) },
            onEditName = { viewModel.onIntent(SettingsIntent.OnEditNameChanged(it)) },
            onEditPhone = { viewModel.onIntent(SettingsIntent.OnEditPhoneChanged(it)) },
            onPickAvatar = {
                pickAvatar.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onClearAvatar = { viewModel.onIntent(SettingsIntent.OnAvatarClear) },
            onToggleBusySync = { viewModel.onIntent(SettingsIntent.OnToggleDeviceBusySync) },
            onSyncBusyNow = { viewModel.onIntent(SettingsIntent.OnSyncDeviceBusyNow) },
        )
    }

    val displayName = state.displayName.ifBlank {
        stringResource(R.string.profile_name_placeholder)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Size.dp16)
            .padding(top = Size.dp8, bottom = Size.dp16),
        verticalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        // Title + edit icon live in MainScreen FreeWhenTopBar.
        FreeWhenProfileHero(
            name = displayName,
            subtitle = state.email,
            initials = state.avatarLetter,
            meta = RuPhoneNumber.formatMasked(state.localPhoneDigits),
            ctaTitle = if (state.canAddPhone) {
                stringResource(R.string.profile_phone_cta_title)
            } else {
                null
            },
            ctaSubtitle = if (state.canAddPhone) {
                stringResource(R.string.profile_phone_cta_subtitle)
            } else {
                null
            },
            onClick = handlers.onEdit,
            onCtaClick = handlers.onEdit,
            avatar = {
                ProfileAvatar(
                    avatarPath = state.avatarPath,
                    letter = state.avatarLetter,
                    size = Size.dp56,
                    editable = false,
                    squared = true,
                    heroStyle = false,
                )
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Size.dp8),
        ) {
            FreeWhenStatTile(
                value = state.freeTodayCount.toString(),
                label = stringResource(R.string.profile_stat_free),
                modifier = Modifier.weight(1f),
            )
            FreeWhenStatTile(
                value = state.busyTodayCount.toString(),
                label = stringResource(R.string.profile_stat_busy),
                modifier = Modifier.weight(1f),
            )
        }

        val isDark = com.freewhen.ui.designsystem.LocalDarkTheme.current
        val themeToggle = com.freewhen.ui.designsystem.LocalThemeToggle.current
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Size.dp10),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FreeWhenSectionLabel(
                text = stringResource(R.string.settings_section_prefs),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Size.dp2),
            )
            FreeWhenSettingsGroup {
                FreeWhenSettingRow(
                    title = stringResource(R.string.settings_privacy),
                    value = stringResource(R.string.settings_privacy_value),
                    onClick = handlers.onPrivacy,
                    showDivider = true,
                )
                FreeWhenSettingRow(
                    title = stringResource(R.string.settings_busy_sync),
                    value = when {
                        state.deviceBusySyncing -> stringResource(R.string.settings_busy_sync_working)
                        state.deviceBusySyncEnabled -> stringResource(R.string.settings_busy_sync_on)
                        else -> stringResource(R.string.settings_busy_sync_off)
                    },
                    onClick = handlers.onToggleBusySync.takeUnless { state.deviceBusySyncing },
                    showDivider = false,
                )
                Text(
                    text = stringResource(R.string.settings_busy_sync_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Size.dp2, vertical = Size.dp4),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Size.dp8)
                        .height(Size.dp1)
                        .background(FreeWhenColors.Line.copy(alpha = 0.55f)),
                )
                if (state.deviceBusySyncEnabled) {
                    FreeWhenSettingRow(
                        title = stringResource(R.string.settings_busy_sync_now),
                        value = null,
                        onClick = handlers.onSyncBusyNow.takeUnless { state.deviceBusySyncing },
                        showDivider = true,
                    )
                }
                FreeWhenSettingRow(
                    title = stringResource(R.string.settings_theme),
                    value = stringResource(
                        if (isDark) R.string.settings_theme_dark else R.string.settings_theme_light,
                    ),
                    onClick = { themeToggle.toggle(androidx.compose.ui.geometry.Offset.Zero) },
                    showDivider = false,
                )
            }

            FreeWhenSectionLabel(
                text = stringResource(R.string.settings_section_account),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Size.dp2, top = Size.dp4),
            )
            FreeWhenDangerButton(
                label = stringResource(R.string.settings_delete),
                onClick = handlers.onDelete,
            )
            FreeWhenTextAction(
                label = stringResource(R.string.settings_logout),
                onClick = handlers.onLogout,
                tone = FreeWhenTextActionTone.Primary,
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
                Column(
                    verticalArrangement = Arrangement.spacedBy(Size.dp8),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ProfileAvatar(
                        avatarPath = state.avatarPath,
                        letter = state.avatarLetter,
                        onClick = handlers.onPickAvatar,
                        size = 72.dp,
                        editable = true,
                    )
                    TextButton(
                        onClick = handlers.onPickAvatar,
                        enabled = !saving,
                    ) {
                        Text(
                            stringResource(R.string.profile_avatar_change),
                            color = FreeWhenColors.Olive,
                        )
                    }
                    if (state.avatarPath.isNotBlank()) {
                        TextButton(
                            onClick = handlers.onClearAvatar,
                            enabled = !saving,
                        ) {
                            Text(
                                stringResource(R.string.profile_avatar_remove),
                                color = FreeWhenColors.Danger,
                            )
                        }
                    }
                    FreeWhenOutlinedField(
                        value = state.editNameDraft,
                        onValueChange = handlers.onEditName,
                        label = stringResource(R.string.profile_edit_name_label),
                        enabled = !saving,
                    )
                    val phoneDigitColor = FreeWhenColors.Ink
                    val phonePlaceholderColor = FreeWhenColors.Ink.copy(alpha = 0.32f)
                    val phoneMask = remember(phoneDigitColor, phonePlaceholderColor) {
                        RuPhoneVisualTransformation(
                            digitColor = phoneDigitColor,
                            placeholderColor = phonePlaceholderColor,
                        )
                    }
                    FreeWhenOutlinedField(
                        value = state.editPhoneDraft,
                        onValueChange = handlers.onEditPhone,
                        label = stringResource(R.string.profile_edit_phone_label),
                        enabled = !saving,
                        prefix = {
                            Text(
                                text = "+7 ",
                                color = FreeWhenColors.Ink.copy(alpha = 0.45f),
                            )
                        },
                        supportingText = {
                            Text(
                                stringResource(
                                    if (state.localPhoneDigits.length == 10) {
                                        R.string.profile_edit_phone_hint_change
                                    } else {
                                        R.string.profile_edit_phone_hint
                                    },
                                ),
                            )
                        },
                        visualTransformation = phoneMask,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    FreeWhenErrorSnackbar(
                        message = state.errorMessage,
                        epoch = state.errorEpoch,
                    )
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

    if (state.showLogoutConfirm) {
        val loggingOut = state.status is StatusState.Loading
        AlertDialog(
            onDismissRequest = {
                if (!loggingOut) handlers.onDismissLogout()
            },
            containerColor = FreeWhenColors.Surface,
            title = {
                Text(stringResource(R.string.settings_logout_title), color = FreeWhenColors.Ink)
            },
            text = {
                Text(stringResource(R.string.settings_logout_body), color = FreeWhenColors.Ink)
            },
            confirmButton = {
                TextButton(
                    onClick = handlers.onConfirmLogout,
                    enabled = !loggingOut,
                ) {
                    if (loggingOut) {
                        ButtonContentLoader(size = 18.dp, color = FreeWhenColors.Olive)
                    } else {
                        Text(
                            stringResource(R.string.settings_logout_confirm),
                            color = FreeWhenColors.Olive,
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = handlers.onDismissLogout,
                    enabled = !loggingOut,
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
                Text(
                    stringResource(R.string.settings_delete_title),
                    color = FreeWhenColors.Ink,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    stringResource(R.string.settings_delete_body),
                    color = FreeWhenColors.Ink.copy(alpha = 0.75f),
                )
            },
            confirmButton = {
                Button(
                    onClick = handlers.onConfirmDelete,
                    enabled = !deleting,
                    shape = FreeWhenShape.Control,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreeWhenColors.Danger,
                        contentColor = FreeWhenColors.OnOlive,
                        disabledContainerColor = FreeWhenColors.Danger.copy(alpha = 0.4f),
                        disabledContentColor = FreeWhenColors.OnOlive.copy(alpha = 0.8f),
                    ),
                ) {
                    if (deleting) {
                        ButtonContentLoader(
                            size = 18.dp,
                            color = FreeWhenColors.OnOlive,
                        )
                    } else {
                        Text(
                            stringResource(R.string.settings_delete_confirm),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = handlers.onDismissDelete,
                    enabled = !deleting,
                ) {
                    Text(
                        stringResource(R.string.calendar_cancel),
                        color = FreeWhenColors.Olive,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }
}

@Composable
private fun ProfileAvatar(
    avatarPath: String,
    letter: String,
    size: Dp = 88.dp,
    editable: Boolean = false,
    squared: Boolean = false,
    heroStyle: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val bitmap = remember(avatarPath) {
        if (avatarPath.isBlank()) {
            null
        } else {
            runCatching {
                val file = File(avatarPath)
                if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
            }.getOrNull()
        }
    }
    val canEdit = editable && onClick != null
    val shape = if (squared) {
        com.freewhen.ui.designsystem.FreeWhenShape.HeroAvatar
    } else {
        CircleShape
    }
    val placeholderBg = if (heroStyle) FreeWhenColors.Olive else FreeWhenColors.OliveMuted
    val placeholderFg = if (heroStyle) FreeWhenColors.OnOlive else FreeWhenColors.Olive
    Box(
        contentAlignment = Alignment.BottomEnd,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(placeholderBg)
                .then(
                    if (canEdit) Modifier.clickable(onClick = onClick!!) else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = placeholderFg,
                )
            }
        }
        if (canEdit) {
            Box(
                modifier = Modifier
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(FreeWhenColors.Olive)
                    .clickable(onClick = onClick!!),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = stringResource(R.string.profile_avatar_cd),
                    tint = FreeWhenColors.OnOlive,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private data class ProfileHandlers(
    val onEdit: () -> Unit,
    val onPrivacy: () -> Unit,
    val onLogout: () -> Unit,
    val onDismissLogout: () -> Unit,
    val onConfirmLogout: () -> Unit,
    val onDelete: () -> Unit,
    val onDismissDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onDismissEdit: () -> Unit,
    val onSaveEdit: () -> Unit,
    val onEditName: (String) -> Unit,
    val onEditPhone: (String) -> Unit,
    val onPickAvatar: () -> Unit,
    val onClearAvatar: () -> Unit,
    val onToggleBusySync: () -> Unit,
    val onSyncBusyNow: () -> Unit,
)
