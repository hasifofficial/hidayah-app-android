package com.hasifofficial.hidayah.features.quran.mushaf.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.withTimeoutOrNull
import androidx.core.content.res.ResourcesCompat
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.quran.MushafLayout
import com.hasifofficial.hidayah.core.models.quran.MushafTajweedLine
import com.hasifofficial.hidayah.core.models.quran.MushafTajweedLines
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts

/** Where the words of a line go: right to left, stretched to the full width like print, or centred. */
object MushafTajweedLineLayout {
    /**
     * @property scale how much the line's font shrinks to fit, 1 when it fits.
     * @property origins each word's left edge, in reading order.
     */
    data class Placement(val scale: Float, val origins: List<Float>)

    /**
     * [widths] are the words' widths in reading order at full size. A justified line spreads its
     * words across [width]; any line too wide for it shrinks, with [naturalGap] between words.
     */
    fun place(widths: List<Float>, width: Float, justified: Boolean, naturalGap: Float): Placement {
        val total = widths.sum()
        val gaps = maxOf(widths.size - 1, 0).toFloat()

        var scale = 1f
        var gap = naturalGap
        if (total + naturalGap * gaps > width && total > 0) {
            scale = width / (total + naturalGap * gaps)
            gap = naturalGap * scale
        } else if (justified && gaps > 0) {
            gap = (width - total) / gaps
        }

        val lineWidth = total * scale + gap * gaps
        // The first word sits at the right edge of the line.
        var x = (width + lineWidth) / 2
        val origins = widths.map { wordWidth ->
            x -= wordWidth * scale
            val origin = x
            x -= gap
            origin
        }
        return Placement(scale, origins)
    }
}

/** What a page needs to be drawn. */
data class MushafPageText(
    val lines: List<MushafTajweedLine>,
    /** Whether each line is a surah's last. */
    val endsSurah: List<Boolean>,
    /** Pages 1 and 2 centre every line. */
    val centresLines: Boolean,
    val bismillah: List<MushafTajweedLine.Word>,
)

/**
 * Where everything on a page goes at one size: each word's baseline and box, and each surah
 * title's band. Drawing and touch share it, so a highlighted ayah sits exactly on its words.
 */
