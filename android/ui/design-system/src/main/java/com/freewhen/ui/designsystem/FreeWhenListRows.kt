package com.freewhen.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.freewhen.core.uikit.Size

@Composable
fun FreeWhenSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Control)
            .background(FreeWhenColors.Ink.copy(alpha = 0.05f))
            .padding(horizontal = Size.dp12, vertical = Size.dp10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Size.dp8),
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = stringResource(R.string.ds_search),
            tint = FreeWhenColors.Ink.copy(alpha = 0.4f),
            modifier = Modifier.size(Size.dp20),
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = FreeWhenColors.Ink),
            cursorBrush = SolidColor(FreeWhenColors.Olive),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FreeWhenColors.Ink.copy(alpha = 0.4f),
                    )
                }
                inner()
            },
        )
    }
}

@Composable
fun FreeWhenAvatarTile(
    initials: String,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    Box(
        modifier = modifier
            .size(Size.dp40)
            .clip(FreeWhenShape.Avatar)
            .background(
                if (muted) FreeWhenColors.Busy else FreeWhenColors.OliveMuted,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials.take(1).uppercase(),
            fontWeight = FontWeight.Bold,
            color = if (muted) {
                FreeWhenColors.Ink.copy(alpha = 0.55f)
            } else {
                FreeWhenColors.Olive
            },
        )
    }
}

@Composable
fun FreeWhenPersonRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    initials: String = title.take(1),
    mutedAvatar: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Card)
            .background(FreeWhenColors.Ink.copy(alpha = 0.03f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(Size.dp10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Size.dp10),
    ) {
        FreeWhenAvatarTile(initials = initials, muted = mutedAvatar)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = FreeWhenColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = FreeWhenColors.Ink.copy(alpha = 0.5f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun FreeWhenSelectableRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Control)
            .background(
                if (selected) FreeWhenColors.OliveMuted else FreeWhenColors.Ink.copy(alpha = 0.03f),
            )
            .then(
                if (selected) {
                    Modifier.border(
                        width = Size.dp1,
                        color = FreeWhenColors.Olive.copy(alpha = 0.35f),
                        shape = FreeWhenShape.Control,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = Size.dp12, vertical = Size.dp12),
        horizontalArrangement = Arrangement.spacedBy(Size.dp12),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = Size.dp2)
                .size(Size.dp18)
                .clip(CircleShape)
                .border(
                    width = Size.dp2,
                    color = if (selected) FreeWhenColors.Olive else FreeWhenColors.Line,
                    shape = CircleShape,
                )
                .padding(Size.dp4)
                .then(
                    if (selected) {
                        Modifier
                            .clip(CircleShape)
                            .background(FreeWhenColors.Olive)
                    } else {
                        Modifier
                    },
                ),
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = FreeWhenColors.Ink,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = FreeWhenColors.Ink.copy(alpha = 0.55f),
            )
        }
    }
}

/** Glass group for settings rows (Style B · Settings 02). */
@Composable
fun FreeWhenSettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Card)
            .background(FreeWhenColors.OnOlive.copy(alpha = 0.72f))
            .border(
                width = Size.dp1,
                color = FreeWhenColors.Line.copy(alpha = 0.5f),
                shape = FreeWhenShape.Card,
            )
            .padding(horizontal = Size.dp12, vertical = Size.dp4),
        content = content,
    )
}

@Composable
fun FreeWhenSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Size.dp2, vertical = Size.dp12),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
                modifier = Modifier.weight(1f),
            )
            if (!value.isNullOrBlank()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = FreeWhenColors.Ink.copy(alpha = 0.45f),
                )
            }
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Size.dp1)
                    .background(FreeWhenColors.Line.copy(alpha = 0.55f)),
            )
        }
    }
}

@Composable
fun FreeWhenNotificationRow(
    title: String,
    subtitle: String,
    unread: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Card)
            .background(FreeWhenColors.Ink.copy(alpha = 0.03f))
            .clickable(onClick = onClick)
            .padding(Size.dp12),
        horizontalArrangement = Arrangement.spacedBy(Size.dp10),
    ) {
        Box(
            modifier = Modifier
                .padding(top = Size.dp4)
                .size(Size.dp10)
                .clip(CircleShape)
                .background(if (unread) FreeWhenColors.Olive else FreeWhenColors.Line),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = FreeWhenColors.Ink,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = FreeWhenColors.Ink.copy(alpha = 0.5f),
            )
        }
    }
}
