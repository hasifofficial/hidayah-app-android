package com.hasifofficial.hidayah.shared.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// One mosque through the day, drawn in code from the same shapes as the prayer illustrations
// (the iOS app's PrayerScene.swift draws the same scene). Each time of day is a set of values
// (where the sun and moon are, the sky's colours, how many stars) rather than a picture, so
// moving between two times can move the sun across the sky instead of swapping images.

// region Phase

/** Where this time sits in the day's loop: Fajr is 0, Isha is 7. */
val Prayer.scenePhase: Float get() = ordinal.toFloat()

private val dayLength = Prayer.entries.size.toFloat()

/** [phase] folded into one day, from 0 up to (not including) 8. */
private fun dayPosition(phase: Float): Float {
    val wrapped = phase % dayLength
    return if (wrapped < 0) wrapped + dayLength else wrapped
}

/**
 * The phase to move to from [current] to reach [prayer], always going forward through the day,
 * so Isha to Fajr carries on through the night instead of running the sun backwards.
 */
fun scenePhaseAfter(current: Float, toward: Prayer): Float {
    var step = (toward.scenePhase - dayPosition(current)) % dayLength
    if (step < 0) step += dayLength
    return current + step
}

// endregion

// region Style

private fun rgb(hex: Long): Color = Color(0xFF000000 or hex)

private fun colors(vararg hexes: Long): List<Color> = hexes.map(::rgb)

private fun List<Color>.mixed(other: List<Color>, t: Float): List<Color> =
    zip(other) { a, b -> lerp(a, b, t) }

