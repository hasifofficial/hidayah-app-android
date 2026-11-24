package com.hasifofficial.hidayah.shared.ui.loading

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.shared.ui.modifiers.rememberReduceMotion
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * A grey placeholder bar with a light sweep moving across it (iOS `ShimmerBar`).
 * Size it with the modifier, e.g. `Modifier.width(120.dp).height(12.dp)`.
 */
@Composable
fun ShimmerBar(modifier: Modifier = Modifier) {
    val reduceMotion = rememberReduceMotion()
    val phaseState: State<Float> = if (reduceMotion) {
        remember { mutableFloatStateOf(-1f) }
    } else {
        rememberInfiniteTransition(label = "shimmer").animateFloat(
            initialValue = -1f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
            label = "shimmerPhase",
        )
    }
    val phase by phaseState
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier
            .clip(shape)
            .background(AppColors.current.placeholderGray)
            .drawWithContent {
                drawContent()
                val sweepWidth = size.width * 0.6f
                val left = phase * size.width
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                        startX = left,
                        endX = left + sweepWidth,
                    ),
                    topLeft = Offset(left, 0f),
                    size = Size(sweepWidth, size.height),
                )
            },
    )
}
