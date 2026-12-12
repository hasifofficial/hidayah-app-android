package com.hasifofficial.hidayah.features.hisnulmuslim.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnBookmarkedDua
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnChapter
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts

/** "1 du'a" or "N du'as". */
@Composable
fun hisnDuaCount(count: Int): String =
    if (count == 1) stringResource(R.string.hisn_dua_count_one) else stringResource(R.string.hisn_dua_count_format, count)

/**
 * A chapter in the Hisnul Muslim list (and in Search): its number, title, Arabic title and how
 * many du'as it holds. Titles can be long, so they wrap.
 */
@Composable
fun HisnChapterRow(chapter: HisnChapter, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    HisnRowCard(onClick = onClick, modifier = modifier) {
        HisnBadge {
            Text(
                chapter.id.toString(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.lightGreen,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(chapter.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.title)
            Text(hisnDuaCount(chapter.duas.size), fontSize = 12.sp, color = colors.textGray)
            if (chapter.arabicTitle.isNotEmpty()) {
                Text(
                    chapter.arabicTitle,
                    fontFamily = AppFonts.kitab,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = colors.lightGreen,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** A bookmarked du'a in the bookmark list: its chapter, its number in the chapter and the start of its translation. */
@Composable
fun HisnBookmarkRow(item: HisnBookmarkedDua, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    HisnRowCard(onClick = onClick, modifier = modifier) {
        HisnBadge {
            Icon(SymbolIcon.vector("bookmark.fill"), contentDescription = null, tint = colors.lightGreen, modifier = Modifier.size(17.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.chapter.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.title)
            Text(
                stringResource(R.string.hisn_bookmark_subtitle_format, item.chapter.id, item.number),
                fontSize = 12.sp,
                color = colors.textGray,
            )
            Text(
                item.dua.translation,
                fontSize = 13.sp,
                color = colors.textGray,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The grey card both rows sit in, with the 16dp side and 4dp vertical padding of the other lists. */
@Composable
private fun HisnRowCard(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(colors.backgroundGray)
            .border(1.dp, colors.textGray.copy(alpha = 0.06f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun HisnBadge(content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .background(AppColors.current.lightGreen.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