/** Everything that changes through the day. Points are in the 120×120 space the illustrations are drawn in. */
data class PrayerSceneStyle(
    /** Four stops each, so any two skies can blend. */
    val skyStops: List<Float>,
    val skyColors: List<Color>,
    /** The tile's thick lower edge. */
    val edge: Color,
    val hillBack: List<Color>,
    val hillFront: List<Color>,
    /** Dome, dome shade, wall, wall shade, windows. */
    val mosque: List<Color>,
    val sunCenter: Offset,
    val sunRadius: Float,
    val sunOpacity: Float,
    /** Centre, middle and edge of the sun's disc. */
    val sunColors: List<Color>,
    val rayColor: Color,
    val rayOpacity: Float,
    val moonCenter: Offset,
    val moonRadius: Float,
    val moonOpacity: Float,
    val stars: Float,
    val clouds: Float,
    /** Maghrib's streaks of lit cloud. */
    val streaks: Float,
    /** The card's sky behind the blurred scene; see [skyColors][Prayer.skyColors]. */
    val card: List<Color>,
) {
    fun mixed(o: PrayerSceneStyle, t: Float) = PrayerSceneStyle(
        skyStops = skyStops.zip(o.skyStops) { a, b -> lerp(a, b, t) },
        skyColors = skyColors.mixed(o.skyColors, t),
        edge = lerp(edge, o.edge, t),
        hillBack = hillBack.mixed(o.hillBack, t),
        hillFront = hillFront.mixed(o.hillFront, t),
        mosque = mosque.mixed(o.mosque, t),
        sunCenter = lerp(sunCenter, o.sunCenter, t),
        sunRadius = lerp(sunRadius, o.sunRadius, t),
        sunOpacity = lerp(sunOpacity, o.sunOpacity, t),
        sunColors = sunColors.mixed(o.sunColors, t),
        rayColor = lerp(rayColor, o.rayColor, t),
        rayOpacity = lerp(rayOpacity, o.rayOpacity, t),
        moonCenter = lerp(moonCenter, o.moonCenter, t),
        moonRadius = lerp(moonRadius, o.moonRadius, t),
        moonOpacity = lerp(moonOpacity, o.moonOpacity, t),
        stars = lerp(stars, o.stars, t),
        clouds = lerp(clouds, o.clouds, t),
        streaks = lerp(streaks, o.streaks, t),
        card = card.mixed(o.card, t),
    )

    companion object {
        private val styles: Map<Prayer, PrayerSceneStyle> = Prayer.entries.associateWith(::build)

        /** The scene at any point in the day's loop, blending the two times either side of it. */
        fun at(phase: Float): PrayerSceneStyle {
            val position = dayPosition(phase)
            val index = floor(position).toInt() % Prayer.entries.size
            val t = position - floor(position)
            val from = of(Prayer.entries[index])
            if (t <= 0f) return from
            return from.mixed(of(Prayer.entries[(index + 1) % Prayer.entries.size]), t)
        }

        fun of(prayer: Prayer): PrayerSceneStyle = styles.getValue(prayer)

        @Suppress("LongMethod")
        private fun build(prayer: Prayer): PrayerSceneStyle {
            val card = prayer.skyColors
            return when (prayer) {
                // The first light under a thin moon; the sun still below the hills.
                Prayer.FAJR -> PrayerSceneStyle(
                    skyStops = listOf(0f, 0.45f, 0.72f, 0.9f),
                    skyColors = colors(0x1E2A6B, 0x5A5FB5, 0xE59AA8, 0xFFD9A0),
                    edge = rgb(0x171F52),
                    hillBack = colors(0x6A6FB8, 0x3E4690), hillFront = colors(0x2C5C63, 0x173A44),
                    mosque = colors(0x6E86C8, 0x2F4385, 0xB9C3E8, 0x8794CB, 0xFFE08A),
                    sunCenter = Offset(18f, 116f), sunRadius = 20f, sunOpacity = 0f,
                    sunColors = colors(0xFFF6C8, 0xFFCB45, 0xFF9A2B),
                    rayColor = rgb(0xFFC23A), rayOpacity = 0f,
                    moonCenter = Offset(86f, 38f), moonRadius = 14f, moonOpacity = 1f,
                    stars = 1f, clouds = 0f, streaks = 0f, card = card,
                )
                Prayer.SUNRISE -> PrayerSceneStyle(
                    skyStops = listOf(0f, 0.5f, 0.85f, 1f),
                    skyColors = colors(0x7CC4F2, 0xFFE0A8, 0xFFB36B, 0xFFB36B),
                    edge = rgb(0xC77B35),
                    hillBack = colors(0xA5E8C4, 0x5CC593), hillFront = colors(0x4CBF85, 0x1E7D50),
                    mosque = colors(0xE8A24A, 0xA86216, 0xFFF6E4, 0xF0DDBB, 0xB4722A),
                    sunCenter = Offset(28f, 78f), sunRadius = 22f, sunOpacity = 1f,
                    sunColors = colors(0xFFF6C8, 0xFFCB45, 0xFF9A2B),
                    rayColor = rgb(0xFFC23A), rayOpacity = 1f,
                    moonCenter = Offset(106f, 94f), moonRadius = 14f, moonOpacity = 0f,
                    stars = 0f, clouds = 0.85f, streaks = 0f, card = card,
                )
                Prayer.ISRAK -> PrayerSceneStyle(
                    skyStops = listOf(0f, 0.45f, 0.85f, 1f),
                    skyColors = colors(0x8CCBEA, 0xFFE9BC, 0xFFC98A, 0xFFC98A),
                    edge = rgb(0xC98B3F),
                    hillBack = colors(0xB5E3B0, 0x7CC58A), hillFront = colors(0x63BE7C, 0x2C8452),
                    mosque = colors(0xE0A860, 0x9C6420, 0xFFF8EA, 0xEFDDBE, 0xB4722A),
                    sunCenter = Offset(32f, 56f), sunRadius = 15f, sunOpacity = 1f,
                    sunColors = colors(0xFFF8D4, 0xFFD05A, 0xFFA02E),
                    rayColor = rgb(0xFFBE3C), rayOpacity = 1f,
                    moonCenter = Offset(106f, 94f), moonRadius = 14f, moonOpacity = 0f,
                    stars = 0f, clouds = 0.9f, streaks = 0f, card = card,
                )
                Prayer.DHUHA -> PrayerSceneStyle(
                    skyStops = listOf(0f, 0.6f, 1f, 1f),
                    skyColors = colors(0x3FA9D8, 0x9ADBEA, 0xEAF8E6, 0xEAF8E6),
                    edge = rgb(0x1F7C99),
                    hillBack = colors(0xA6E5B4, 0x62C48A), hillFront = colors(0x4FBE7E, 0x1F8250),
                    mosque = colors(0x37B0A0, 0x146B62, 0xFFFFFF, 0xDDEBE8, 0x3B9DB8),
                    sunCenter = Offset(40f, 38f), sunRadius = 14f, sunOpacity = 1f,
                    sunColors = colors(0xFFFBE0, 0xFFDB55, 0xFFB52A),
                    rayColor = rgb(0xFFDC66), rayOpacity = 1f,
                    moonCenter = Offset(106f, 94f), moonRadius = 14f, moonOpacity = 0f,
                    stars = 0f, clouds = 0.9f, streaks = 0f, card = card,
                )
                Prayer.DHUHR -> PrayerSceneStyle(
                    skyStops = listOf(0f, 0.6f, 1f, 1f),
                    skyColors = colors(0x1E96EE, 0x6CC6FA, 0xC9EEFF, 0xC9EEFF),
                    edge = rgb(0x1465AE),
                    hillBack = colors(0x9AE3B4, 0x53BE85), hillFront = colors(0x43B878, 0x1A7748),
                    mosque = colors(0x2FB47A, 0x0F6B45, 0xFFFFFF, 0xDCE8EE, 0x2D8FC4),
                    sunCenter = Offset(60f, 27f), sunRadius = 12.5f, sunOpacity = 1f,
                    sunColors = colors(0xFFFBE0, 0xFFD84A, 0xFFB020),
                    rayColor = rgb(0xFFE27A), rayOpacity = 1f,
                    moonCenter = Offset(106f, 94f), moonRadius = 14f, moonOpacity = 0f,
                    stars = 0f, clouds = 0.9f, streaks = 0f, card = card,
                )
                Prayer.ASR -> PrayerSceneStyle(
                    skyStops = listOf(0f, 0.5f, 0.85f, 1f),
                    skyColors = colors(0x4FA8DE, 0xBFD9C8, 0xFFD98A, 0xFFD98A),
                    edge = rgb(0xB8852F),
                    hillBack = colors(0xD8CF7A, 0xA3A648), hillFront = colors(0x8DAE4C, 0x557A2A),
                    mosque = colors(0xD9A441, 0x94661A, 0xFFF4DA, 0xE9D3A2, 0xA8742C),
                    sunCenter = Offset(84f, 44f), sunRadius = 16f, sunOpacity = 1f,
                    sunColors = colors(0xFFF6C8, 0xFFCF4D, 0xF79A1E),
                    rayColor = rgb(0xFFC94A), rayOpacity = 1f,
                    moonCenter = Offset(14f, 108f), moonRadius = 14f, moonOpacity = 0f,
                    stars = 0f, clouds = 0.9f, streaks = 0f, card = card,
                )
                // The sun going down on the right, with the moon about to rise on the left.
                Prayer.MAGHRIB -> PrayerSceneStyle(
                    skyStops = listOf(0f, 0.4f, 0.68f, 0.92f),
                    skyColors = colors(0x5B2E83, 0xC2437F, 0xFF7A4F, 0xFFC15E),
                    edge = rgb(0x4A2163),
                    hillBack = colors(0xA2487F, 0x6B2C66), hillFront = colors(0x4F2560, 0x2E1442),
                    mosque = colors(0x7A2F6E, 0x431742, 0x5E2A63, 0x48204F, 0xFFC15E),
                    sunCenter = Offset(90f, 80f), sunRadius = 24f, sunOpacity = 1f,
                    sunColors = colors(0xFFE9A0, 0xFF9A4A, 0xF2553C),
                    rayColor = rgb(0xFF9A4A), rayOpacity = 0f,
                    moonCenter = Offset(14f, 108f), moonRadius = 14f, moonOpacity = 0f,
                    stars = 0.35f, clouds = 0f, streaks = 1f, card = card,
                )
                // Night, with the moon up and the lamps lit.
                Prayer.ISHA -> PrayerSceneStyle(
                    skyStops = listOf(0f, 0.6f, 1f, 1f),
                    skyColors = colors(0x0B1238, 0x1F2F6B, 0x34509A, 0x34509A),
                    edge = rgb(0x060A24),
                    hillBack = colors(0x24407A, 0x172A58), hillFront = colors(0x12504A, 0x082B2E),
                    mosque = colors(0x2E7D74, 0x123F42, 0x3A4F8C, 0x2A3A70, 0xFFD36B),
                    sunCenter = Offset(104f, 118f), sunRadius = 20f, sunOpacity = 0f,
                    sunColors = colors(0xFFE9A0, 0xFF9A4A, 0xF2553C),
                    rayColor = rgb(0xFF9A4A), rayOpacity = 0f,
                    moonCenter = Offset(42f, 36f), moonRadius = 18f, moonOpacity = 1f,
                    stars = 1f, clouds = 0f, streaks = 0f, card = card,
                )
            }
        }
    }
}

