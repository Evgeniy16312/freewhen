package com.freewhen.ui.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.freewhen.core.uikit.Size

object FreeWhenShape {
    val Chip: Shape = RoundedCornerShape(999.dp)
    val Control: Shape = RoundedCornerShape(Size.dp14)
    val Card: Shape = RoundedCornerShape(Size.dp16)
    val Tile: Shape = RoundedCornerShape(Size.dp12)
    val Avatar: Shape = RoundedCornerShape(Size.dp14)
    val HeroAvatar: Shape = RoundedCornerShape(Size.dp18)
    val IconButton: Shape = RoundedCornerShape(Size.dp12)
    val BubbleIncoming: Shape = RoundedCornerShape(
        topStart = Size.dp16,
        topEnd = Size.dp16,
        bottomStart = Size.dp6,
        bottomEnd = Size.dp16,
    )
    val BubbleOutgoing: Shape = RoundedCornerShape(
        topStart = Size.dp16,
        topEnd = Size.dp16,
        bottomStart = Size.dp16,
        bottomEnd = Size.dp6,
    )
}

@Composable
fun freeWhenFieldColors() =
    androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FreeWhenColors.Olive,
        unfocusedBorderColor = FreeWhenColors.Line,
        focusedLabelColor = FreeWhenColors.Olive,
        unfocusedLabelColor = FreeWhenColors.Ink.copy(alpha = 0.45f),
        cursorColor = FreeWhenColors.Olive,
        focusedTextColor = FreeWhenColors.Ink,
        unfocusedTextColor = FreeWhenColors.Ink,
        focusedContainerColor = FreeWhenColors.Surface,
        unfocusedContainerColor = FreeWhenColors.Surface,
    )
