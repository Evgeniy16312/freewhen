package com.freewhen.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import com.freewhen.core.uikit.Size

/**
 * Olive count badge: muted when 0, soft olive ring (mock box-shadow) when count > 0.
 */
@Composable
fun FreeWhenCountBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val active = count > 0
    Box(
        modifier = modifier
            .then(
                if (active) {
                    Modifier
                        .clip(FreeWhenShape.Chip)
                        .background(FreeWhenColors.OliveMuted)
                        .padding(Size.dp4)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = count.toString(),
            modifier = Modifier
                .clip(FreeWhenShape.Chip)
                .background(
                    if (active) FreeWhenColors.Olive else FreeWhenColors.Ink.copy(alpha = 0.06f),
                )
                .padding(horizontal = Size.dp8, vertical = Size.dp4),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            color = if (active) FreeWhenColors.OnOlive else FreeWhenColors.Ink.copy(alpha = 0.4f),
        )
    }
}

@Composable
fun FreeWhenCommentsEntryRow(
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = count > 0
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Card)
            .background(
                brush = if (active) {
                    Brush.verticalGradient(
                        listOf(FreeWhenColors.OnOlive, FreeWhenColors.OliveMuted),
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(FreeWhenColors.OnOlive, FreeWhenColors.OnOlive),
                    )
                },
            )
            .border(
                width = Size.dp1,
                color = if (active) {
                    FreeWhenColors.Olive.copy(alpha = 0.28f)
                } else {
                    FreeWhenColors.Line.copy(alpha = 0.55f)
                },
                shape = FreeWhenShape.Card,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = Size.dp14, vertical = Size.dp12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Size.dp10),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FreeWhenCountBadge(count = count)
        }
        Text(
            text = "›",
            fontWeight = FontWeight.Bold,
            color = if (active) FreeWhenColors.Olive else FreeWhenColors.Ink.copy(alpha = 0.35f),
        )
    }
}

@Composable
fun FreeWhenDayNoteCard(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    saveLabel: String? = null,
    onSave: (() -> Unit)? = null,
    onFocusLost: (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    val commit: () -> Unit = {
        onSave?.invoke() ?: onFocusLost?.invoke()
        keyboard?.hide()
        focusManager.clearFocus()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Card)
            .background(
                brush = Brush.verticalGradient(
                    listOf(FreeWhenColors.OnOlive, FreeWhenColors.OliveMuted),
                ),
            )
            .border(
                width = Size.dp1,
                color = FreeWhenColors.Olive.copy(alpha = 0.12f),
                shape = FreeWhenShape.Card,
            )
            .padding(horizontal = Size.dp14, vertical = Size.dp12),
        verticalArrangement = Arrangement.spacedBy(Size.dp6),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink.copy(alpha = 0.45f),
                letterSpacing = 0.04.em,
            )
            if (!readOnly && saveLabel != null && onSave != null && focused) {
                FreeWhenTextAction(
                    label = saveLabel,
                    onClick = commit,
                )
            }
        }
        if (readOnly) {
            Text(
                text = value.ifBlank { placeholder },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (value.isBlank()) FontWeight.Normal else FontWeight.SemiBold,
                color = if (value.isBlank()) {
                    FreeWhenColors.Ink.copy(alpha = 0.38f)
                } else {
                    FreeWhenColors.Ink
                },
            )
        } else {
            Box {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = FreeWhenColors.Ink.copy(alpha = 0.38f),
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = false,
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = FreeWhenColors.Ink,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    cursorBrush = SolidColor(FreeWhenColors.Olive),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focus ->
                            focused = focus.isFocused
                            if (!focus.isFocused) onFocusLost?.invoke()
                        },
                )
            }
        }
    }
}

@Composable
fun FreeWhenEmptySlotsCard(
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Card)
            .background(FreeWhenColors.Ink.copy(alpha = 0.03f))
            .border(
                width = Size.dp1,
                color = FreeWhenColors.Line.copy(alpha = 0.9f),
                shape = FreeWhenShape.Card,
            )
            .padding(horizontal = Size.dp14, vertical = Size.dp20),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Size.dp4),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Ink,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = FreeWhenColors.Ink.copy(alpha = 0.5f),
        )
        if (actionLabel != null && onAction != null) {
            FreeWhenPrimaryButton(
                label = actionLabel,
                onClick = onAction,
                modifier = Modifier.padding(top = Size.dp10),
            )
        }
    }
}