// endregion

// region Drawing

/**
 * The scene at one point in the day, filling the largest square that fits, or with [fill] the
 * smallest square that covers the space.
 */
@Composable
fun PrayerSceneArt(phase: Float, modifier: Modifier = Modifier, fill: Boolean = false) {
    Canvas(modifier) { drawPrayerScene(phase, fill) }
}

/** One prayer's scene, still. */
@Composable
fun PrayerSceneArt(prayer: Prayer, modifier: Modifier = Modifier) {
    PrayerSceneArt(prayer.scenePhase, modifier)
}

private val tile = RoundRect(Rect(12f, 10f, 108f, 102f), CornerRadius(25f))
private val tilePath = Path().apply { addRoundRect(tile) }

private fun DrawScope.drawPrayerScene(phase: Float, fill: Boolean) {
    val style = PrayerSceneStyle.at(phase)
    val k = (if (fill) max(size.width, size.height) else min(size.width, size.height)) / 120f
    translate((size.width - 120f * k) / 2f, (size.height - 120f * k) / 2f) {
        scale(k, k, pivot = Offset.Zero) {
            drawShadow()

            drawRoundRect(style.edge, Offset(12f, 15f), Size(96f, 92f), CornerRadius(25f))
            drawPath(
                tilePath,
                Brush.verticalGradient(
                    colorStops = style.skyStops.zip(style.skyColors).toTypedArray(),
                    startY = 10f,
                    endY = 102f,
                ),
            )

            clipPath(tilePath) {
                drawStars(style)
                drawMoon(style)
                drawSun(style, phase)
                drawStreaks(style)
                drawClouds(style, phase)

                val back = hill(88f, Offset(34f, 74f), Offset(62f, 84f), Offset(90f, 92f), 80f)
                drawPath(back, Brush.verticalGradient(style.hillBack, startY = 74f, endY = 110f))
                drawMosque(style.mosque)
                val front = hill(96f, Offset(36f, 86f), Offset(64f, 92f), Offset(90f, 97f), 89f)
                drawPath(front, Brush.verticalGradient(style.hillFront, startY = 86f, endY = 110f))
            }

            // The tile's glossy highlight.
            val gloss = Path().apply {
                moveTo(19f, 36f)
                quadraticTo(19f, 17f, 38f, 17f)
                lineTo(70f, 17f)
            }
            drawPath(gloss, Color.White.copy(alpha = 0.38f), style = Stroke(2.4f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawShadow() {
    withTransform({
        translate(60f, 111f)
        scale(1f, 5f / 42f, pivot = Offset.Zero)
    }) {
        drawCircle(
            Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent), Offset.Zero, 42f),
            radius = 42f,
            center = Offset.Zero,
        )
    }
}

private fun DrawScope.drawSun(style: PrayerSceneStyle, phase: Float) {
    if (style.sunOpacity <= 0.01f) return
    val c = style.sunCenter
    val r = style.sunRadius
    val alpha = style.sunOpacity

    drawCircle(rgb(0xFFF3C4).copy(alpha = 0.4f), r * 1.75f, c, alpha = alpha)

    if (style.rayOpacity > 0.01f) {
        // The rays turn slowly as the sun travels.
        val turn = phase * 25f
        repeat(12) { i ->
            val angle = Math.toRadians((turn + i * 30f).toDouble())
            val dx = cos(angle).toFloat()
            val dy = sin(angle).toFloat()
            drawLine(
                style.rayColor,
                Offset(c.x + dx * r * 1.3f, c.y + dy * r * 1.3f),
                Offset(c.x + dx * r * 1.72f, c.y + dy * r * 1.72f),
                strokeWidth = 3.4f,
                cap = StrokeCap.Round,
                alpha = alpha * style.rayOpacity,
            )
        }
    }

    drawCircle(
        Brush.radialGradient(style.sunColors, Offset(c.x - 0.2f * r, c.y - 0.3f * r), 1.3f * r),
        r,
        c,
        alpha = alpha,
    )
}

private fun DrawScope.drawMoon(style: PrayerSceneStyle) {
    if (style.moonOpacity <= 0.01f) return
    val c = style.moonCenter
    val r = style.moonRadius

    drawCircle(rgb(0xFFE9A8).copy(alpha = 0.12f), r * 1.42f, c, alpha = style.moonOpacity)
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(c, r * 1.5f), Paint().apply { alpha = style.moonOpacity })
        drawCircle(
            Brush.linearGradient(listOf(rgb(0xFFF6D0), rgb(0xF2B437)), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)),
            r,
            c,
        )
        // Cut the crescent with a second disc up and to the right.
        drawCircle(Color.Black, 0.87f * r, Offset(c.x + 0.42f * r, c.y - 0.36f * r), blendMode = BlendMode.DstOut)
        canvas.restore()
    }
}

