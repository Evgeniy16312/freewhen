package com.freewhen.ui.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.freewhen.core.uikit.Size

@Composable
fun shimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_shift",
    )
    val base = FreeWhenColors.OliveMuted.copy(alpha = 0.35f)
    val highlight = FreeWhenColors.Ink.copy(alpha = 0.08f)
    val x = shift * 600f
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(x - 200f, 0f),
        end = Offset(x + 200f, 180f),
    )
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Size.dp12),
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(shimmerBrush()),
    )
}

/** Маленький лоадер внутри кнопки / иконки действия. */
@Composable
fun ButtonContentLoader(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    color: Color = FreeWhenColors.OnOlive,
) {
    CircularProgressIndicator(
        modifier = modifier.size(size),
        color = color,
        strokeWidth = 2.dp,
    )
}

/** List-only skeleton — search stays mounted so sync does not jump the layout. */
@Composable
fun FriendsScreenShimmer(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Size.dp8),
    ) {
        ShimmerBox(
            modifier = Modifier
                .padding(vertical = Size.dp4)
                .width(140.dp)
                .height(14.dp),
            shape = RoundedCornerShape(Size.dp8),
        )
        repeat(2) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                shape = RoundedCornerShape(Size.dp16),
            )
        }
        ShimmerBox(
            modifier = Modifier
                .padding(vertical = Size.dp4)
                .width(120.dp)
                .height(14.dp),
            shape = RoundedCornerShape(Size.dp8),
        )
        repeat(6) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Size.dp8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Size.dp12),
            ) {
                ShimmerBox(
                    modifier = Modifier.size(Size.dp24),
                    shape = RoundedCornerShape(Size.dp8),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Size.dp4),
                ) {
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(12.dp),
                        shape = RoundedCornerShape(Size.dp4),
                    )
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.35f)
                            .height(10.dp),
                        shape = RoundedCornerShape(Size.dp4),
                    )
                }
                ShimmerBox(
                    modifier = Modifier
                        .width(64.dp)
                        .height(22.dp),
                    shape = RoundedCornerShape(Size.dp24),
                )
            }
        }
    }
}

@Composable
fun MonthScreenShimmer(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(28.dp),
            shape = RoundedCornerShape(Size.dp8),
        )
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.4f)
                .height(18.dp),
            shape = RoundedCornerShape(Size.dp8),
        )
        repeat(5) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Size.dp4),
            ) {
                repeat(7) {
                    ShimmerBox(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                        shape = RoundedCornerShape(Size.dp12),
                    )
                }
            }
        }
    }
}

@Composable
fun DayScreenShimmer(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .height(24.dp),
            shape = RoundedCornerShape(Size.dp8),
        )
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp),
            shape = RoundedCornerShape(Size.dp16),
        )
        repeat(4) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(Size.dp16),
            )
        }
    }
}

@Composable
fun ThreadScreenShimmer(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .height(22.dp),
            shape = RoundedCornerShape(Size.dp8),
        )
        repeat(5) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Size.dp8),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ShimmerBox(
                    modifier = Modifier.size(Size.dp32),
                    shape = CircleShape,
                )
                ShimmerBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(Size.dp12),
                )
            }
        }
    }
}

@Composable
fun NotificationsScreenShimmer(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.4f)
                .height(26.dp),
            shape = RoundedCornerShape(Size.dp8),
        )
        repeat(6) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                shape = RoundedCornerShape(Size.dp16),
            )
        }
    }
}

@Composable
fun SettingsScreenShimmer(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(26.dp),
            shape = RoundedCornerShape(Size.dp8),
        )
        repeat(3) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(Size.dp16),
            )
        }
    }
}

@Composable
fun BootScreenShimmer(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Size.dp24),
        verticalArrangement = Arrangement.spacedBy(Size.dp16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(80.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(28.dp),
            shape = RoundedCornerShape(Size.dp8),
        )
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(14.dp),
            shape = RoundedCornerShape(Size.dp8),
        )
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            shape = RoundedCornerShape(Size.dp16),
        )
    }
}
