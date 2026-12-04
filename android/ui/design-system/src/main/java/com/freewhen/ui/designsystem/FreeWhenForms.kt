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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.freewhen.core.uikit.Size

@Composable
fun FreeWhenPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth(),
        shape = FreeWhenShape.Card,
        colors = ButtonDefaults.buttonColors(
            containerColor = FreeWhenColors.Olive,
            contentColor = FreeWhenColors.OnOlive,
            disabledContainerColor = FreeWhenColors.Olive.copy(alpha = 0.4f),
            disabledContentColor = FreeWhenColors.OnOlive.copy(alpha = 0.8f),
        ),
    ) {
        if (loading) {
            ButtonContentLoader(size = 18.dp, color = FreeWhenColors.OnOlive)
        } else {
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = Size.dp4),
            )
        }
    }
}

/** Solid danger CTA — e.g. «Удалить аккаунт» (Settings · 02). */
@Composable
fun FreeWhenDangerButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth(),
        shape = FreeWhenShape.Control,
        colors = ButtonDefaults.buttonColors(
            containerColor = FreeWhenColors.Danger,
            contentColor = FreeWhenColors.OnOlive,
            disabledContainerColor = FreeWhenColors.Danger.copy(alpha = 0.4f),
            disabledContentColor = FreeWhenColors.OnOlive.copy(alpha = 0.8f),
        ),
    ) {
        if (loading) {
            ButtonContentLoader(size = 18.dp, color = FreeWhenColors.OnOlive)
        } else {
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = Size.dp4),
            )
        }
    }
}

@Composable
fun FreeWhenOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions? = null,
    keyboardActions: KeyboardActions? = null,
    prefix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val resolvedOptions = keyboardOptions ?: KeyboardOptions(imeAction = ImeAction.Done)
    val resolvedActions = keyboardActions ?: KeyboardActions(
        onDone = {
            keyboard?.hide()
            focusManager.clearFocus()
        },
    )
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 6,
        enabled = enabled,
        shape = FreeWhenShape.Control,
        colors = freeWhenFieldColors(),
        visualTransformation = visualTransformation,
        keyboardOptions = resolvedOptions,
        keyboardActions = resolvedActions,
        prefix = prefix,
        supportingText = supportingText,
    )
}

@Composable
fun FreeWhenComposer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val sendCd = stringResource(R.string.ds_send)
    val canSend = enabled && value.isNotBlank()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Size.dp8),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(FreeWhenShape.Control)
                .background(FreeWhenColors.Surface)
                .border(Size.dp1, FreeWhenColors.Line, FreeWhenShape.Control)
                .padding(horizontal = Size.dp14, vertical = Size.dp12),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = FreeWhenColors.Ink.copy(alpha = 0.4f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = FreeWhenColors.Ink),
                cursorBrush = SolidColor(FreeWhenColors.Olive),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val interaction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(Size.dp48)
                .clip(FreeWhenShape.Control)
                .background(
                    if (canSend) FreeWhenColors.Olive else FreeWhenColors.Olive.copy(alpha = 0.4f),
                )
                .semantics { contentDescription = sendCd }
                .clickable(
                    enabled = canSend,
                    indication = null,
                    interactionSource = interaction,
                    onClick = onSend,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "↑",
                color = FreeWhenColors.OnOlive,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun FreeWhenMessageBubble(
    text: String,
    outgoing: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = if (outgoing) FreeWhenShape.BubbleOutgoing else FreeWhenShape.BubbleIncoming
    val bg = if (outgoing) FreeWhenColors.OliveMuted else FreeWhenColors.Surface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (outgoing) Size.dp32 else 0.dp,
                end = if (outgoing) 0.dp else Size.dp32,
            ),
        contentAlignment = if (outgoing) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Text(
            text = text,
            modifier = Modifier
                .clip(shape)
                .background(bg)
                .then(
                    if (!outgoing) {
                        Modifier.border(Size.dp1, FreeWhenColors.Line, shape)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = Size.dp12, vertical = Size.dp10),
            style = MaterialTheme.typography.bodyMedium,
            color = FreeWhenColors.Ink,
        )
    }
}

/**
 * Profile identity card — Style B · 03 Glass + CTA.
 *
 * Top: glass row (avatar + name/email). Optional olive CTA below when action needed.
 */
@Composable
fun FreeWhenProfileHero(
    name: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    initials: String = name.take(1),
    meta: String? = null,
    ctaTitle: String? = null,
    ctaSubtitle: String? = null,
    avatar: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onCtaClick: (() -> Unit)? = null,
) {
    val cardInteraction = remember { MutableInteractionSource() }
    val ctaInteraction = remember { MutableInteractionSource() }
    val openProfile = onClick
    val openCta = onCtaClick ?: onClick

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Card)
            .background(FreeWhenColors.OnOlive.copy(alpha = 0.72f))
            .border(
                width = Size.dp1,
                color = FreeWhenColors.Line.copy(alpha = 0.55f),
                shape = FreeWhenShape.Card,
            )
            .padding(Size.dp14),
        verticalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (openProfile != null) {
                        Modifier.clickable(
                            indication = null,
                            interactionSource = cardInteraction,
                            onClick = openProfile,
                        )
                    } else {
                        Modifier
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Size.dp12),
        ) {
            if (avatar != null) {
                avatar()
            } else {
                Box(
                    modifier = Modifier
                        .size(Size.dp56)
                        .clip(FreeWhenShape.HeroAvatar)
                        .background(FreeWhenColors.OliveMuted)
                        .border(
                            width = Size.dp1,
                            color = FreeWhenColors.Olive.copy(alpha = 0.18f),
                            shape = FreeWhenShape.HeroAvatar,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initials.take(1).uppercase(),
                        color = FreeWhenColors.Olive,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FreeWhenColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (ctaTitle.isNullOrBlank() && !meta.isNullOrBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FreeWhenColors.Olive,
                        modifier = Modifier.padding(top = Size.dp4),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (!ctaTitle.isNullOrBlank() && openCta != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(FreeWhenShape.Control)
                    .background(FreeWhenColors.Olive)
                    .clickable(
                        indication = null,
                        interactionSource = ctaInteraction,
                        onClick = openCta,
                    )
                    .padding(horizontal = Size.dp12, vertical = Size.dp12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ctaTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = FreeWhenColors.OnOlive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!ctaSubtitle.isNullOrBlank()) {
                        Text(
                            text = ctaSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FreeWhenColors.OnOlive.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = "›",
                    fontWeight = FontWeight.Bold,
                    color = FreeWhenColors.OnOlive,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
fun FreeWhenStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(FreeWhenShape.Card)
            .background(FreeWhenColors.Ink.copy(alpha = 0.03f))
            .padding(Size.dp12),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Ink,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Ink.copy(alpha = 0.5f),
        )
    }
}

@Composable
fun FreeWhenBrandHero(
    brand: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    respectStatusBars: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (respectStatusBars) Modifier.freeWhenTopSafePadding() else Modifier)
            .padding(top = Size.dp16),
        verticalArrangement = Arrangement.spacedBy(Size.dp4),
    ) {
        Text(
            text = brand,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Black,
            color = FreeWhenColors.Ink,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = FreeWhenColors.Ink.copy(alpha = 0.55f),
        )
    }
}
