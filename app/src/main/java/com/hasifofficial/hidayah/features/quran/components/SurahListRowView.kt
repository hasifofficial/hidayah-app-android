package com.hasifofficial.hidayah.features.quran.components

import com.hasifofficial.hidayah.shared.ui.components.LocalIsNarrowPane
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts

/**
 * A surah row card: a number badge (or an illustration), the English
 * name and a subtitle, and the calligraphic Arabic name on the trailing side.
 *
 * The row carries its own outer padding (16dp sides, 4dp vertical), so rows can be
 * stacked directly in a `LazyColumn` or a grid.
 *
 * @param arabicTitle the Arabic name, read by TalkBack, and drawn in Kitab when there is no
 *   [surahNumber] to draw it with the surah-name font.
 * @param badgeIllustration an illustration in place of the badge tile, such as a bookmark.
 * @param onClick makes the whole card a button.
 */
@Composable
fun SurahListRowView(
    title: String,
    subtitle: String,
    arabicTitle: String,
    modifier: Modifier = Modifier,
    surahNumber: Int? = null,
    badgeText: String? = null,
    @DrawableRes badgeIllustration: Int? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(colors.backgroundGray)
            .border(1.dp, colors.textGray.copy(alpha = 0.06f), shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (badgeIllustration != null) {
            IllustrationImage(badgeIllustration, size = 40.dp)
        } else if (badgeText != null) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(colors.lightGreen.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(badgeText, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.lightGreen, maxLines = 1)
            }
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, fontSize = 12.sp, color = colors.textGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        val ligature = surahNumber?.let(AppFonts::surahNameLigature)
        if (ligature != null) {
            // In a narrow list the calligraphy gives way to the name.
            val size = if (LocalIsNarrowPane.current) 28.sp else 50.sp
            Text(
                ligature,
                fontFamily = AppFonts.surahName,
                fontSize = size,
                lineHeight = 50.sp,
                color = colors.lightGreen,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.semantics { contentDescription = arabicTitle },
            )
        } else {
            Text(
                arabicTitle,
                fontFamily = AppFonts.kitab,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.lightGreen,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp),
            )
        }
    }
}

/** "Makkiyah • 7 verses" for a surah, as the Quran list and Search show under its name. */
@Composable
fun surahListSubtitle(surah: SurahListResponse): String {
    val origin = if (surah.revelationType?.lowercase() == "meccan") {
        stringResource(R.string.quran_revelation_makkan)
    } else {
        stringResource(R.string.quran_revelation_madani)
    }
    return stringResource(R.string.surah_list_subtitle, origin, (surah.numberOfAyahs ?: 0).toString())
}

/** [SurahListRowView] for a surah from the list API, numbered with its badge. */
@Composable
fun SurahListRowView(
    surah: SurahListResponse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fallbackNumber: Int? = null,
) {
    val number = surah.number ?: fallbackNumber
    SurahListRowView(
        title = surah.englishName.orEmpty(),
        subtitle = surahListSubtitle(surah),
        arabicTitle = surah.name.orEmpty(),
        surahNumber = number,
        badgeText = number?.toString(),
        onClick = onClick,
        modifier = modifier,
    )
}
