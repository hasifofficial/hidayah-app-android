package com.hasifofficial.hidayah.shared.ui.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.core.models.quran.TajweedText
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts

/**
 * Arabic text in the reader's Arabic font (Kitab), with an optional transliteration and
 * translation below it. Has 16dp horizontal padding built in.
 *
 * @param arabicFontSize in sp; usually `ReadingPreferences.arabicFontSize`.
 * @param numberFontFamily when set, runs of Arabic-Indic digits (U+0660–U+0669, such as ayah
 *   end markers) use this font while the words stay in Kitab.
 * @param tajweed when set, the Arabic is drawn from this, with each tajweed rule in its colour,
 *   in place of [arabic].
 */
@Composable
fun ReaderTextBlock(
    arabic: String,
    arabicFontSize: Float,
    modifier: Modifier = Modifier,
    latin: String? = null,
    translation: String? = null,
    translationIsRTL: Boolean = false,
    numberFontFamily: FontFamily? = null,
    tajweed: TajweedText? = null,
) {
    val colors = AppColors.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(modifier.fillMaxWidth()) {
        val isDark = colors.isDark
        val styled = remember(arabic, numberFontFamily, tajweed, isDark) {
            when {
                tajweed != null -> tajweed.annotated(isDark)
                numberFontFamily != null -> styledArabic(arabic, numberFontFamily)
                else -> AnnotatedString(arabic)
            }
        }
        Text(
            text = styled,
            style = arabicTextStyle(arabicFontSize),
            color = onSurface,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp),
        )

        if (latin != null) {
            Text(
                latin,
                fontSize = 13.sp,
                fontStyle = FontStyle.Italic,
                lineHeight = 19.sp,
                color = colors.textGray,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp),
            )
        }

        if (translation != null) {
            Text(
                translation,
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    textAlign = if (translationIsRTL) TextAlign.Right else TextAlign.Left,
                    textDirection = if (translationIsRTL) TextDirection.Rtl else TextDirection.Content,
                ),
                color = onSurface,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
            )
        }
    }
}

/**
 * The text style the readers use for Arabic: Kitab at [fontSize] sp, right-aligned and
 * right-to-left, with extra line height so diacritics never clip.
 */
fun arabicTextStyle(fontSize: Float, fontFamily: FontFamily = AppFonts.kitab): TextStyle = TextStyle(
    fontFamily = fontFamily,
    fontSize = fontSize.sp,
    lineHeight = (fontSize * 1.85f).sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textAlign = TextAlign.Right,
    textDirection = TextDirection.Rtl,
)

/** [arabic] with each run of Arabic-Indic digits in [numberFont]; the rest inherits Kitab. */
fun styledArabic(arabic: String, numberFont: FontFamily): AnnotatedString = buildAnnotatedString {
    val run = StringBuilder()
    var runIsNumber = false
    fun flush() {
        if (run.isEmpty()) return
        if (runIsNumber) withStyle(SpanStyle(fontFamily = numberFont)) { append(run) } else append(run)
        run.clear()
    }
    for (ch in arabic) {
        val isNumber = ch.code in 0x0660..0x0669
        if (isNumber != runIsNumber) {
            flush()
            runIsNumber = isNumber
        }
        run.append(ch)
    }
    flush()
}

/** The hairline that ends each reader row. */
@Composable
fun ReaderRowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp),
        thickness = 0.5.dp,
        color = AppColors.current.textGray.copy(alpha = 0.25f),
    )
}
