package com.hasifofficial.hidayah.features.prayertimes.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.illustration
import com.hasifofficial.hidayah.shared.ui.components.tabularStyle
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * One time of the day, with the switch for its azan notification.
 *
 * @param onToggleNotification null for sunrise, which doesn't notify.
 */
@Composable
fun PrayerTimeRow(
    prayer: Prayer,
    time: String,
    isCurrent: Boolean,
    notifies: Boolean,
    onToggleNotification: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isCurrent) colors.lightGreen.copy(alpha = 0.14f) else colors.backgroundGray)
            .border(1.dp, colors.lightGreen.copy(alpha = if (isCurrent) 0.5f else 0.08f), shape)
            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).semantics(mergeDescendants = true) { },
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IllustrationImage(prayer.illustration, 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(prayer.nameRes), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.title)
                if (isCurrent) {
                    Text(
                        stringResource(R.string.prayer_now_label),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.lightGreen,
                    )
                }
            }
            Text(time, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.title, style = tabularStyle())
        }

        if (onToggleNotification != null) {
            IconToggleButton(checked = notifies, onCheckedChange = { onToggleNotification() }) {
                Icon(
                    SymbolIcon.vector(if (notifies) "bell.fill" else "bell.slash"),
                    contentDescription = stringResource(R.string.prayer_bell_accessibility, stringResource(prayer.nameRes)),
                    tint = if (notifies) colors.lightGreen else colors.textGray,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
    }
}
