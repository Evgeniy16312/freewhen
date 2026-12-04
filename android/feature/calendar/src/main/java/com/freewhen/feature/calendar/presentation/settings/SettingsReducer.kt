package com.freewhen.feature.calendar.presentation.settings

import com.freewhen.ui.mvi.Reducer
import com.freewhen.ui.mvi.StatusState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsReducer @Inject constructor() : Reducer<SettingsAction, SettingsState> {
    override fun invoke(
        action: SettingsAction,
        state: SettingsState,
    ): SettingsState =
        when (action) {
            is SettingsAction.SetVersion -> state.copy(appVersion = action.version)
            is SettingsAction.SetProfile -> state.copy(
                displayName = action.displayName,
                email = action.email,
                isGuest = action.isGuest,
                avatarPath = action.avatarPath,
                hasPhoneHash = action.hasPhoneHash,
                localPhoneDigits = action.localPhoneDigits,
                errorMessage = "",
            )
            is SettingsAction.SetStats -> state.copy(
                friendsCount = action.friendsCount,
                freeTodayCount = action.freeTodayCount,
                busyTodayCount = action.busyTodayCount,
            )
            SettingsAction.ShowLogoutConfirm -> state.copy(showLogoutConfirm = true)
            SettingsAction.HideLogoutConfirm -> state.copy(showLogoutConfirm = false)
            SettingsAction.ShowDeleteConfirm -> state.copy(showDeleteConfirm = true)
            SettingsAction.HideDeleteConfirm -> state.copy(showDeleteConfirm = false)
            SettingsAction.ShowEditProfile -> state.copy(
                showEditProfile = true,
                editNameDraft = state.displayName,
                editPhoneDraft = state.localPhoneDigits,
                errorMessage = "",
            )
            SettingsAction.HideEditProfile -> state.copy(
                showEditProfile = false,
                status = StatusState.Success(Unit),
                errorMessage = "",
            )
            is SettingsAction.SetEditNameDraft -> state.copy(editNameDraft = action.value)
            is SettingsAction.SetEditPhoneDraft -> state.copy(editPhoneDraft = action.value)
            SettingsAction.SetLoggingOut -> state.copy(
                status = StatusState.Loading,
                errorMessage = "",
            )
            SettingsAction.SetDeleting -> state.copy(
                status = StatusState.Loading,
                errorMessage = "",
            )
            SettingsAction.SetSavingProfile -> state.copy(
                status = StatusState.Loading,
                errorMessage = "",
            )
            SettingsAction.ClearStatus -> state.copy(
                status = StatusState.Success(Unit),
                errorMessage = "",
            )
            is SettingsAction.SetError -> state.copy(
                status = StatusState.Error(action.message),
                errorMessage = action.message,
                errorEpoch = if (action.message.isBlank()) state.errorEpoch else state.errorEpoch + 1,
                showLogoutConfirm = false,
                showDeleteConfirm = false,
                deviceBusySyncing = false,
            )
            is SettingsAction.SetDeviceBusySyncEnabled -> state.copy(
                deviceBusySyncEnabled = action.enabled,
            )
            is SettingsAction.SetDeviceBusySyncing -> state.copy(
                deviceBusySyncing = action.syncing,
            )
        }
}
