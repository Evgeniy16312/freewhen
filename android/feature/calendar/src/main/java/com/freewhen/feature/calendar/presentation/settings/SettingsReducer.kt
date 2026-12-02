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
            is SettingsAction.SetAccountLabel -> state.copy(accountLabel = action.label)
            SettingsAction.ShowDeleteConfirm -> state.copy(showDeleteConfirm = true)
            SettingsAction.HideDeleteConfirm -> state.copy(showDeleteConfirm = false)
            SettingsAction.SetDeleting -> state.copy(
                status = StatusState.Loading,
                showDeleteConfirm = false,
                errorMessage = "",
            )
            is SettingsAction.SetError -> state.copy(
                status = StatusState.Error(action.message),
                errorMessage = action.message,
                showDeleteConfirm = false,
            )
        }
}
