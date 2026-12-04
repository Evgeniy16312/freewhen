package com.freewhen.ui.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freewhen.core.uikit.Size
import kotlinx.coroutines.delay

private const val SnackbarEnterMs = 280
private const val SnackbarExitMs = 240
private const val SnackbarVisibleMs = 3_000L

/**
 * Animated error snackbar: slides/fades in, stays ~3s, then slides/fades out.
 * Pass [epoch] from MVI (bumped on each SetError) so the same text can re-show.
 */
@Composable
fun FreeWhenErrorSnackbar(
    message: String,
    epoch: Int,
    modifier: Modifier = Modifier,
    durationMs: Long = SnackbarVisibleMs,
) {
    var visible by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }

    LaunchedEffect(epoch, message) {
        if (message.isBlank() || epoch <= 0) {
            visible = false
            return@LaunchedEffect
        }
        text = message
        visible = true
        delay(durationMs)
        visible = false
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = tween(SnackbarEnterMs),
            initialOffsetY = { it },
        ) + fadeIn(animationSpec = tween(SnackbarEnterMs)),
        exit = slideOutVertically(
            animationSpec = tween(SnackbarExitMs),
            targetOffsetY = { it },
        ) + fadeOut(animationSpec = tween(SnackbarExitMs)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Size.dp16, vertical = Size.dp12),
    ) {
        Surface(
            shape = FreeWhenShape.Card,
            color = FreeWhenColors.Danger,
            shadowElevation = 6.dp,
            tonalElevation = 0.dp,
        ) {
            Text(
                text = text,
                color = FreeWhenColors.OnOlive,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(
                    horizontal = Size.dp16,
                    vertical = Size.dp14,
                ),
            )
        }
    }
}
