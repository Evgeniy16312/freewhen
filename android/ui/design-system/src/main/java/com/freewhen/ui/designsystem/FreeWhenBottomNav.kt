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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.freewhen.core.uikit.Size

data class FreeWhenBottomNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

private val DockShape = RoundedCornerShape(22.dp)
private val TabShape = RoundedCornerShape(14.dp)

/**
 * Style B · floating dock: cream capsule над жестом, выбранный таб — olive-pill.
 */
@Composable
fun FreeWhenBottomNav(
    items: List<FreeWhenBottomNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = Size.dp12, vertical = Size.dp10),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = DockShape,
                    ambientColor = FreeWhenColors.Ink.copy(alpha = 0.18f),
                    spotColor = FreeWhenColors.Ink.copy(alpha = 0.22f),
                )
                .clip(DockShape)
                .background(FreeWhenColors.OnOlive)
                .border(
                    width = Size.dp1,
                    color = FreeWhenColors.Line.copy(alpha = 0.65f),
                    shape = DockShape,
                )
                .padding(Size.dp6),
            horizontalArrangement = Arrangement.spacedBy(Size.dp4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                val interaction = remember(item.id) { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(TabShape)
                        .background(
                            if (selected) FreeWhenColors.Olive else FreeWhenColors.OnOlive,
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelect(item.id) },
                        )
                        .padding(vertical = Size.dp8, horizontal = Size.dp4),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Size.dp4),
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        modifier = Modifier.size(Size.dp20),
                        tint = if (selected) {
                            FreeWhenColors.OnOlive
                        } else {
                            FreeWhenColors.Ink.copy(alpha = 0.45f)
                        },
                    )
                    Text(
                        text = item.label,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) {
                            FreeWhenColors.OnOlive
                        } else {
                            FreeWhenColors.Ink.copy(alpha = 0.45f)
                        },
                    )
                }
            }
        }
    }
}