class MushafPageTextLayout(
    text: MushafPageText,
    size: Size,
    typeface: Typeface,
    bismillahTypeface: Typeface?,
    private val paint: Paint,
) {
    /**
     * @property origin where the word's baseline starts.
     * @property frame the word's box, as tall as its row.
     * @property ayah null for the bismillah, which belongs to no ayah on the page.
     */
    class PlacedWord(
        val glyphs: String,
        val typeface: Typeface,
        val textSize: Float,
        val origin: Offset,
        val frame: Rect,
        val ayah: MushafLayout.AyahReference?,
        val row: Int,
    )

    class Title(val surah: Int, val frame: Rect)

    val words = ArrayList<PlacedWord>()
    val titles = ArrayList<Title>()

    /** The space between words, which highlights spread into. */
    var gap = 0f
        private set

    /** The ayah under [point]: the word there, or the nearest word on that row, so the gaps between words count too. */
    fun ayah(at: Offset): MushafLayout.AyahReference? {
        val nearest = words
            .filter { it.ayah != null && it.frame.top <= at.y && at.y < it.frame.bottom }
            .minByOrNull { distance(it.frame, at.x) } ?: return null
        return if (distance(nearest.frame, at.x) <= gap * 2) nearest.ayah else null
    }

    /** The ayah's words, one box per row they run across. */
    fun highlightFrames(ayah: MushafLayout.AyahReference): List<Rect> =
        words.filter { it.ayah == ayah }
            .groupBy { it.row }
            .toSortedMap()
            .values
            .map { onRow ->
                val union = onRow.map { it.frame }.reduce { a, b -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }
                Rect(union.left - gap / 2, union.top + union.height * 0.06f, union.right + gap / 2, union.bottom - union.height * 0.06f)
            }

    /** The end-of-ayah marker's box, where the ayah's marks go. */
    fun endMarkerFrame(ayah: MushafLayout.AyahReference): Rect? = words.lastOrNull { it.ayah == ayah }?.frame

    /** The ayahs with words on the page, in reading order. */
    val ayahs: List<MushafLayout.AyahReference> get() = words.mapNotNull { it.ayah }.distinct()

    private fun distance(frame: Rect, x: Float): Float =
        if (x < frame.left) frame.left - x else maxOf(x - frame.right, 0f)

    init {
        if (size.width > 0 && size.height > 0) {
            val rowHeight = size.height / MushafTajweedLines.LINES_PER_PAGE
            val fontSize = size.width / FULL_LINE_EMS
            val top = (MushafTajweedLines.LINES_PER_PAGE - text.lines.size) / 2f * rowHeight
            gap = NATURAL_GAP_EMS * fontSize

            text.lines.forEachIndexed { index, line ->
                val row = Rect(0f, top + index * rowHeight, size.width, top + (index + 1) * rowHeight)
                when (line) {
                    is MushafTajweedLine.Words -> place(
                        line.words, index, row, typeface, fontSize,
                        justified = !text.centresLines,
                        endsSurah = text.endsSurah.getOrElse(index) { false },
                        belongsToAyah = true,
                    )
                    MushafTajweedLine.Bismillah -> bismillahTypeface?.let {
                        place(text.bismillah, index, row, it, fontSize, justified = false, endsSurah = false, belongsToAyah = false)
                    }
                    is MushafTajweedLine.SurahTitle -> titles += Title(line.surah, row)
                }
            }
        }
    }

    /** Sets the words of a line, their baselines centred in the row. */
    private fun place(
        lineWords: List<MushafTajweedLine.Word>,
        index: Int,
        row: Rect,
        typeface: Typeface,
        fontSize: Float,
        justified: Boolean,
        endsSurah: Boolean,
        belongsToAyah: Boolean,
    ) {
        if (lineWords.isEmpty()) return
        paint.typeface = typeface
        paint.textSize = fontSize
        val widths = lineWords.map { paint.measureText(it.glyphs) }
        val naturalGap = NATURAL_GAP_EMS * fontSize
        val natural = widths.sum() + naturalGap * (lineWords.size - 1)
        val stretches = justified && (!endsSurah || natural >= row.width * CENTRED_BELOW)

        val placement = MushafTajweedLineLayout.place(widths, row.width, stretches, naturalGap)
        val drawnSize = fontSize * placement.scale
        paint.textSize = drawnSize
        val metrics = paint.fontMetrics
        val baseline = row.center.y + (-metrics.ascent - metrics.descent) / 2

        lineWords.forEachIndexed { offset, word ->
            val x = row.left + placement.origins[offset]
            words += PlacedWord(
                glyphs = word.glyphs,
                typeface = typeface,
                textSize = drawnSize,
                origin = Offset(x, baseline),
                frame = Rect(x, row.top, x + widths[offset] * placement.scale, row.bottom),
                ayah = if (belongsToAyah) MushafLayout.AyahReference(word.surah, word.ayah) else null,
                row = index,
            )
        }
    }

    companion object {
        /** The glyph width, in ems, of a full line: about the widest 1% of lines, which the rest stretch to. */
        const val FULL_LINE_EMS = 18.1f
        /** Space between words on a centred line, in ems. */
        const val NATURAL_GAP_EMS = 0.15f
        /** A surah's last line shorter than this share of the width is centred. */
        const val CENTRED_BELOW = 0.8f
    }
}

/**
 * A Mushaf page set in its colour font, in tajweed colours or plain: 15 lines from the top, or on
 * pages 1 and 2 their 8 lines in the middle, as printed. Draws nothing until [typeface] is read.
 *
 * An ayah can be highlighted behind its words, and marked above its end marker when it is
 * bookmarked or has a note. A long press picks the ayah under the finger.
 *
 * @param bismillahTypeface page 1's font, which the bismillah above each surah is set in.
 * @param onLongPress called with the ayah under a long press; null for a page that can't be picked from.
 */
@Composable
fun MushafTajweedPageText(
    text: MushafPageText,
    typeface: Typeface?,
    bismillahTypeface: Typeface?,
    modifier: Modifier = Modifier,
    highlighted: MushafLayout.AyahReference? = null,
    bookmarked: Set<MushafLayout.AyahReference> = emptySet(),
    noted: Set<MushafLayout.AyahReference> = emptySet(),
    onLongPress: ((MushafLayout.AyahReference) -> Unit)? = null,
) {
    val colors = AppColors.current
    val context = LocalContext.current
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG) }
    val titlePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = ResourcesCompat.getFont(context, R.font.surah_name_v2)
            textAlign = Paint.Align.CENTER
        }
    }
    val bookmarkMark = rememberVectorPainter(Icons.Filled.Bookmark)
    val noteMark = rememberVectorPainter(Icons.AutoMirrored.Filled.StickyNote2)
    val touchPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val currentText by rememberUpdatedState(text)
    val currentTypeface by rememberUpdatedState(typeface)
    val currentBismillah by rememberUpdatedState(bismillahTypeface)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    val touch = if (onLongPress == null) Modifier else Modifier.mushafLongPress { point, size ->
        val face = currentTypeface ?: return@mushafLongPress false
        val ayah = MushafPageTextLayout(currentText, size.toSize(), face, currentBismillah, touchPaint).ayah(point)
            ?: return@mushafLongPress false
        currentOnLongPress?.invoke(ayah)
        true
    }

    Canvas(modifier.then(touch)) {
        typeface ?: return@Canvas
        val layout = MushafPageTextLayout(text, size, typeface, bismillahTypeface, paint)
        highlighted?.let { ayah ->
            layout.highlightFrames(ayah).forEach { frame ->
                drawRoundRect(colors.lightGreen.copy(alpha = 0.22f), frame.topLeft, frame.size, CornerRadius(frame.height * 0.18f))
            }
        }
        layout.titles.forEach { drawTitle(it, titlePaint, colors.mushafGold, colors.lightGreen) }
        drawWords(layout, paint, colors.title)
        if (bookmarked.isNotEmpty() || noted.isNotEmpty()) {
            drawMarks(layout, bookmarked, noted, bookmarkMark, noteMark, colors.mushafGold)
        }
    }
}

