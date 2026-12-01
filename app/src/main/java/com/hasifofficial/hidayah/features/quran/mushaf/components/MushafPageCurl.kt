package com.hasifofficial.hidayah.features.quran.mushaf.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawTransform
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The shape of a leaf bending over a cylinder as it turns.
 *
 * Measured with the spine at x = 0 and the leaf lying to its right, [width] wide; a leaf on the
 * left is the mirror image. The cylinder's line crosses the leaf's leading corner at
 * ([axis], [pivotY]) and leans by [tiltRadians], so a leaf held near a corner peels from it. The
 * line passes through the leading corner's height, so it never reaches past the spine.
 */
class LeafCurl private constructor(
    val axis: Float,
    val radius: Float,
    val pivotY: Float,
    val tiltRadians: Float,
    /** How far the leaf stands off the page, 0 to 1, for its shadows. */
    val lift: Float,
) {
    companion object {
        /**
         * @param progress 0 lying flat, 1 turned over.
         * @param lead where the leaf is held: -1 its top corner, 0 the middle, 1 its bottom corner.
         */
        fun at(progress: Float, lead: Float, width: Float, height: Float): LeafCurl {
            val p = progress.coerceIn(0f, 1f)
            val tilt = lead.coerceIn(-1f, 1f) * MAX_TILT * (1 - smoothStep(p))
            val cosTilt = cos(tilt)
            // The leading corner goes straight from one outer edge to the other.
            val corner = width * (1 - 2 * p)
            var low = 0f
            var high = width
            repeat(24) {
                val middle = (low + high) / 2
                val radius = radius(middle, width)
                val depth = (width - middle) * cosTilt
                if (width + cosTilt * (shown(depth, radius) - depth) < corner) low = middle else high = middle
            }
            val axis = (low + high) / 2
            val radius = radius(axis, width)
            return LeafCurl(
                axis = axis,
                radius = radius,
                pivotY = if (tilt < 0) 0f else height,
                tiltRadians = tilt,
                lift = min(1f, (width - axis) / (width * 0.15f)) * (radius / (width * MAX_RADIUS)),
            )
        }

        /** Where a point [depth] past the cylinder's line shows, seen from above. */
        private fun shown(depth: Float, radius: Float): Float = when {
            depth <= 0 -> depth
            depth < PI_F * radius -> radius * sin(depth / radius)
            else -> PI_F * radius - depth
        }

        /** The roll flattens as it nears the spine. */
        private fun radius(axis: Float, width: Float) = width * MAX_RADIUS * smoothStep(axis / (width * 0.45f))

        private fun smoothStep(x: Float): Float = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

        private const val MAX_RADIUS = 0.1f
        private const val MAX_TILT = 0.26f
    }
}

/** One side of a sheet of paper: its [page] as drawn, and whether it runs outward from the spine right to left. */
class LeafFace(val page: GraphicsLayer?, val paper: Color, val isMirrored: Boolean)

/**
 * Draws the turning leaf and the page it uncovers, over an open book that fills this scope.
 *
 * The leaf is cut into strips along the cylinder; each is the page itself moved and squeezed
 * across the bend, so nothing is copied to an image. The side still facing up is drawn first and
 * the underside over it, which keeps them in order however the leaf leans.
 *
 * @param fromLeft the left page turns over to the right, as reading on does in a Mushaf.
 */
fun DrawScope.drawTurningLeaf(
    curl: LeafCurl,
    fromLeft: Boolean,
    front: LeafFace,
    back: LeafFace,
    uncovered: LeafFace,
    cornerRadius: Float,
    shadowWidth: Float,
) {
    val leaf = Size(size.width / 2, size.height)
    val sheet = Path().apply {
        val round = CornerRadius(cornerRadius)
        addRoundRect(RoundRect(Rect(Offset.Zero, leaf), topRight = round, bottomRight = round))
    }
    withTransform({
        translate(left = leaf.width)
        if (fromLeft) scale(-1f, 1f, Offset.Zero)
    }) {
        drawFace(uncovered, leaf, sheet)
        drawFoldShadow(curl, sheet, shadowWidth)
        drawFront(curl, front, leaf, sheet)
        drawEdgeShadow(curl, leaf, cornerRadius, shadowWidth)
        drawBack(curl, back, leaf, sheet)
    }
}

private fun DrawScope.drawFace(face: LeafFace, leaf: Size, sheet: Path) {
    if (face.page == null) {
        drawPath(sheet, face.paper)
    } else if (face.isMirrored) {
        withTransform({
            translate(left = leaf.width)
            scale(-1f, 1f, Offset.Zero)
        }) { drawLayer(face.page) }
    } else {
        drawLayer(face.page)
    }
}

/** The part lying flat, then the bend up to where the leaf stands on edge. */
private fun DrawScope.drawFront(curl: LeafCurl, face: LeafFace, leaf: Size, sheet: Path) {
    strip(curl, from = -far(leaf), to = 0f, shownFrom = -far(leaf), shownTo = 0f) { drawFace(face, leaf, sheet) }
    if (curl.radius < 0.5f) return
    repeat(STRIPS) { index ->
        val start = HALF_PI * index / STRIPS
        val end = HALF_PI * (index + 1) / STRIPS
        strip(
            curl, from = start * curl.radius, to = end * curl.radius,
            shownFrom = curl.radius * sin(start), shownTo = curl.radius * sin(end),
            overlapBefore = 1f,
        ) {
            drawFace(face, leaf, sheet)
            drawPath(sheet, shade(curl, start, end) { 0.24f * (1 - cos(it)) })
        }
    }
}

