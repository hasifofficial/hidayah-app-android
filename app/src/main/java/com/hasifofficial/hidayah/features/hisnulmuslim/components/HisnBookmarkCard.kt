package com.hasifofficial.hidayah.features.hisnulmuslim.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnBookmarkedDua
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts

/** A compact card for a bookmarked du'a in Home's bookmark row, the same size and look as the surah bookmark cards. */
@Composable
fun HisnBookmarkCard(item: HisnBookmarkedDua, onClick: () -> Unit, modifier: Modifier = Modifier, width: Dp = 142.dp) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(18.dp)
    val detail = stringResource(R.string.hisn_bookmark_card_detail, item.number)
    val label = listOf(item.chapter.title, detail, item.chapter.arabicTitle).filter { it.isNotEmpty() }.joinToString(", ")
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
            .width(width),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(28.dp).background(colors.lightGreen.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("${item.chapter.id}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.lightGreen)
            }
            Spacer(Modifier.weight(1f))
            IllustrationImage(Illustration.bookmark, size = 28.dp)
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                item.chapter.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(detail, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textGray, maxLines = 1)
        }

        Spacer(Modifier.weight(1f))

        Text(
            item.chapter.arabicTitle,
            fontFamily = AppFonts.kitab,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = colors.lightGreen,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
