package com.hasifofficial.hidayah.features.tasbih.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.PI

private const val BEAD_COUNT = 9
private val HighlightColor = Color(red = 0.82f, green = 0.69f, blue = 0.38f)

/** SwiftUI `spring(response:dampingFraction:)` as a Compose spring. */
private fun <T> swiftSpring(response: Double, damping: Float) =
    spring<T>(dampingRatio = damping, stiffness = (2 * PI / response).pow(2).toFloat())

/**
 * Nine beads on a smile-shaped string that fill right to left as the count climbs; the bead
 * just counted turns gold, grows, pulses and glows (iOS `TasbihBeadProgressView`).
 */
@Composable
fun TasbihBeadProgressView(
    progress: Double,
    count: Int,
    target: Int,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val activeColor = colors.lightGreen
    val emptyColor = colors.lightGreen.copy(alpha = 0.16f)
    val emptyStroke = colors.textGray.copy(alpha = 0.08f)

    var highlightedBead by remember { mutableStateOf<Int?>(null) }
    val pulse = remember { Animatable(0f) }
    // The glow's place along the string, in bead indices, so it can glide between beads.
    val glowIndex = remember { Animatable(0f) }
    var lastCount by remember { mutableStateOf(count) }

    // iOS `onChange(of: count)`: not on first appearance.
    LaunchedEffect(count) {
        if (count == lastCount) return@LaunchedEffect
        lastCount = count
        if (count <= 0 || target <= 0) {
            highlightedBead = null
            pulse.snapTo(0f)
            return@LaunchedEffect
        }
        val filled = min(BEAD_COUNT, ceil(count.toDouble() / target * BEAD_COUNT).toInt())
        val index = maxOf(0, BEAD_COUNT - filled)
        val wasHighlighted = highlightedBead != null
        highlightedBead = index
        pulse.snapTo(0f)
        if (wasHighlighted) {
            launch { glowIndex.animateTo(index.toFloat(), swiftSpring(0.32, 0.7f)) }
        } else {
            glowIndex.snapTo(index.toFloat())
        }
        launch { pulse.animateTo(1f, swiftSpring(0.22, 0.45f)) }
        delay(220)
        if (highlightedBead == index) pulse.animateTo(0f, tween(200, easing = LinearOutSlowInEasing))
    }

    val filledCount = min(BEAD_COUNT, ceil(progress * BEAD_COUNT).toInt())
    val highlights: List<State<Float>> = List(BEAD_COUNT) { index ->
        animateFloatAsState(if (highlightedBead == index) 1f else 0f, swiftSpring(0.28, 0.55f), label = "bead$index")
    }
    val fills: List<State<Float>> = List(BEAD_COUNT) { index ->
        animateFloatAsState(
            if (index >= BEAD_COUNT - filledCount) 1f else 0f,
            tween(200, easing = FastOutSlowInEasing),
            label = "fill$index",
        )
    }
    val glowAlpha by animateFloatAsState(if (highlightedBead != null) 1f else 0f, tween(200), label = "glow")

    Canvas(modifier) {
        for (index in 0 until BEAD_COUNT) {
            val point = beadPoint(index, size)
            val h = highlights[index].value
            val f = fills[index].value
            val radius = (15.dp.toPx() + 3.dp.toPx() * h) * (1f + 0.16f * pulse.value * h.coerceIn(0f, 1f))
            val base = lerp(emptyColor, activeColor, f)
            val fill = lerp(base, HighlightColor, h.coerceIn(0f, 1f))
            val stroke = lerp(lerp(emptyStroke, activeColor.copy(alpha = 0.9f), f), HighlightColor.copy(alpha = 0.9f), h.coerceIn(0f, 1f))

            // Shadow: gold glow when highlighted, a soft green one when filled.
            val shadowAlpha = 0.55f * h.coerceIn(0f, 1f) + 0.25f * f * (1f - h.coerceIn(0f, 1f))
            val shadowColor = lerp(activeColor, HighlightColor, h.coerceIn(0f, 1f))
            val shadowRadius = radius + (5.dp.toPx() + 7.dp.toPx() * h)
            if (shadowAlpha > 0.01f) {
                drawCircle(
                    Brush.radialGradient(
                        0f to shadowColor.copy(alpha = shadowAlpha),
                        radius / shadowRadius to shadowColor.copy(alpha = shadowAlpha * 0.6f),
                        1f to shadowColor.copy(alpha = 0f),
                        center = point,
                        radius = shadowRadius,
                    ),
                    radius = shadowRadius,
                    center = point,
                )
            }

            drawCircle(fill, radius, point)
            drawCircle(stroke, radius, point, style = Stroke(1.dp.toPx()))

            // The expanding gold ring.
            if (h > 0.01f) {
                drawCircle(
                    HighlightColor.copy(alpha = (0.45f * h).coerceIn(0f, 1f)),
                    radius * (1f + 0.45f * h),
                    point,
                    style = Stroke(2.dp.toPx()),
                )
            }
        }

        // The blurred glow over the counted bead.
        if (highlightedBead != null) drawGlow(beadPoint(glowIndex.value, size), glowAlpha)
    }
}

private fun DrawScope.drawGlow(center: Offset, alpha: Float) {
    val radius = 22.dp.toPx() + 9.dp.toPx()
    drawCircle(
        Brush.radialGradient(
            0f to HighlightColor.copy(alpha = 0.30f * alpha),
            0.55f to HighlightColor.copy(alpha = 0.22f * alpha),
            1f to HighlightColor.copy(alpha = 0f),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** The bead's centre on the string: an upward parabola across the width. */
private fun beadPoint(index: Int, size: Size): Offset = beadPoint(index.toFloat(), size)

private fun beadPoint(index: Float, size: Size): Offset {
    val t = index.toDouble() / (BEAD_COUNT - 1)
    val x = size.width * (0.07 + 0.86 * t)
    val curve = ((t - 0.5) * 2).pow(2)
    val y = size.height * (0.30 + 0.52 * curve)
    return Offset(x.toFloat(), y.toFloat())
}
