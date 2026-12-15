package com.hasifofficial.hidayah.shared.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.core.models.quran.TajweedLegendItem
import com.hasifofficial.hidayah.core.models.quran.TajweedSwatch
import com.hasifofficial.hidayah.core.models.quran.TajweedText
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** The Mushaf page fonts' own colours, from their light and dark palettes, so List mode and the Mushaf colour rules alike. */
fun TajweedSwatch.color(isDark: Boolean): Color {
    val (light, dark) = when (this) {
        TajweedSwatch.MADD_NECESSARY -> 0xB50000 to 0xE30000
        TajweedSwatch.MADD_OBLIGATORY -> 0xF40000 to 0xFF5E8E
        TajweedSwatch.MADD_PERMISSIBLE -> 0xFF7B00 to 0xFF8E3B
        TajweedSwatch.MADD_NATURAL -> 0xCE9E00 to 0xFFC1E0
        TajweedSwatch.GHUNNAH -> 0x09B000 to 0x26B55D
        TajweedSwatch.QALQALAH -> 0x2FADFF to 0x00DEFF
        TajweedSwatch.NOT_PRONOUNCED -> 0xA5A5A5 to 0x9D9999
    }
    return Color(0xFF000000 or (if (isDark) dark else light).toLong())
}

fun TajweedLegendItem.color(isDark: Boolean): Color = swatch.color(isDark)

/** The ayah coloured as the Mushaf colours it; uncoloured letters keep the text's own colour. */
fun TajweedText.annotated(isDark: Boolean): AnnotatedString = buildAnnotatedString {
    for (run in colorRuns) {
        val swatch = run.swatch
        if (swatch == null) {
            append(run.text)
        } else {
            withStyle(SpanStyle(color = swatch.color(isDark))) { append(run.text) }
        }
    }
}

/** The colour key: a dot and the rule's name for each colour, two to a row. */
@Composable
fun TajweedLegend(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TajweedLegendItem.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { LegendEntry(it, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LegendEntry(item: TajweedLegendItem, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val title = stringResource(item.titleRes)
    Row(
        modifier.clearAndSetSemantics { contentDescription = title },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).background(item.color(colors.isDark), CircleShape))
        Text(title, fontSize = 12.sp, lineHeight = 15.sp, color = colors.title)
    }
}
