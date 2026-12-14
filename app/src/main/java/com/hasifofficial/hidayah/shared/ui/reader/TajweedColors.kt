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
import com.hasifofficial.hidayah.core.models.quran.TajweedText
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The common tajweed colour scheme, lightened in dark mode so the dark blues and purples stay
 * readable. The same values as iOS.
 */
fun TajweedLegendItem.color(isDark: Boolean): Color {
    val (light, dark) = when (this) {
        TajweedLegendItem.GHUNNAH -> 0xFF7E1E to 0xFF9A4D
        TajweedLegendItem.IKHFA -> 0x9400A8 to 0xD35BE8
        TajweedLegendItem.IKHFA_SHAFAWI -> 0xD500B7 to 0xF25AD9
        TajweedLegendItem.IDGHAM_WITH_GHUNNAH -> 0x169777 to 0x3CC9A3
        TajweedLegendItem.IDGHAM_WITHOUT_GHUNNAH -> 0x169200 to 0x4CC93A
        TajweedLegendItem.IDGHAM_SHAFAWI -> 0x58B800 to 0x7FD62E
        TajweedLegendItem.IQLAB -> 0x26BFFD to 0x5CD0FF
        TajweedLegendItem.QALQALAH -> 0xDD0008 to 0xFF5A5F
        TajweedLegendItem.MADD_NATURAL -> 0x537FFF to 0x7D9FFF
        TajweedLegendItem.MADD_PERMISSIBLE -> 0x4050FF to 0x7783FF
        TajweedLegendItem.MADD_OBLIGATORY -> 0x2144C1 to 0x5B7BEA
        TajweedLegendItem.MADD_NECESSARY -> 0x000EBC to 0x4E5BFF
        TajweedLegendItem.NOT_PRONOUNCED -> 0xAAAAAA to 0x7A7A7A
    }
    return Color(0xFF000000 or (if (isDark) dark else light).toLong())
}

/** The ayah with each rule's letters in its colour; the rest keeps the text's own colour. */
fun TajweedText.annotated(isDark: Boolean): AnnotatedString = buildAnnotatedString {
    for (run in runs) {
        val rule = run.rule
        if (rule == null) {
            append(run.text)
        } else {
            withStyle(SpanStyle(color = rule.legendItem.color(isDark))) { append(run.text) }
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
