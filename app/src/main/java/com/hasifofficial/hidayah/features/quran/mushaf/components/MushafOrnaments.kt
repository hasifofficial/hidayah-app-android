package com.hasifofficial.hidayah.features.quran.mushaf.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.quran.MushafLayout
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * An eight-pointed star, the shape printed Mushafs use for page numbers and hizb markers.
 * [innerRatio] is how far the inner corners sit from the centre, as a share of the radius.
 */
fun mushafStarPath(rect: Rect, innerRatio: Float = 0.76f): Path {
    val center = rect.center
    val outer = minOf(rect.width, rect.height) / 2
    val inner = outer * innerRatio
    return Path().apply {
        for (index in 0 until 16) {
            val radius = if (index % 2 == 0) outer else inner
            val angle = index * PI / 8 - PI / 2
            val x = center.x + radius * cos(angle).toFloat()
            val y = center.y + radius * sin(angle).toFloat()
            if (index == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

/** The star outline, as a composable (used by the error state). */
@Composable
fun MushafStar(color: Color, strokeWidth: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val inset = strokeWidth.toPx() / 2
        drawPath(
            mushafStarPath(Rect(inset, inset, size.width - inset, size.height - inset)),
            color,
            style = Stroke(strokeWidth.toPx()),
        )
    }
}

/**
 * The page border, in the manner of an illuminated Mushaf: a gold double rule, a band of small
 * gold stars and green diamonds, a Rub el Hizb star in each corner, and a green double rule inside.
 */
@Composable
fun MushafFrame(modifier: Modifier = Modifier) {
    val gold = AppColors.current.mushafGold
    val green = AppColors.current.lightGreen
    Canvas(modifier) { MushafBorderPainter.draw(this, gold, green) }
}

/** Draws the page border. Every inset is in dp, measured from the outer edge, inside [MushafPageMetrics.frameWidth]. */
object MushafBorderPainter {
    private const val BAND_OUTER = 4.5f
    private const val BAND_INNER = 13.5f
    private const val BAND_CENTER = (BAND_OUTER + BAND_INNER) / 2
    private const val MOTIF_SPACING = 9f
    private const val STAR_RADIUS = 3.4f
    private const val DIAMOND_RADIUS = 1.9f
    private const val CORNER_RADIUS = 7f

    fun draw(scope: DrawScope, gold: Color, green: Color) = with(scope) {
        val d = density
        val rect = Rect(Offset.Zero, size)
        if (rect.width <= 4 * BAND_INNER * d || rect.height <= 4 * BAND_INNER * d) return@with

        // Gold double rule outside.
        strokeRect(rect, 0.75f, 5f, gold, 1.5f)
        strokeRect(rect, 3.4f, 4f, gold, 0.75f)
        // A faint green thread through the band ties the motifs together.
        strokeRect(rect, BAND_CENTER, 3f, green.copy(alpha = 0.35f), 0.5f)
        // Green double rule inside.
        strokeRect(rect, BAND_INNER + 0.4f, 3f, green, 0.75f)
        strokeRect(rect, MushafPageMetrics.frameWidth.value - 0.25f, 2f, green.copy(alpha = 0.7f), 0.5f)

        drawEdgeMotifs(rect, gold, green)

        val c = BAND_CENTER * d
        listOf(
            Offset(rect.left + c, rect.top + c),
            Offset(rect.right - c, rect.top + c),
            Offset(rect.left + c, rect.bottom - c),
            Offset(rect.right - c, rect.bottom - c),
        ).forEach { drawRubElHizb(it, CORNER_RADIUS * d, gold, green) }
    }

    /** Alternating stars and diamonds along each edge, between the corner stars, starting and ending on a star. */
    private fun DrawScope.drawEdgeMotifs(rect: Rect, gold: Color, green: Color) {
        val d = density
        val c = BAND_CENTER * d
        val clearance = (CORNER_RADIUS + 4) * d
        val edges = listOf(
            Offset(rect.left + c + clearance, rect.top + c) to Offset(rect.right - c - clearance, rect.top + c),
            Offset(rect.left + c + clearance, rect.bottom - c) to Offset(rect.right - c - clearance, rect.bottom - c),
            Offset(rect.left + c, rect.top + c + clearance) to Offset(rect.left + c, rect.bottom - c - clearance),
            Offset(rect.right - c, rect.top + c + clearance) to Offset(rect.right - c, rect.bottom - c - clearance),
        )
        val star = STAR_RADIUS * d
        val diamond = DIAMOND_RADIUS * d
        for ((start, end) in edges) {
            motifPoints(start, end, MOTIF_SPACING * d).forEachIndexed { index, point ->
                if (index % 2 == 0) {
                    drawPath(
                        mushafStarPath(Rect(point.x - star, point.y - star, point.x + star, point.y + star), 0.55f),
                        gold,
                    )
                } else {
                    drawPath(diamondPath(point, diamond), green)
                }
            }
        }
    }

    /** Evenly spaced points from [start] to [end], an odd number of them so both ends get a star. */
    private fun motifPoints(start: Offset, end: Offset, spacing: Float): List<Offset> {
        val length = hypot(end.x - start.x, end.y - start.y)
        if (length <= 0f) return listOf(start)
        var count = (length / spacing).toInt() + 1
        if (count % 2 == 0) count += 1
        if (count <= 1) return listOf(start)
        return (0 until count).map { index ->
            val t = index.toFloat() / (count - 1)
            Offset(start.x + (end.x - start.x) * t, start.y + (end.y - start.y) * t)
        }
    }

    /** The Rub el Hizb: two overlapping gold squares, a green star inside and a gold dot at the centre. */
    private fun DrawScope.drawRubElHizb(center: Offset, radius: Float, gold: Color, green: Color) {
        val side = radius * 2 / sqrt(2f)
        val topLeft = Offset(center.x - side / 2, center.y - side / 2)
        drawRect(gold, topLeft, Size(side, side))
        rotate(45f, pivot = center) { drawRect(gold, topLeft, Size(side, side)) }

        val innerRadius = radius * 0.55f
        drawPath(
            mushafStarPath(
                Rect(center.x - innerRadius, center.y - innerRadius, center.x + innerRadius, center.y + innerRadius),
                0.6f,
            ),
            green,
        )
        drawCircle(gold, radius * 0.16f, center)
    }

    private fun diamondPath(center: Offset, radius: Float) = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }

    private fun DrawScope.strokeRect(rect: Rect, insetDp: Float, cornerDp: Float, color: Color, widthDp: Float) {
        val inset = insetDp * density
        val corner = cornerDp * density
        val path = Path().apply {
            addRoundRect(
                RoundRect(
                    rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset,
                    CornerRadius(corner, corner),
                ),
            )
        }
        drawPath(path, color, style = Stroke(widthDp * density))
    }
}

/** The page number in a gold star, at the foot of the page. */
@Composable
fun MushafStarMedallion(text: String, modifier: Modifier = Modifier) {
    val gold = AppColors.current.mushafGold
    Box(modifier.size(30.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val outerInset = 0.6.dp.toPx()
            drawPath(
                mushafStarPath(Rect(outerInset, outerInset, size.width - outerInset, size.height - outerInset)),
                gold,
                style = Stroke(1.2.dp.toPx()),
            )
            val inner = 4.dp.toPx()
            drawPath(
                mushafStarPath(Rect(inner, inner, size.width - inner, size.height - inner)),
                gold.copy(alpha = 0.35f),
                style = Stroke(0.6.dp.toPx()),
            )
        }
        Text(
            text,
            color = gold,
            fontSize = if (text.length > 2) 9.sp else 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** The margin mark where a quarter hizb begins: the hizb number on a new hizb, otherwise ¼, ½ or ¾. */
@Composable
fun MushafQuarterMarker(quarter: Int, hizbText: (Int) -> String, modifier: Modifier = Modifier) {
    val green = AppColors.current.lightGreen
    val label = when ((quarter - 1) % MushafLayout.QUARTERS_PER_HIZB) {
        0 -> hizbText((quarter - 1) / MushafLayout.QUARTERS_PER_HIZB + 1)
        1 -> "¼"
        2 -> "½"
        else -> "¾"
    }
    Box(modifier.size(20.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawPath(mushafStarPath(Rect(Offset.Zero, size), 0.7f), green) }
        Text(
            label,
            color = Color.White,
            fontSize = if (label.length > 1) 7.sp else 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** Red like a printed Mushaf's ribbon marker, and set apart from the gold and green ornament. */
val MushafRibbonColor = Color(0xFFFF3B30)

/** A ribbon hanging from the top of the page: filled red when the page is bookmarked, a faint outline otherwise. */
@Composable
fun MushafBookmarkRibbon(isBookmarked: Boolean, page: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val outline = AppColors.current.textGray.copy(alpha = 0.45f)
    val fill by animateColorAsState(if (isBookmarked) MushafRibbonColor else Color.Transparent, spring(), label = "ribbon")
    val stroke by animateColorAsState(if (isBookmarked) MushafRibbonColor else outline, spring(), label = "ribbonStroke")
    val label = if (isBookmarked) {
        stringResource(R.string.quran_mushaf_remove_bookmark_format, page)
    } else {
        stringResource(R.string.quran_mushaf_add_bookmark_format, page)
    }
    Box(
        modifier
            .size(44.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(Modifier.padding(top = 0.dp).size(width = 14.dp, height = 26.dp)) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(size.width / 2, size.height - size.width * 0.5f)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, fill)
            drawPath(path, stroke, style = Stroke(1.dp.toPx()))
        }
    }
}
