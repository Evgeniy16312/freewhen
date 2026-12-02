package com.freewhen.app.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freewhen.data.local.ThemeSettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val themeSettingsStore: ThemeSettingsStore,
) : ViewModel() {

    private val _isDark = MutableStateFlow(false)
    val isDark: StateFlow<Boolean> = _isDark.asStateFlow()

    init {
        viewModelScope.launch {
            themeSettingsStore.isDarkFlow.collect { dark ->
                _isDark.value = dark
            }
        }
    }

    /** Applies theme immediately so circular reveal can paint the new palette under the overlay. */
    fun setDark(dark: Boolean) {
        if (_isDark.value == dark) return
        _isDark.value = dark
        viewModelScope.launch {
            themeSettingsStore.setDark(dark)
        }
    }
}
