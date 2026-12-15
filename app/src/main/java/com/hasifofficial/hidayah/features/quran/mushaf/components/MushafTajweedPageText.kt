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
 * title's band.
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

    /** The space between words. */
    var gap = 0f
        private set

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
 * @param bismillahTypeface page 1's font, which the bismillah above each surah is set in.
 */
@Composable
fun MushafTajweedPageText(
    text: MushafPageText,
    typeface: Typeface?,
    bismillahTypeface: Typeface?,
    modifier: Modifier = Modifier,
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
    Canvas(modifier) {
        typeface ?: return@Canvas
        val layout = MushafPageTextLayout(text, size, typeface, bismillahTypeface, paint)
        layout.titles.forEach { drawTitle(it, titlePaint, colors.mushafGold, colors.lightGreen) }
        drawWords(layout, paint, colors.title)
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
