package com.freewhen.ui.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val FreeWhenLightColors = lightColorScheme(
    primary = FreeWhenColors.Olive,
    onPrimary = FreeWhenColors.OnOlive,
    secondary = FreeWhenColors.Ink,
    onSecondary = FreeWhenColors.Surface,
    tertiary = FreeWhenColors.OliveMuted,
    background = FreeWhenColors.Background,
    onBackground = FreeWhenColors.Ink,
    surface = FreeWhenColors.Surface,
    onSurface = FreeWhenColors.Ink,
    surfaceVariant = FreeWhenColors.OliveMuted,
    onSurfaceVariant = FreeWhenColors.Ink,
    outline = FreeWhenColors.Line,
    error = FreeWhenColors.Danger,
    onError = FreeWhenColors.OnOlive,
)

@Composable
fun FreeWhenTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = FreeWhenLightColors,
        content = content,
    )
}
