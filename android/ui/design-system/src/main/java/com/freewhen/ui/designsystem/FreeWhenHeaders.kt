package com.freewhen.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import com.freewhen.core.uikit.Size

/**
 * @param respectStatusBars как у старого [FreeWhenTopBar]: отступ под статус-бар / вырез.
 * Ставь false, если сверху уже есть glass [FreeWhenTopBar] (табы друзей/ленты/профиля).
 */
@Composable
fun FreeWhenScreenTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    respectStatusBars: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (respectStatusBars) Modifier.freeWhenTopSafePadding() else Modifier)
            .padding(top = Size.dp8),
        verticalArrangement = Arrangement.spacedBy(Size.dp4),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = FreeWhenColors.Ink.copy(alpha = 0.55f),
            )
        }
    }
}

/** Style B: close · title · text action. */
@Composable
fun FreeWhenSheetHeader(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    closeContentDescription: String = stringResource(R.string.ds_close),
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FreeWhenIconAction(
            onClick = onClose,
            contentDescription = closeContentDescription,
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = null,
                tint = FreeWhenColors.Ink,
            )
        }
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .padding(start = Size.dp10),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (actionLabel != null && onAction != null) {
            FreeWhenTextAction(
                label = actionLabel,
                onClick = onAction,
            )
        }
    }
}

@Composable
fun FreeWhenNavHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    backContentDescription: String = stringResource(R.string.ds_back),
    respectStatusBars: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (respectStatusBars) Modifier.freeWhenTopSafePadding() else Modifier)
            .padding(top = Size.dp4, bottom = Size.dp4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FreeWhenIconAction(
            onClick = onBack,
            contentDescription = backContentDescription,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = null,
                tint = FreeWhenColors.Ink,
            )
        }
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .padding(start = Size.dp10),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (actionLabel != null && onAction != null) {
            FreeWhenTextAction(
                label = actionLabel,
                onClick = onAction,
            )
        } else {
            Box(modifier = Modifier.size(Size.dp40))
        }
    }
}

@Composable
fun FreeWhenIconAction(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(Size.dp40)
            .clip(FreeWhenShape.IconButton)
            .background(FreeWhenColors.Ink.copy(alpha = 0.06f))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

enum class FreeWhenTextActionTone {
    Primary,
    Danger,
    Neutral,
}

@Composable
fun FreeWhenTextAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: FreeWhenTextActionTone = FreeWhenTextActionTone.Primary,
) {
    val color = when {
        !enabled -> FreeWhenColors.Ink.copy(alpha = 0.35f)
        tone == FreeWhenTextActionTone.Danger -> FreeWhenColors.Danger
        tone == FreeWhenTextActionTone.Neutral -> FreeWhenColors.Ink.copy(alpha = 0.7f)
        else -> FreeWhenColors.Olive
    }
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
    ) {
        Text(
            text = label,
            color = color,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun FreeWhenSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = FreeWhenColors.Ink.copy(alpha = 0.5f),
        letterSpacing = 0.04.em,
    )
}

@Composable
fun FreeWhenMonthPagerHeader(
    title: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onPrev) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.ds_month_prev_cd),
                tint = FreeWhenColors.Olive,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = FreeWhenColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = onNext) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = stringResource(R.string.ds_month_next_cd),
                tint = FreeWhenColors.Olive,
            )
        }
    }
}

@Composable
fun FreeWhenHeaderActionsRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        content = content,
    )
}
