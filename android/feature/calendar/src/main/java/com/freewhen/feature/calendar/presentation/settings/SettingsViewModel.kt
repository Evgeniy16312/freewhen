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
            SettingsIntent.OnDeleteClick -> delegate.askDelete()
            SettingsIntent.OnDeleteDismiss -> delegate.dismissDelete()
            SettingsIntent.OnDeleteConfirm -> delegate.confirmDelete()
        }
    }
}
