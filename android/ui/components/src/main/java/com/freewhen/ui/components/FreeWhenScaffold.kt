package com.freewhen.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.FreeWhenErrorSnackbar

@Composable
fun FreeWhenScaffold(
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    containerColor: Color = FreeWhenColors.Background,
    errorMessage: String = "",
    errorEpoch: Int = 0,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = topBar,
        bottomBar = bottomBar,
        containerColor = containerColor,
        // Top safe area: FreeWhenTopBar / FreeWhenNavHeader (status + cutout).
        // Content only needs nav-bar inset (bottom).
        contentWindowInsets = WindowInsets.navigationBars,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            content(padding)
            FreeWhenErrorSnackbar(
                message = errorMessage,
                epoch = errorEpoch,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = padding.calculateBottomPadding()),
            )
        }
    }
}
