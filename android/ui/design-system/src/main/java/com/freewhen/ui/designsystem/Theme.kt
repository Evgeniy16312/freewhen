package com.freewhen.ui.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private fun materialScheme(
    palette: FreeWhenColorScheme,
    darkTheme: Boolean,
) = if (darkTheme) {
    darkColorScheme(
        primary = palette.Olive,
        onPrimary = palette.OnOlive,
        secondary = palette.Ink,
        onSecondary = palette.Surface,
        tertiary = palette.OliveMuted,
        background = palette.Background,
        onBackground = palette.Ink,
        surface = palette.Surface,
        onSurface = palette.Ink,
        surfaceVariant = palette.OliveMuted,
        onSurfaceVariant = palette.Ink,
        outline = palette.Line,
        error = palette.Danger,
        onError = palette.OnOlive,
    )
} else {
    lightColorScheme(
        primary = palette.Olive,
        onPrimary = palette.OnOlive,
        secondary = palette.Ink,
        onSecondary = palette.Surface,
        tertiary = palette.OliveMuted,
        background = palette.Background,
        onBackground = palette.Ink,
        surface = palette.Surface,
        onSurface = palette.Ink,
        surfaceVariant = palette.OliveMuted,
        onSurfaceVariant = palette.Ink,
        outline = palette.Line,
        error = palette.Danger,
        onError = palette.OnOlive,
    )
}

@Composable
fun FreeWhenTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    // Instant palette swap — visual transition is the Telegram-style circular reveal.
    val palette = if (darkTheme) DarkFreeWhenColors else LightFreeWhenColors
    CompositionLocalProvider(
        LocalFreeWhenColors provides palette,
        LocalDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = materialScheme(palette, darkTheme),
            content = content,
        )
    }
}
