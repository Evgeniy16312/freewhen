package com.freewhen.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import com.freewhen.core.uikit.Size

data class FreeWhenSegmentOption<T>(
    val value: T,
    val label: String,
    val selectedColor: Color? = null,
)

@Composable
fun <T> FreeWhenSegmentedControl(
    options: List<FreeWhenSegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Control)
            .background(FreeWhenColors.Ink.copy(alpha = 0.05f))
            .padding(Size.dp4),
        horizontalArrangement = Arrangement.spacedBy(Size.dp4),
    ) {
        options.forEach { option ->
            val on = option.value == selected
            val bg = when {
                on && option.selectedColor != null -> option.selectedColor
                on -> FreeWhenColors.Olive
                else -> Color.Transparent
            }
            val fg = if (on) FreeWhenColors.OnOlive else FreeWhenColors.Ink
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(FreeWhenShape.Tile)
                    .background(bg)
                    .clickable { onSelect(option.value) }
                    .padding(vertical = Size.dp12),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    color = fg,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