private class Star(val x: Float, val y: Float, val r: Float, val color: Color)

private val stars = listOf(
    Star(22f, 26f, 4.5f, rgb(0xFFF3C4)), Star(96f, 22f, 5f, rgb(0xFFF8DC)), Star(24f, 54f, 3f, Color.White),
    Star(100f, 60f, 2.8f, Color.White), Star(64f, 16f, 2.6f, Color.White), Star(72f, 58f, 2.2f, Color.White),
)

private fun DrawScope.drawStars(style: PrayerSceneStyle) {
    if (style.stars <= 0.01f) return
    stars.forEach { drawPath(sparkle(it.x, it.y, it.r), it.color, alpha = style.stars) }
}

private fun DrawScope.drawStreaks(style: PrayerSceneStyle) {
    if (style.streaks <= 0.01f) return
    for ((x1, x2, y) in listOf(Triple(20f, 50f, 44f), Triple(66f, 96f, 36f), Triple(74f, 100f, 50f))) {
        drawLine(rgb(0xFFD2A8), Offset(x1, y), Offset(x2, y), 3.2f, StrokeCap.Round, alpha = style.streaks * 0.6f)
    }
}

private fun DrawScope.drawClouds(style: PrayerSceneStyle, phase: Float) {
    if (style.clouds <= 0.01f) return
    // They drift right as the day goes on.
    val day = dayPosition(phase)
    // One path, so where the puffs overlap they don't look thicker.
    val path = Path().apply {
        addCloud(2f + day * 7f, 26f, 0.85f)
        addCloud(62f + day * 6f, 46f, 0.6f)
    }
    drawPath(path, Color.White, alpha = style.clouds)
}

