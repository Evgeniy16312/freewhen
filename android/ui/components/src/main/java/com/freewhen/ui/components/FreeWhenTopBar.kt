package com.freewhen.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.freewhen.ui.designsystem.FreeWhenTopBar as DesignFreeWhenTopBar
import com.freewhen.ui.designsystem.ThemeToggleButton

/**
 * Обёртка над design-system top bar.
 * По умолчанию справа — переключатель темы (главные табы).
 */
@Composable
fun FreeWhenTopBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = { ThemeToggleButton() },
) {
    DesignFreeWhenTopBar(
        modifier = modifier,
        title = title,
        navigationIcon = navigationIcon,
        actions = actions,
    )
}
