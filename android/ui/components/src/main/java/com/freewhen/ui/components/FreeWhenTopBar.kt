package com.freewhen.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.freewhen.core.uikit.Size
import com.freewhen.ui.designsystem.FreeWhenColors

@Composable
fun FreeWhenTopBar(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Size.dp8, vertical = Size.dp4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "FreeWhen",
            color = FreeWhenColors.Ink.copy(alpha = 0.55f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            modifier = Modifier.padding(start = Size.dp8),
        )
        Spacer(modifier = Modifier.weight(1f))
        ThemeToggleButton()
    }
}