private fun DrawScope.drawMosque(colours: List<Color>) {
    val (dome, domeDark, wall, wallDark, window) = colours

    for (x in listOf(30f, 84f)) {
        drawRoundRect(wallDark, Offset(x, 56f), Size(7f, 38f), CornerRadius(1.5f))
        drawRoundRect(wall, Offset(x - 1.5f, 64f), Size(10f, 3f), CornerRadius(1.5f))
        val cap = Path().apply {
            moveTo(x, 56f)
            quadraticTo(x, 49f, x + 3.5f, 45f)
            quadraticTo(x + 7f, 49f, x + 7f, 56f)
            close()
        }
        drawPath(cap, dome)
    }

    drawRoundRect(wall, Offset(40f, 74f), Size(41f, 20f), CornerRadius(2f))

    val domePath = Path().apply {
        moveTo(44f, 74f)
        cubicTo(40f, 60f, 52f, 56f, 60.5f, 46f)
        cubicTo(69f, 56f, 81f, 60f, 77f, 74f)
        close()
    }
    drawPath(domePath, dome)

    val shade = Path().apply {
        moveTo(66f, 53f)
        cubicTo(74f, 59f, 80f, 63f, 77f, 74f)
        lineTo(69f, 74f)
        cubicTo(73f, 66f, 71f, 59f, 66f, 53f)
        close()
    }
    drawPath(shade, domeDark.copy(alpha = 0.45f))

    val shine = Path().apply {
        moveTo(50f, 70f)
        quadraticTo(48f, 62f, 57f, 55f)
    }
    drawPath(shine, Color.White.copy(alpha = 0.45f), style = Stroke(2.2f, cap = StrokeCap.Round))

    drawLine(rgb(0xE9BF4C), Offset(60.5f, 47f), Offset(60.5f, 41f), 1.8f, StrokeCap.Round)
    drawCircle(rgb(0xF6D77A), 2.2f, Offset(60.5f, 40f))

    val door = Path().apply {
        moveTo(55.5f, 94f)
        lineTo(55.5f, 85f)
        quadraticTo(55.5f, 80f, 60.5f, 78f)
        quadraticTo(65.5f, 80f, 65.5f, 85f)
        lineTo(65.5f, 94f)
        close()
    }
    drawPath(door, window)

    for (x in listOf(45f, 71f)) {
        val arch = Path().apply {
            moveTo(x, 89f)
            lineTo(x, 83.5f)
            quadraticTo(x, 80.5f, x + 2.5f, 79.5f)
            quadraticTo(x + 5f, 80.5f, x + 5f, 83.5f)
            lineTo(x + 5f, 89f)
            close()
        }
        drawPath(arch, window)
    }
}

// endregion

// region Shapes

private fun sparkle(x: Float, y: Float, r: Float) = Path().apply {
    moveTo(x, y - r)
    quadraticTo(x, y, x + r, y)
    quadraticTo(x, y, x, y + r)
    quadraticTo(x, y, x - r, y)
    quadraticTo(x, y, x, y - r)
    close()
}

private fun Path.addCloud(x: Float, y: Float, k: Float) {
    for ((cx, cy, r) in listOf(Triple(6f, 8f, 6f), Triple(14f, 5f, 8f), Triple(23f, 8f, 6f))) {
        addOval(Rect(x + (cx - r) * k, y + (cy - r) * k, x + (cx + r) * k, y + (cy + r) * k))
    }
    addRoundRect(RoundRect(Rect(x + 2f * k, y + 7f * k, x + 27f * k, y + 14f * k), CornerRadius(3.5f * k)))
}

private fun hill(start: Float, control1: Offset, mid: Offset, control2: Offset, end: Float) = Path().apply {
    moveTo(8f, start)
    quadraticTo(control1.x, control1.y, mid.x, mid.y)
    quadraticTo(control2.x, control2.y, 112f, end)
    lineTo(112f, 110f)
    lineTo(8f, 110f)
    close()
}

// endregion
