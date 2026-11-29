package com.hasifofficial.hidayah.features.qada.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.features.qada.QadaFastingViewModel
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Fixed night colours: the hero stays a night sky in light and dark mode. */
object QadaPalette {
    val nightTop = Color(red = 0.05f, green = 0.20f, blue = 0.16f)
    val nightBottom = Color(red = 0.07f, green = 0.36f, blue = 0.27f)
    val moonLight = Color(red = 1.0f, green = 0.88f, blue = 0.56f)
    val moonDeep = Color(red = 0.95f, green = 0.70f, blue = 0.22f)
}

/**
 * The top of the Qada screen: a night sky whose moon waxes from a thin crescent to full as the
 * owed fasts are made up.
 *
 * @param phase 0 is a new moon, 1 a full moon.
 * @param celebration bumped each time a fast is logged, to play the sparkle burst.
 */
@Composable
fun QadaMoonHero(
    phase: Double,
    remaining: String,
    remainingLabel: String,
    summary: String,
    deadline: QadaFastingViewModel.Deadline?,
    isComplete: Boolean,
    celebration: Int,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .fillMaxWidth()
            .shadow(10.dp, shape, ambientColor = QadaPalette.nightBottom.copy(alpha = 0.35f), spotColor = QadaPalette.nightBottom.copy(alpha = 0.35f))
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape),
    ) {
        QadaNightSky(Modifier.matchParentSize())

        Column(
            Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = if (deadline == null) 18.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(120.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                    QadaMoon(phase = phase, glows = isComplete, size = 104.dp)
                    QadaSparkleBurst(trigger = celebration)
                }

                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) { },
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isComplete) {
                        Text(summary, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    } else {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AnimatedContent(
                                targetState = remaining,
                                transitionSpec = {
                                    (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
                                },
                                label = "qadaRemaining",
                            ) { value ->
                                Text(
                                    value,
                                    fontSize = 46.sp,
                                    lineHeight = 48.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.SansSerif,
                                    color = Color.White,
                                )
                            }
                            Text(
                                remainingLabel,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                        Text(summary, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = QadaPalette.moonLight)
                    }
                }
            }

            deadline?.let { DeadlineStrip(it) }
        }
    }
}

/** One line across the card: when the next Ramadan begins, with the countdown in bold. */
@Composable
private fun DeadlineStrip(deadline: QadaFastingViewModel.Deadline) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            SymbolIcon.vector("moon.stars.fill"),
            contentDescription = null,
            tint = QadaPalette.moonLight,
            modifier = Modifier.size(14.dp),
        )
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.8f))) {
                    append(deadline.label + " ")
                }
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) { append(deadline.countdown) }
            },
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Star positions as fractions of the card, with size and a delay so they don't twinkle
 * together. All sit above the deadline strip.
 */
private data class Star(val x: Float, val y: Float, val size: Float, val delayMillis: Int)

private val stars = listOf(
    Star(0.08f, 0.14f, 2.5f, 0), Star(0.06f, 0.62f, 2f, 600), Star(0.42f, 0.10f, 3f, 1100),
    Star(0.58f, 0.64f, 2f, 300), Star(0.68f, 0.20f, 2.5f, 1500), Star(0.82f, 0.08f, 2f, 900),
    Star(0.94f, 0.42f, 3f, 400), Star(0.80f, 0.60f, 2f, 1800), Star(0.36f, 0.56f, 1.5f, 1300),
    Star(0.97f, 0.16f, 2f, 700),
)

@Composable
private fun QadaNightSky(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "qadaStars")
    // One 3.2s cycle; each star is offset by its delay so they twinkle apart.
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "qadaStarCycle",
    )
    Canvas(modifier) {
        drawRect(Brush.linearGradient(listOf(QadaPalette.nightTop, QadaPalette.nightBottom), Offset.Zero, Offset(size.width, size.height)))
        val glowCenter = Offset(70.dp.toPx(), size.height / 2)
        drawCircle(
            Brush.radialGradient(
                listOf(QadaPalette.moonLight.copy(alpha = 0.14f), Color.Transparent),
                center = glowCenter,
                radius = 150.dp.toPx(),
            ),
            radius = 150.dp.toPx(),
            center = glowCenter,
        )
        stars.forEach { star ->
            val t = (cycle + star.delayMillis / 3200f) % 1f
            // Triangle wave 0..1..0: bright, dim, bright.
            val dim = if (t < 0.5f) t * 2 else (1 - t) * 2
            drawCircle(
                Color.White,
                radius = star.size.dp.toPx() / 2,
                center = Offset(size.width * star.x, size.height * star.y),
                alpha = 0.9f - 0.65f * dim,
            )
        }
    }
}

