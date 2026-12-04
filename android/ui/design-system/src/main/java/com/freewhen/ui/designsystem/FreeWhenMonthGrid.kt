package com.freewhen.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.freewhen.core.uikit.Size

@Composable
fun FreeWhenWeekdayRow(
    labels: List<String>,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth()) {
        labels.forEach { label ->
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink.copy(alpha = 0.45f),
            )
        }
    }
}

@Composable
fun FreeWhenMonthDayCell(
    dayNumber: String?,
    isToday: Boolean,
    hasFree: Boolean,
    hasBusy: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = FreeWhenShape.Tile
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(
                when {
                    dayNumber == null -> FreeWhenColors.Background.copy(alpha = 0.35f)
                    isToday -> FreeWhenColors.OliveMuted
                    else -> FreeWhenColors.OnOlive
                },
            )
            .then(
                if (isToday) {
                    Modifier.border(Size.dp1, FreeWhenColors.Olive, shape)
                } else {
                    Modifier
                },
            )
            .then(
                if (dayNumber != null && onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(Size.dp4),
        contentAlignment = Alignment.Center,
    ) {
        if (dayNumber != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = dayNumber,
                    color = FreeWhenColors.Ink,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Size.dp4)) {
                    if (hasBusy) {
                        Box(
                            modifier = Modifier
                                .size(Size.dp4)
                                .clip(CircleShape)
                                .background(FreeWhenColors.BusyAccent),
                        )
                    }
                    if (hasFree) {
                        Box(
                            modifier = Modifier
                                .size(Size.dp4)
                                .clip(CircleShape)
                                .background(FreeWhenColors.Olive),
                        )
                    }
                }
            }
        }
    }
}
