package com.freewhen.ui.designsystem

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset

fun interface ThemeToggleHandler {
    fun toggle(centerInWindow: Offset)
}

val LocalThemeToggle = staticCompositionLocalOf<ThemeToggleHandler> {
    ThemeToggleHandler { }
}
