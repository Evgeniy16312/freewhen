package com.freewhen.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.freewhen.ui.designsystem.FreeWhenColors

@Composable
fun FreeWhenScaffold(
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    containerColor: Color = FreeWhenColors.Background,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = topBar,
        bottomBar = bottomBar,
        containerColor = containerColor,
        // Top safe area: FreeWhenTopBar / FreeWhenNavHeader (status + cutout).
        // Content only needs nav-bar inset (bottom).
        contentWindowInsets = WindowInsets.navigationBars,
        content = content,
    )
}
