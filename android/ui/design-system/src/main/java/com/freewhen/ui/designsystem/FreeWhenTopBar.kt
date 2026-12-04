package com.freewhen.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freewhen.core.uikit.Size

/** Status bar + вырез камеры — единый отступ для всех верхних баров. */
@Composable
fun Modifier.freeWhenTopSafePadding(): Modifier =
    windowInsetsPadding(
        WindowInsets.safeDrawing
            .only(WindowInsetsSides.Top)
            .union(WindowInsets.statusBars)
            .union(WindowInsets.displayCutout.only(WindowInsetsSides.Top)),
    )

/**
 * Единый glass top bar.
 *
 * - Главные табы: [title] + [actions]
 * - Вложенные экраны: [navigationIcon] = «Назад»
 */
@Composable
fun FreeWhenTopBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .freeWhenTopSafePadding()
            .padding(horizontal = Size.dp12, vertical = Size.dp8)
            .clip(shape)
            .background(FreeWhenColors.Glass)
            .border(
                width = Size.dp1,
                color = FreeWhenColors.Line.copy(alpha = 0.35f),
                shape = shape,
            )
            .padding(
                start = if (navigationIcon != null) Size.dp4 else Size.dp14,
                end = if (actions != null) Size.dp4 else Size.dp14,
                top = Size.dp4,
                bottom = Size.dp4,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (navigationIcon != null) {
            navigationIcon()
        }
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                modifier = Modifier.padding(
                    start = if (navigationIcon != null) Size.dp10 else 0.dp,
                ),
                color = FreeWhenColors.Ink.copy(alpha = 0.95f),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (actions != null) {
            actions()
        }
    }
}

/** Кнопка «Назад» для вложенных экранов. */
@Composable
fun FreeWhenBackIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.ds_back),
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = label,
            tint = FreeWhenColors.Ink,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            color = FreeWhenColors.Ink,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = Size.dp4),
        )
    }
}
