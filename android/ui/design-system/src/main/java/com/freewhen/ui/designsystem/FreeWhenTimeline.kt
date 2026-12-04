package com.freewhen.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.freewhen.core.uikit.Size

enum class FreeWhenTimelineTone {
    Start,
    End,
}

@Composable
fun FreeWhenTimelineDot(
    tone: FreeWhenTimelineTone,
    modifier: Modifier = Modifier,
) {
    val fill = when (tone) {
        FreeWhenTimelineTone.Start -> FreeWhenColors.Olive
        FreeWhenTimelineTone.End -> FreeWhenColors.BusyAccent
    }
    val ring = when (tone) {
        FreeWhenTimelineTone.Start -> FreeWhenColors.OliveMuted
        FreeWhenTimelineTone.End -> FreeWhenColors.BusyRing
    }
    Box(
        modifier = modifier
            .size(Size.dp12)
            .clip(CircleShape)
            .background(fill)
            .border(width = Size.dp4, color = ring, shape = CircleShape),
    )
}

@Composable
fun FreeWhenTimelineRail(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .padding(start = Size.dp4)
            .width(Size.dp2)
            .height(Size.dp16)
            .background(FreeWhenColors.Line),
    )
}

@Composable
fun FreeWhenTimelineTimeRow(
    label: String,
    time: String,
    tone: FreeWhenTimelineTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Control)
            .clickable(onClick = onClick)
            .padding(vertical = Size.dp4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        FreeWhenTimelineDot(tone = tone)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = FreeWhenColors.Ink.copy(alpha = 0.5f),
            )
            Text(
                text = time,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
            )
        }
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = FreeWhenColors.Ink.copy(alpha = 0.45f),
            )
        }
    }
}

enum class FreeWhenSlotTone {
    Free,
    Busy,
    Meeting,
}

@Composable
fun FreeWhenSlotCard(
    timeRange: String,
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    isFree: Boolean = true,
    tone: FreeWhenSlotTone? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val resolved = tone ?: if (isFree) FreeWhenSlotTone.Free else FreeWhenSlotTone.Busy
    val bg = when (resolved) {
        FreeWhenSlotTone.Free -> FreeWhenColors.OliveMuted
        FreeWhenSlotTone.Busy -> FreeWhenColors.Busy
        FreeWhenSlotTone.Meeting -> FreeWhenColors.Olive.copy(alpha = 0.22f)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Card)
            .background(bg)
            .padding(Size.dp12),
        verticalArrangement = Arrangement.spacedBy(Size.dp4),
    ) {
        Text(
            text = timeRange,
            style = MaterialTheme.typography.labelLarge,
            color = FreeWhenColors.Ink.copy(alpha = 0.7f),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = FreeWhenColors.Ink,
        )
        if (!note.isNullOrBlank()) {
            Text(
                text = note,
                color = FreeWhenColors.Ink.copy(alpha = 0.75f),
            )
        }
        footer?.invoke()
    }
}
