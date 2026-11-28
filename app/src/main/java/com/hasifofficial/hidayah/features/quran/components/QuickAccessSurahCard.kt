package com.hasifofficial.hidayah.features.quran.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.core.featureflags.numberOrNull
import com.hasifofficial.hidayah.core.featureflags.toWholeInt
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.horizontalBleed
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement

/** Which surahs Quran Quick Access offers, set by the `quranQuickAccessSurahs` feature flag. */
object QuickAccessSurahs {
    /** Used when the flag is missing or isn't a list of numbers. */
    val defaultNumbers = listOf(18, 32, 36, 56, 67)

    /**
     * The surah numbers in [value], in order. Numbers outside 1..114, repeats and anything that
     * isn't a whole number are skipped. An empty list stays empty, which hides Quick Access.
     */
    fun numbers(value: JsonElement?): List<Int> {
        val items = value as? JsonArray ?: return defaultNumbers
        val numbers = mutableListOf<Int>()
        for (item in items) {
            val number = item.numberOrNull()?.toWholeInt() ?: continue
            if (number in 1..114 && number !in numbers) numbers += number
        }
        return numbers
    }
}

/** The surahs Quran Quick Access shows, in order, from the feature flags. `RootScreen` provides it. */
val LocalQuickAccessSurahNumbers = compositionLocalOf { QuickAccessSurahs.defaultNumbers }

/** The surahs from [numbers] found in this list, in that order. */
fun List<SurahListResponse>.quickAccessSurahs(numbers: List<Int>): List<SurahListResponse> =
    numbers.mapNotNull { number -> firstOrNull { it.number == number } }

/**
 * A compact surah card, shown in the Quick Access rows of the
 * Quran list and Home, and for bookmarks on Home (with the verse as [detail]).
 *
 * @param detail an extra line under the name, such as the bookmarked verse.
 * @param illustration the illustration in the top corner: a mushaf, or a bookmark.
 * @param width the card's content width, 142dp by default. Pass `Dp.Unspecified` to fill a grid cell
 *   (then give [modifier] a width).
 */
@Composable
fun QuickAccessSurahCard(
    surah: SurahListResponse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    @DrawableRes illustration: Int = Illustration.quranClosed,
    width: Dp = 142.dp,
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(18.dp)
    val label = listOfNotNull(surah.englishName, detail, surah.name).joinToString(", ")
    Column(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(colors.lightGreen.copy(alpha = 0.14f), colors.backgroundGray)))
            .border(1.dp, colors.lightGreen.copy(alpha = 0.14f), shape)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
            }
            .padding(12.dp)
            .then(if (width != Dp.Unspecified) Modifier.width(width) else Modifier),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(28.dp).background(colors.lightGreen.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("${surah.number ?: 0}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.lightGreen)
            }
            Spacer(Modifier.weight(1f))
            IllustrationImage(illustration, size = 28.dp)
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                surah.englishName.orEmpty(),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (detail != null) {
                Text(
                    detail,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val ligature = surah.number?.let(AppFonts::surahNameLigature)
        if (ligature != null) {
            Text(
                ligature,
                fontFamily = AppFonts.surahName,
                fontSize = 44.sp,
                lineHeight = 48.sp,
                color = colors.lightGreen,
                maxLines = 1,
                softWrap = false,
            )
        } else {
            Text(
                surah.name.orEmpty(),
                fontFamily = AppFonts.kitab,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.lightGreen,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The Quick Access cards in a sideways-scrolling row, sharing the tallest card's height.
 * @param bleed space beside the centred column on tablets; the row scrolls into it rather
 *   than being cut off at the column's edge.
 */
@Composable
fun QuickAccessSurahRow(
    surahs: List<SurahListResponse>,
    onSelect: (SurahListResponse) -> Unit,
    horizontalInset: Dp,
    modifier: Modifier = Modifier,
    bleed: Dp = 0.dp,
) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalBleed(bleed)
            .horizontalScroll(rememberScrollState())
            .height(IntrinsicSize.Max)
            .padding(horizontal = horizontalInset + bleed),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        surahs.forEach { surah ->
            QuickAccessSurahCard(surah = surah, onClick = { onSelect(surah) }, modifier = Modifier.fillMaxHeight())
        }
    }
}
