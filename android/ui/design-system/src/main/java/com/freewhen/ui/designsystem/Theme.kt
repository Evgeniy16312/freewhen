package com.freewhen.ui.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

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
private fun animatePalette(target: FreeWhenColorScheme): FreeWhenColorScheme {
    @Composable
    fun anim(c: Color) = animateColorAsState(c, tween(420), label = "fw_color").value
    return FreeWhenColorScheme(
        Olive = anim(target.Olive),
        OliveMuted = anim(target.OliveMuted),
        Background = anim(target.Background),
        Surface = anim(target.Surface),
        Glass = anim(target.Glass),
        Ink = anim(target.Ink),
        Busy = anim(target.Busy),
        Line = anim(target.Line),
        OnOlive = anim(target.OnOlive),
        Danger = anim(target.Danger),
        OrbA = anim(target.OrbA),
        OrbB = anim(target.OrbB),
        OrbC = anim(target.OrbC),
    )
}

@Composable
fun FreeWhenTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val target = if (darkTheme) DarkFreeWhenColors else LightFreeWhenColors
    val palette = animatePalette(target)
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
