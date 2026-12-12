package com.hasifofficial.hidayah.features.hisnulmuslim.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnDua
import com.hasifofficial.hidayah.shared.ui.reader.NumberSealBadge
import com.hasifofficial.hidayah.shared.ui.reader.ReaderCircleButton
import com.hasifofficial.hidayah.shared.ui.reader.ReaderRowDivider
import com.hasifofficial.hidayah.shared.ui.reader.ReaderTextBlock
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts

/** One du'a of a Hisnul Muslim chapter: the Arabic, its translation and the narration it comes from. */
@Composable
fun HisnDuaRow(
    dua: HisnDua,
    /** The du'a's position in its chapter, starting at 1. */
    number: Int,
    arabicFontSize: Float,
    showTranslation: Boolean,
    shareText: String,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val context = LocalContext.current

    Column(modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberSealBadge(number = number)
            Spacer(Modifier.weight(1f))
            ReaderCircleButton(
                icon = "square.and.arrow.up",
                isActive = false,
                contentDescription = stringResource(R.string.hisn_share_accessibility, number),
                onClick = { share(context, shareText) },
            )
            ReaderCircleButton(
                icon = if (isBookmarked) "bookmark.fill" else "bookmark",
                isActive = isBookmarked,
                contentDescription = stringResource(
                    if (isBookmarked) R.string.hisn_remove_bookmark_accessibility else R.string.hisn_bookmark_accessibility,
                    number,
                ),
                onClick = onToggleBookmark,
            )
        }

        ReaderTextBlock(
            arabic = dua.arabic,
            arabicFontSize = arabicFontSize,
            translation = if (showTranslation) dua.translation else null,
            numberFontFamily = AppFonts.uthmanicDouri,
        )

        if (dua.reference.isNotEmpty()) {
            val description = stringResource(R.string.hisn_reference_accessibility, dua.reference)
            Text(
                dua.reference,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = colors.textGray,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                    .semantics { contentDescription = description },
            )
        }

        ReaderRowDivider()
    }
}

private fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, null))
}
