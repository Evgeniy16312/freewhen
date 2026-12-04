package com.freewhen.feature.calendar.presentation.settings

import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    delegate: SettingsIntentDelegate,
    reducer: SettingsReducer,
) : MviViewModel<
    SettingsState,
    SettingsAction,
    SettingsIntent,
    SettingsEffect,
    SettingsIntentDelegate,
    >(
    initState = SettingsState(),
    reducer = reducer,
    delegate = delegate,
) {
    fun bindVersion(versionName: String) {
        delegate.load(versionName)
    }

    override fun handleIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.OnOpenPrivacy -> delegate.openPrivacy()
            SettingsIntent.OnLogoutClick -> delegate.askLogout()
            SettingsIntent.OnLogoutDismiss -> delegate.dismissLogout()
            SettingsIntent.OnLogoutConfirm -> delegate.confirmLogout()
            SettingsIntent.OnDeleteClick -> delegate.askDelete()
            SettingsIntent.OnDeleteDismiss -> delegate.dismissDelete()
            SettingsIntent.OnDeleteConfirm -> delegate.confirmDelete()
            SettingsIntent.OnEditClick -> delegate.openEdit()
            SettingsIntent.OnEditDismiss -> delegate.dismissEdit()
            SettingsIntent.OnEditSave ->
                delegate.saveEdit(
                    nameDraft = viewState.editNameDraft,
                    phoneDraft = viewState.editPhoneDraft,
                )
            is SettingsIntent.OnEditNameChanged -> delegate.setEditName(intent.value)
            is SettingsIntent.OnEditPhoneChanged -> delegate.setEditPhone(intent.value)
            is SettingsIntent.OnAvatarPicked -> delegate.saveAvatar(intent.uri)
            SettingsIntent.OnAvatarClear -> delegate.clearAvatar()
            SettingsIntent.OnToggleDeviceBusySync -> delegate.toggleDeviceBusySync(
                currentlyEnabled = viewState.deviceBusySyncEnabled,
            )
            SettingsIntent.OnSyncDeviceBusyNow -> delegate.syncDeviceBusyNow()
            SettingsIntent.OnCalendarPermissionGranted ->
                delegate.onCalendarPermissionGranted()
            SettingsIntent.OnCalendarPermissionDenied ->
                delegate.onCalendarPermissionDenied()
        }
    }
}