/**
 * A moon lit from the left: a shadow disc slides off to the right as [phase] grows, so the
 * crescent widens into a full moon, opening to the right like the Qada illustrations.
 */
@Composable
fun QadaMoon(phase: Double, size: Dp, modifier: Modifier = Modifier, glows: Boolean = false) {
    // Keeps a sliver showing on a new moon, so there's always a moon.
    val visiblePhase = 0.12f + 0.88f * phase.toFloat().coerceIn(0f, 1f)
    val animatedPhase by animateFloatAsState(
        visiblePhase,
        spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessVeryLow),
        label = "qadaMoonPhase",
    )
    val glowAlpha = if (glows) 0.8f else 0.35f
    val glowScale = if (glows) 1.45f else 1.2f
    Box(modifier.size(size)) {
        Canvas(Modifier.matchParentSize()) {
            val radius = this.size.minDimension / 2
            // The glow around the moon, then the unlit moon, faintly visible.
            drawCircle(
                Brush.radialGradient(
                    listOf(QadaPalette.moonLight.copy(alpha = glowAlpha * 0.6f), Color.Transparent),
                    center = center,
                    radius = radius * glowScale,
                ),
                radius = radius * glowScale,
            )
            drawCircle(Color.White.copy(alpha = 0.08f), radius)
        }
        // The lit disc with a shadow disc cut out of it, in its own layer so the cut only
        // removes the moon and not what's behind it.
        Canvas(
            Modifier
                .matchParentSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .clip(CircleShape),
        ) {
            val radius = this.size.minDimension / 2
            drawCircle(
                Brush.radialGradient(
                    listOf(QadaPalette.moonLight, QadaPalette.moonDeep),
                    center = Offset(this.size.width * 0.35f, this.size.height * 0.35f),
                    radius = this.size.minDimension * 0.7f,
                ),
                radius,
            )
            drawCircle(
                Color.Black,
                radius,
                center = Offset(center.x + this.size.width * animatedPhase * 1.02f, center.y),
                blendMode = BlendMode.DstOut,
            )
        }
    }
}

/** Little stars flying out from the moon when a fast is logged. */
@Composable
private fun QadaSparkleBurst(trigger: Int) {
    val progress = remember { Animatable(1f) }
    // The last burst played, so coming back to the screen doesn't play it again.
    var played by rememberSaveable { mutableIntStateOf(trigger) }
    LaunchedEffect(trigger) {
        if (trigger == played) return@LaunchedEffect
        played = trigger
        progress.snapTo(0f)
        progress.animateTo(1f, tween(700))
    }
    val p = progress.value
    if (p >= 1f) return
    Canvas(Modifier.size(160.dp)) {
        val distance = 70.dp.toPx() * p
        // Scale up to 1.2 in the first third, then shrink; fade in fast, then out.
        val scale = if (p < 0.36f) 0.2f + (p / 0.36f) * 1.0f else 1.2f - ((p - 0.36f) / 0.64f) * 1.0f
        val alpha = if (p < 0.2f) p / 0.2f else 1f - (p - 0.2f) / 0.8f
        repeat(10) { index ->
            val angle = index / 10.0 * 2 * PI
            val c = Offset(center.x + (cos(angle) * distance).toFloat(), center.y + (sin(angle) * distance).toFloat())
            val arm = (if (index % 2 == 0) 7.dp else 4.5.dp).toPx() * scale
            drawSparkle(c, arm, alpha)
        }
    }
}

/** A four-pointed sparkle: two thin diamonds crossed. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkle(c: Offset, arm: Float, alpha: Float) {
    val path = androidx.compose.ui.graphics.Path().apply {
        val w = arm * 0.28f
        moveTo(c.x, c.y - arm)
        quadraticTo(c.x + w * 0.3f, c.y - w * 0.3f, c.x + arm, c.y)
        quadraticTo(c.x + w * 0.3f, c.y + w * 0.3f, c.x, c.y + arm)
        quadraticTo(c.x - w * 0.3f, c.y + w * 0.3f, c.x - arm, c.y)
        quadraticTo(c.x - w * 0.3f, c.y - w * 0.3f, c.x, c.y - arm)
        close()
    }
    drawPath(path, QadaPalette.moonLight, alpha = alpha.coerceIn(0f, 1f))
}
