package com.freewhen.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freewhen.core.uikit.Size

/**
 * Единый glass top bar.
 *
 * - Главные табы: [title] = где мы сейчас («Календарь», «Друзья»…) + [actions] (тема).
 * - Вложенные экраны: [navigationIcon] = «Назад», без бренда приложения.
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
            .statusBarsPadding()
            .padding(horizontal = Size.dp12, vertical = Size.dp8)
            .clip(shape)
            .background(FreeWhenColors.Glass)
            .border(
                width = Size.dp1,
                color = FreeWhenColors.Line.copy(alpha = 0.35f),
                shape = shape,
            )
            .padding(
                start = if (navigationIcon != null) Size.dp4 else Size.dp12,
                end = if (actions != null) Size.dp4 else Size.dp12,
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
                color = FreeWhenColors.Ink.copy(alpha = 0.95f),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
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
    label: String = "Назад",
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
