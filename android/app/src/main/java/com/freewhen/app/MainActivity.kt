package com.freewhen.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.freewhen.app.navigation.FreeWhenRoot
import com.freewhen.app.theme.ThemeViewModel
import com.freewhen.app.theme.circularRevealThemeChange
import com.freewhen.ui.designsystem.FreeWhenTheme
import com.freewhen.ui.designsystem.LocalThemeToggle
import com.freewhen.ui.designsystem.ThemeToggleHandler
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val themeViewModel: ThemeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDark by themeViewModel.isDark.collectAsStateWithLifecycle()
            val toggleHandler = ThemeToggleHandler { center: Offset ->
                val nextDark = !themeViewModel.isDark.value
                circularRevealThemeChange(
                    centerX = center.x.toInt(),
                    centerY = center.y.toInt(),
                ) {
                    themeViewModel.setDark(nextDark)
                }
            }
            CompositionLocalProvider(LocalThemeToggle provides toggleHandler) {
                FreeWhenTheme(darkTheme = isDark) {
                    FreeWhenRoot()
                }
            }
        }
    }
}