/** The underside: the rest of the bend, then the part lying face down. */
private fun DrawScope.drawBack(curl: LeafCurl, face: LeafFace, leaf: Size, sheet: Path) {
    if (curl.radius >= 0.5f) {
        repeat(STRIPS) { index ->
            val start = HALF_PI + HALF_PI * index / STRIPS
            val end = HALF_PI + HALF_PI * (index + 1) / STRIPS
            strip(
                curl, from = start * curl.radius, to = end * curl.radius,
                shownFrom = curl.radius * sin(start), shownTo = curl.radius * sin(end),
                overlapBefore = if (index == 0) 0f else 1f,
            ) {
                drawFace(face, leaf, sheet)
                drawPath(sheet, shade(curl, start, end) { BACK_SHADE * curl.lift + 0.18f * (1 + cos(it)) })
            }
        }
    }
    val halfTurn = PI_F * curl.radius
    strip(
        curl, from = halfTurn, to = halfTurn + far(leaf), shownFrom = 0f, shownTo = -far(leaf),
        overlapBefore = if (curl.radius < 0.5f) 0f else 1f,
    ) {
        drawFace(face, leaf, sheet)
        drawPath(sheet, Color.Black.copy(alpha = BACK_SHADE * curl.lift))
    }
}

/** The shadow the bend throws on the page being uncovered. */
private fun DrawScope.drawFoldShadow(curl: LeafCurl, sheet: Path, shadowWidth: Float) {
    if (curl.lift <= 0f) return
    val width = shadowWidth * 2
    clipPath(sheet) {
        withTransform({ toCylinder(curl) }) {
            drawRect(
                Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.3f * curl.lift),
                    0.35f to Color.Black.copy(alpha = 0.12f * curl.lift),
                    1f to Color.Transparent,
                    startX = curl.radius, endX = curl.radius + width,
                ),
                topLeft = Offset(0f, -size.height * 3),
                size = Size(curl.radius + width, size.height * 6),
            )
        }
    }
}

/** The soft shadow the leaf's free edges throw on the pages below them. */
private fun DrawScope.drawEdgeShadow(curl: LeafCurl, leaf: Size, cornerRadius: Float, shadowWidth: Float) {
    val halfTurn = PI_F * curl.radius
    val past = (leaf.width - curl.axis) * cos(curl.tiltRadians) - halfTurn
    val alpha = 0.22f * curl.lift * (past / shadowWidth).coerceIn(0f, 1f)
    if (alpha <= 0f) return
    clipRect(-leaf.width, 0f, leaf.width, leaf.height) {
        strip(curl, from = halfTurn, to = halfTurn + far(leaf), shownFrom = 0f, shownTo = -far(leaf)) {
            // Each step adds a little, so the shadow fades outward and around the corners.
            for (step in 1..SHADOW_STEPS) {
                val spread = shadowWidth * step / SHADOW_STEPS
                drawRoundRect(
                    Color.Black.copy(alpha = alpha * 1.6f * (1 - (step - 0.5f) / SHADOW_STEPS) / SHADOW_STEPS),
                    topLeft = Offset(-spread, -spread),
                    size = Size(leaf.width + spread * 2, leaf.height + spread * 2),
                    cornerRadius = CornerRadius(cornerRadius + spread),
                )
            }
        }
    }
}

/**
 * Draws the part of the leaf between two distances past the cylinder's line where it shows once
 * bent. [overlapBefore] covers the hairline between neighbouring strips.
 */
private inline fun DrawScope.strip(
    curl: LeafCurl,
    from: Float,
    to: Float,
    shownFrom: Float,
    shownTo: Float,
    overlapBefore: Float = 0f,
    crossinline draw: DrawScope.() -> Unit,
) {
    val squeeze = (shownTo - shownFrom) / (to - from)
    if (abs(squeeze) < 0.001f) return
    val clipFrom = if (shownTo > shownFrom) shownFrom - overlapBefore else shownFrom + overlapBefore
    val reach = size.height * 3
    withTransform({
        toCylinder(curl)
        clipRect(min(clipFrom, shownTo), -reach, max(clipFrom, shownTo), reach)
        translate(left = shownFrom - squeeze * from)
        scale(squeeze, 1f, Offset.Zero)
        rotate(-degrees(curl.tiltRadians), Offset.Zero)
        translate(-curl.axis, -curl.pivotY)
    }) { draw() }
}

/** Moves to the cylinder's own axes: x is the distance past its line, y runs along it. */
private fun DrawTransform.toCylinder(curl: LeafCurl) {
    translate(curl.axis, curl.pivotY)
    rotate(degrees(curl.tiltRadians), Offset.Zero)
}

/** A shade over the bend between two angles, in the leaf's own coordinates. */
private fun shade(curl: LeafCurl, startAngle: Float, endAngle: Float, alpha: (Float) -> Float): Brush {
    fun point(angle: Float) = Offset(
        curl.axis + cos(curl.tiltRadians) * angle * curl.radius,
        curl.pivotY + sin(curl.tiltRadians) * angle * curl.radius,
    )
    return Brush.linearGradient(
        listOf(Color.Black.copy(alpha = alpha(startAngle)), Color.Black.copy(alpha = alpha(endAngle))),
        start = point(startAngle),
        end = point(endAngle),
    )
}

/** Past any corner of the leaf. */
private fun far(leaf: Size) = leaf.width + leaf.height

private fun degrees(radians: Float) = radians * 180f / PI_F

private const val PI_F = PI.toFloat()
private const val HALF_PI = PI_F / 2
private const val STRIPS = 8
private const val SHADOW_STEPS = 10
private const val BACK_SHADE = 0.05f
