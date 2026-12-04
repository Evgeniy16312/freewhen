package com.freewhen.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.freewhen.app.navigation.FreeWhenRoot
import com.freewhen.app.theme.ThemeViewModel
import com.freewhen.app.theme.circularRevealThemeChange
import com.freewhen.ui.designsystem.DarkFreeWhenColors
import com.freewhen.ui.designsystem.FreeWhenTheme
import com.freewhen.ui.designsystem.LightFreeWhenColors
import com.freewhen.ui.designsystem.LocalThemeToggle
import com.freewhen.ui.designsystem.ThemeToggleHandler
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val themeViewModel: ThemeViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        maybeRequestNotificationPermission()
        applySystemBars(darkTheme = themeViewModel.isDark.value)
        // Edge-to-edge: only Compose imePadding handles the keyboard (no ADJUST_RESIZE double-lift).
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        setContent {
            val isDark by themeViewModel.isDark.collectAsStateWithLifecycle()
            DisposableEffect(isDark) {
                applySystemBars(darkTheme = isDark)
                onDispose { }
            }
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

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun applySystemBars(darkTheme: Boolean) {
        val statusBarStyle = if (darkTheme) {
            // Light icons on dark atmosphere
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            // Dark icons on light atmosphere
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        // Floating cream dock — system nav matches atmosphere, not solid olive.
        val navBarColor = if (darkTheme) {
            DarkFreeWhenColors.Background.toArgb()
        } else {
            LightFreeWhenColors.Background.toArgb()
        }
        enableEdgeToEdge(
            statusBarStyle = statusBarStyle,
            navigationBarStyle = if (darkTheme) {
                SystemBarStyle.dark(navBarColor)
            } else {
                SystemBarStyle.light(navBarColor, navBarColor)
            },
        )
    }
}