/** A small bookmark or note sign above each marked ayah's end marker. */
private fun DrawScope.drawMarks(
    layout: MushafPageTextLayout,
    bookmarked: Set<MushafLayout.AyahReference>,
    noted: Set<MushafLayout.AyahReference>,
    bookmarkMark: Painter,
    noteMark: Painter,
    gold: Color,
) {
    val tint = ColorFilter.tint(gold)
    layout.ayahs.forEach { ayah ->
        val marks = buildList {
            if (ayah in bookmarked) add(bookmarkMark)
            if (ayah in noted) add(noteMark)
        }
        val marker = layout.endMarkerFrame(ayah)
        if (marks.isEmpty() || marker == null) return@forEach
        val side = marker.height * 0.22f
        val step = side * 1.3f
        var x = marker.center.x - step * (marks.size - 1) / 2
        marks.forEach { mark ->
            translate(x - side / 2, marker.top) {
                with(mark) { draw(Size(side, side), colorFilter = tint) }
            }
            x += step
        }
    }
}

/**
 * Calls [onLongPress] with where a still finger was held down, and the element's size. A finger that moves, a second
 * finger or an early lift lets the gesture go, so swipes, pinches and taps still win. When
 * [onLongPress] takes the press (returns true) the rest of the touch is consumed, so lifting the
 * finger isn't also a tap.
 */
private fun Modifier.mushafLongPress(onLongPress: (point: Offset, size: IntSize) -> Boolean): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val held = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed || event.changes.count { it.pressed } > 1) return@withTimeoutOrNull false
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) return@withTimeoutOrNull false
            }
            @Suppress("UNREACHABLE_CODE")
            false
        } == null
        if (!held || !onLongPress(down.position, size)) return@awaitEachGesture
        while (true) {
            val event = awaitPointerEvent()
            event.changes.forEach { it.consume() }
            if (event.changes.none { it.pressed }) break
        }
    }
}

/** The words in their fonts; the text colour is for any glyph the font leaves uncoloured. */
internal fun DrawScope.drawWords(layout: MushafPageTextLayout, paint: Paint, textColor: Color) {
    paint.color = textColor.toArgb()
    drawIntoCanvas { canvas ->
        layout.words.forEach { word ->
            paint.typeface = word.typeface
            paint.textSize = word.textSize
            canvas.nativeCanvas.drawText(word.glyphs, word.origin.x, word.origin.y, paint)
        }
    }
}

/** The surah's calligraphic name in a gold band with a star at each end, like the title panels of a printed Mushaf. */
internal fun DrawScope.drawTitle(title: MushafPageTextLayout.Title, paint: Paint, gold: Color, green: Color) {
    val row = title.frame
    val band = Rect(row.left, row.top + row.height * 0.1f, row.right, row.bottom - row.height * 0.1f)
    val corner = CornerRadius(band.height * 0.2f)
    drawRoundRect(gold.copy(alpha = 0.1f), band.topLeft, band.size, corner)
    drawRoundRect(gold, band.topLeft, band.size, corner, style = Stroke(1.2f * density))
    val inset = 3 * density
    drawRoundRect(
        gold.copy(alpha = 0.45f),
        Offset(band.left + inset, band.top + inset),
        Size(band.width - inset * 2, band.height - inset * 2),
        CornerRadius(maxOf(band.height * 0.2f - inset, 0f)),
        style = Stroke(0.6f * density),
    )

    val starSide = band.height * 0.56f
    listOf(band.left + band.height * 0.5f, band.right - band.height * 0.5f).forEach { x ->
        val star = Rect(x - starSide / 2, band.center.y - starSide / 2, x + starSide / 2, band.center.y + starSide / 2)
        drawPath(mushafStarPath(star), green, style = Stroke(1 * density))
    }

    val ligature = AppFonts.surahNameLigature(title.surah) ?: return
    paint.color = gold.toArgb()
    paint.textSize = band.height * 0.7f
    val metrics = paint.fontMetrics
    drawIntoCanvas {
        it.nativeCanvas.drawText(ligature, band.center.x, band.center.y - (metrics.ascent + metrics.descent) / 2, paint)
    }
}
