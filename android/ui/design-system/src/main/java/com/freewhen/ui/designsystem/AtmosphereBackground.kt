package com.freewhen.ui.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Living Atmosphere — soft drifting color orbs behind content. */
@Composable
fun AtmosphereBackground(
    modifier: Modifier = Modifier,
) {
    val colors = FreeWhenColors
    val transition = rememberInfiniteTransition(label = "atmosphere")
    val t1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orb1",
    )
    val t2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orb2",
    )
    val t3 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orb3",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.Background),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun orb(
                color: Color,
                cx: Float,
                cy: Float,
                radius: Float,
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = radius,
                    ),
                    radius = radius,
                    center = Offset(cx, cy),
                )
            }
            orb(
                color = colors.OrbA,
                cx = w * (0.08f + 0.06f * t1),
                cy = h * (0.06f + 0.04f * t2),
                radius = w * 0.55f,
            )
            orb(
                color = colors.OrbB,
                cx = w * (0.92f - 0.05f * t2),
                cy = h * (0.72f + 0.05f * t1),
                radius = w * 0.48f,
            )
            orb(
                color = colors.OrbC,
                cx = w * (0.42f + 0.08f * t3),
                cy = h * (0.45f - 0.06f * t2),
                radius = w * 0.38f,
            )
        }
    }
}
