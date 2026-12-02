package com.freewhen.app.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freewhen.data.local.ThemeSettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val themeSettingsStore: ThemeSettingsStore,
) : ViewModel() {

    val isDark: StateFlow<Boolean> = themeSettingsStore.isDarkFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    fun setDark(dark: Boolean) {
        viewModelScope.launch {
            themeSettingsStore.setDark(dark)
        }
    }
}
