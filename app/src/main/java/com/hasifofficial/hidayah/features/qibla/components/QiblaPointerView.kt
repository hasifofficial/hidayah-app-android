package com.hasifofficial.hidayah.features.qibla.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.qibla.QiblaMath
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val DOT_COUNT = 60

/** A spring with stiffness 140 and damping 20. */
private val ArrowSpring = spring<Float>(dampingRatio = (20 / (2 * sqrt(140.0))).toFloat(), stiffness = 140f)

/** A spring with a 0.45s response and 0.72 damping fraction. */
private val AlignSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 195f)

/**
 * The centre of the Qibla screen: a big arrow pointing the way,
 * ringed by dots that glow toward the Qibla, which turns into a pulsing disc once aligned.
 */
@Composable
fun QiblaPointerView(rotation: Double, closeness: Double, isAligned: Boolean, modifier: Modifier = Modifier) {
    val animatedRotation by animateFloatAsState(rotation.toFloat(), ArrowSpring, label = "rotation")
    val aligned by animateFloatAsState(if (isAligned) 1f else 0f, AlignSpring, label = "aligned")

    BoxWithConstraints(modifier.clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        val side: Dp = min(maxWidth.value, maxHeight.value).dp

        // Dot ring.
        Canvas(Modifier.size(side).graphicsLayer { alpha = (1f - aligned).coerceIn(0f, 1f) }) {
            val radius = size.minDimension * 0.44f
            val center = Offset(size.width / 2, size.height / 2)
            for (index in 0 until DOT_COUNT) {
                val angle = index.toDouble() / DOT_COUNT * 360
                val distance = abs(QiblaMath.signedDelta(animatedRotation.toDouble(), angle))
                val glow = maxOf(0.0, 1 - distance / 50).toFloat()
                val radians = Math.toRadians(angle)
                val point = Offset(
                    center.x + (sin(radians) * radius).toFloat(),
                    center.y - (cos(radians) * radius).toFloat(),
                )
                drawCircle(
                    Color.White.copy(alpha = 0.18f + 0.82f * glow),
                    radius = (2.dp.toPx() + 2.dp.toPx() * glow),
                    center = point,
                )
            }
        }

        // Arrow.
        val arrowScale = (1f - aligned) * (0.9f + 0.15f * closeness.toFloat()) + aligned * 0.4f
        Icon(
            SymbolIcon.vector("arrow.up"),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(side * 0.5f)
                .graphicsLayer {
                    alpha = (1f - aligned).coerceIn(0f, 1f)
                    scaleX = arrowScale
                    scaleY = arrowScale
                    rotationZ = animatedRotation
                },
        )

        if (aligned > 0.01f) {
            AlignedDisc(
                diameter = side * 0.62f,
                modifier = Modifier.graphicsLayer {
                    alpha = aligned.coerceIn(0f, 1f)
                    val scale = 0.3f + 0.7f * aligned
                    scaleX = scale
                    scaleY = scale
                },
            )
        }
    }
}

/** The white disc with the Kaaba and expanding rings, shown once aligned. */
@Composable
private fun AlignedDisc(diameter: Dp, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "disc")
    val rings = List(2) { ring ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(1600, easing = LinearEasing),
                RepeatMode.Restart,
                initialStartOffset = StartOffset(ring * 800),
            ),
            label = "ring$ring",
        )
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter * 1.6f)) {
            val base = diameter.toPx() / 2
            for (ring in rings) {
                // Quadratic ease-out over the 1.6s pulse.
                val t = 1f - (1f - ring.value) * (1f - ring.value)
                drawCircle(
                    Color.White.copy(alpha = 0.5f * 0.8f * (1f - t)),
                    radius = base * (1f + 0.6f * t),
                    style = Stroke(2.dp.toPx()),
                )
            }
        }
        Box(
            Modifier
                .size(diameter)
                .shadow(20.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.15f), spotColor = Color.Black.copy(alpha = 0.15f))
                .background(Color.White, CircleShape),
        )
        Image(
            painterResource(R.drawable.illustration_kaaba),
            contentDescription = null,
            modifier = Modifier
                .size(diameter * 0.62f)
                // The drawing's shadow sits low, so nudge it up to look centred.
                .offset(y = -diameter * 0.02f),
        )
    }
}
