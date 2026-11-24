package com.hasifofficial.hidayah.features.mathurat.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.mathurat.MathuratEntry
import com.hasifofficial.hidayah.features.mathurat.displayTitle
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.reader.NumberSealBadge
import com.hasifofficial.hidayah.shared.ui.reader.ReaderCircleButton
import com.hasifofficial.hidayah.shared.ui.reader.ReaderRowDivider
import com.hasifofficial.hidayah.shared.ui.reader.ReaderTextBlock
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts

/** One dhikr, du'a or Quran passage, laid out like an ayah in the Quran reader (iOS `MathuratEntryRow`). */
@Composable
fun MathuratEntryRow(
    entry: MathuratEntry,
    /** The entry's position in the current session, starting at 1. */
    number: Int,
    count: Int,
    arabicFontSize: Float,
    showTranslation: Boolean,
    shareText: String,
    onCount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val context = LocalContext.current
    val name = entry.displayTitle(context, number)

    Column(modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberSealBadge(number = number)

            // The title takes all the width up to the buttons (and wraps if it must), like iOS.
            // It used to share that width with a spacer, which cut it to half and truncated it.
            if (entry.title != null) {
                Text(
                    entry.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.title,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }

            val shareDescription = stringResource(R.string.mathurat_share_accessibility, name)
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.backgroundGray)
                    .clickable(role = Role.Button) { share(context, shareText) }
                    .semantics { contentDescription = shareDescription },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    SymbolIcon.vector("square.and.arrow.up"),
                    contentDescription = null,
                    tint = colors.lightGreen,
                    modifier = Modifier.size(17.dp),
                )
            }

            val countDescription = stringResource(R.string.mathurat_count_accessibility, name)
            val countState = stringResource(R.string.mathurat_repeat_format, count, entry.repeatCount)
            ReaderCircleButton(
                isActive = false,
                contentDescription = countDescription,
                onClick = onCount,
                modifier = Modifier.semantics { stateDescription = countState },
            ) {
                Box(Modifier.height(40.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "$count / ${entry.repeatCount}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }

        ReaderTextBlock(
            arabic = entry.arabic,
            arabicFontSize = arabicFontSize,
            translation = if (showTranslation) entry.translation else null,
            numberFontFamily = AppFonts.uthmanicDouri,
        )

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
