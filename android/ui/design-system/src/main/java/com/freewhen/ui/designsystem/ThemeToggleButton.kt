package com.freewhen.ui.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.freewhen.core.uikit.Size
import com.freewhen.ui.designsystem.R

@Composable
fun ThemeToggleButton(
    modifier: Modifier = Modifier,
) {
    val isDark = LocalDarkTheme.current
    val toggle = LocalThemeToggle.current
    var center by remember { mutableStateOf(Offset.Zero) }
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(Size.dp40)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInWindow()
                center = Offset(
                    x = pos.x + coords.size.width / 2f,
                    y = pos.y + coords.size.height / 2f,
                )
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = { toggle.toggle(center) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = isDark,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(tween(280), initialScale = 0.6f))
                    .togetherWith(fadeOut(tween(160)) + scaleOut(tween(200), targetScale = 0.6f))
            },
            label = "theme_icon",
        ) { dark ->
            Icon(
                imageVector = if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = stringResource(
                    if (dark) R.string.ds_theme_light_cd else R.string.ds_theme_dark_cd,
                ),
                tint = FreeWhenColors.Ink,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
