package com.hasifofficial.hidayah.features.quran.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.features.quran.list.LastReadSurah
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** Where the reader last stopped, with a button back to it. Shown at the top of the Quran list. */
@Composable
fun ContinueReadingCard(lastRead: LastReadSurah, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(20.dp)
    val title = stringResource(R.string.quran_last_read_title)
    val name = lastRead.surah.englishName.orEmpty()
    val ayah = lastRead.position.numberInSurah
    val detail = stringResource(R.string.quran_last_read_ayah_format, ayah, lastRead.surah.numberOfAyahs ?: ayah)
    val hint = stringResource(R.string.quran_last_read_hint)

    Row(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(colors.lightGreen.copy(alpha = 0.18f), colors.backgroundGray)))
            .border(1.dp, colors.lightGreen.copy(alpha = 0.18f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = listOf(title, name, detail).joinToString(", ")
                role = Role.Button
                onClick(hint) { onClick(); true }
            }
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IllustrationImage(Illustration.quran, size = 48.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.lightGreen)
            Text(
                name,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(detail, fontSize = 12.sp, color = colors.textGray, maxLines = 1)
        }
        Row(
            Modifier
                .height(34.dp)
                .background(colors.lightGreen, CircleShape)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.quran_last_read_continue), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Icon(SymbolIcon.vector("arrow.right"), contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}
