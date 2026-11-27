package com.freewhen.ui.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FreeWhenLightColors = lightColorScheme(
    primary = Color(0xFF1F6F5B),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF3D5A80),
    background = Color(0xFFF7F4EF),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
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
