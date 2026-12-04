package com.freewhen.feature.calendar.presentation.settings

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.ui.mvi.MviAction
import com.freewhen.ui.mvi.MviEffect
import com.freewhen.ui.mvi.MviIntent
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState

@Immutable
data class SettingsState(
    val displayName: String = "",
    val email: String = "",
    val isGuest: Boolean = false,
    val avatarPath: String = "",
    val hasPhoneHash: Boolean = false,
    /** 10 национальных цифр; пусто — телефон ещё не задан локально. */
    val localPhoneDigits: String = "",
    val friendsCount: Int = 0,
    val freeTodayCount: Int = 0,
    val busyTodayCount: Int = 0,
    val showLogoutConfirm: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val showEditProfile: Boolean = false,
    val editNameDraft: String = "",
    val editPhoneDraft: String = "",
    val status: StatusState<Unit> = StatusState.Idle,
    val errorMessage: String = "",
    val errorEpoch: Int = 0,
    val appVersion: String = "",
    val deviceBusySyncEnabled: Boolean = false,
    val deviceBusySyncing: Boolean = false,
) : MviState {
    val avatarLetter: String
        get() = displayName.trim().firstOrNull()?.uppercaseChar()?.toString()
            ?: email.trim().firstOrNull()?.uppercaseChar()?.toString()
            ?: "?"

    /** CTA «добавить телефон», если нет цифр и нет флага phone_hash. */
    val canAddPhone: Boolean
        get() = localPhoneDigits.length != 10 && !hasPhoneHash
}

@Stable
sealed interface SettingsIntent : MviIntent {
    data object OnOpenPrivacy : SettingsIntent
    data object OnLogoutClick : SettingsIntent
    data object OnLogoutDismiss : SettingsIntent
    data object OnLogoutConfirm : SettingsIntent
    data object OnDeleteClick : SettingsIntent
    data object OnDeleteDismiss : SettingsIntent
    data object OnDeleteConfirm : SettingsIntent
    data object OnEditClick : SettingsIntent
    data object OnEditDismiss : SettingsIntent
    data object OnEditSave : SettingsIntent
    data class OnEditNameChanged(val value: String) : SettingsIntent
    data class OnEditPhoneChanged(val value: String) : SettingsIntent
    data class OnAvatarPicked(val uri: String) : SettingsIntent
    data object OnAvatarClear : SettingsIntent
    data object OnToggleDeviceBusySync : SettingsIntent
    data object OnSyncDeviceBusyNow : SettingsIntent
    data object OnCalendarPermissionGranted : SettingsIntent
    data object OnCalendarPermissionDenied : SettingsIntent
}

@Stable
sealed interface SettingsAction : MviAction {
    data class SetVersion(val version: String) : SettingsAction
    data class SetProfile(
        val displayName: String,
        val email: String,
        val isGuest: Boolean,
        val avatarPath: String,
        val hasPhoneHash: Boolean,
        val localPhoneDigits: String,
    ) : SettingsAction
    data class SetStats(
        val friendsCount: Int,
        val freeTodayCount: Int,
        val busyTodayCount: Int,
    ) : SettingsAction
    data object ShowLogoutConfirm : SettingsAction
    data object HideLogoutConfirm : SettingsAction
    data object ShowDeleteConfirm : SettingsAction
    data object HideDeleteConfirm : SettingsAction
    data object ShowEditProfile : SettingsAction
    data object HideEditProfile : SettingsAction
    data class SetEditNameDraft(val value: String) : SettingsAction
    data class SetEditPhoneDraft(val value: String) : SettingsAction
    data object SetLoggingOut : SettingsAction
    data object SetDeleting : SettingsAction
    data object SetSavingProfile : SettingsAction
    data object ClearStatus : SettingsAction
    data class SetError(val message: String) : SettingsAction
    data class SetDeviceBusySyncEnabled(val enabled: Boolean) : SettingsAction
    data class SetDeviceBusySyncing(val syncing: Boolean) : SettingsAction
}

@Stable
sealed interface SettingsEffect : MviEffect {
    data class OpenUrl(val url: String) : SettingsEffect
    data object NavigateToAuth : SettingsEffect
    data object RequestCalendarPermission : SettingsEffect
}
