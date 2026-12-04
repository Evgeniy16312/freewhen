package com.freewhen.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.freewhen.core.uikit.Size

@Composable
fun FreeWhenMetaChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Text(
        text = text,
        modifier = modifier
            .clip(FreeWhenShape.Chip)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .background(FreeWhenColors.OliveMuted)
            .padding(horizontal = Size.dp12, vertical = Size.dp6),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = FreeWhenColors.Olive,
    )
}

@Composable
fun FreeWhenCompactChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier
            .clip(FreeWhenShape.Chip)
            .background(FreeWhenColors.OliveMuted)
            .padding(horizontal = Size.dp8, vertical = Size.dp4),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = FreeWhenColors.Olive,
    )
}
