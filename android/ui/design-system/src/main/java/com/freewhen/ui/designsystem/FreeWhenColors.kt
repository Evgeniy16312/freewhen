package com.freewhen.ui.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Living Atmosphere (light) + Night Olive Glass (dark).
 * Access via [FreeWhenColors] inside Compose.
 */
data class FreeWhenColorScheme(
    val Olive: Color,
    val OliveMuted: Color,
    val Background: Color,
    val Surface: Color,
    val Glass: Color,
    val Ink: Color,
    val Busy: Color,
    val BusyAccent: Color,
    val BusyRing: Color,
    val Line: Color,
    val OnOlive: Color,
    val Danger: Color,
    val OrbA: Color,
    val OrbB: Color,
    val OrbC: Color,
)

val LightFreeWhenColors = FreeWhenColorScheme(
    Olive = Color(0xFF556B2F),
    OliveMuted = Color(0xFFE7EBD9),
    Background = Color(0xFFEEF0E6),
    Surface = Color(0xFFF7F5EE),
    Glass = Color(0xB8FFFDF8),
    Ink = Color(0xFF1F1C17),
    Busy = Color(0xFFD6D2C8),
    BusyAccent = Color(0xFF8A7B65),
    BusyRing = Color(0xFFEBE6DC),
    Line = Color(0xFFC9C3B5),
    OnOlive = Color(0xFFFFFDF8),
    Danger = Color(0xFFB42318),
    OrbA = Color(0xFFB7C891),
    OrbB = Color(0xFF8FA06A),
    OrbC = Color(0xFFD6D2C8),
)

val DarkFreeWhenColors = FreeWhenColorScheme(
    Olive = Color(0xFF8FA66A),
    OliveMuted = Color(0xFF2F3524),
    Background = Color(0xFF17150F),
    Surface = Color(0xFF242018),
    Glass = Color(0x14FFFDF8),
    Ink = Color(0xFFF5F2EA),
    Busy = Color(0xFF3D3A32),
    BusyAccent = Color(0xFFB5A48A),
    BusyRing = Color(0xFF3A342C),
    Line = Color(0xFF3F3B32),
    OnOlive = Color(0xFF17150F),
    Danger = Color(0xFFE06B63),
    OrbA = Color(0xFF556B2F),
    OrbB = Color(0xFF3D4A28),
    OrbC = Color(0xFF2A281F),
)

val LocalFreeWhenColors = staticCompositionLocalOf { LightFreeWhenColors }

val LocalDarkTheme = staticCompositionLocalOf { false }

/** Current palette — only from @Composable. */
val FreeWhenColors: FreeWhenColorScheme
    @Composable
    @ReadOnlyComposable
    get() = LocalFreeWhenColors.current
