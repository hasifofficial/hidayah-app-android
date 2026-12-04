package com.hasifofficial.hidayah.features.prayertimes.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.PrayerMoment
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.prayer.PrayerTimeText
import com.hasifofficial.hidayah.shared.ui.components.PrayerCountdownText
import com.hasifofficial.hidayah.shared.ui.components.PrayerIllustration
import com.hasifofficial.hidayah.shared.ui.components.PrayerSceneBackground
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.prayerSceneChange
import com.hasifofficial.hidayah.shared.ui.components.rememberPrayerScenePhase
import com.hasifofficial.hidayah.shared.ui.components.tabularStyle

/** The next prayer, large, over its own sky. */
@Composable
fun PrayerHeroCard(schedule: PrayerSchedule, next: PrayerMoment, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // The day plays from Fajr up to the next prayer as the screen opens.
    val phase by rememberPrayerScenePhase(next.prayer, sweepsFromFajr = true)
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).semantics(mergeDescendants = true) { }) {
        PrayerSceneBackground(phase, Modifier.matchParentSize())
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        stringResource(R.string.prayer_next_label),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                    // Fades to the next prayer as the scene moves on.
                    Crossfade(next, animationSpec = prayerSceneChange()) { moment ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(moment.prayer.nameRes), fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(
                                PrayerTimeText.time(context, moment.date, schedule.zone),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                style = tabularStyle(),
                            )
                        }
                    }
                    PrayerCountdownText(
                        next.date,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .background(Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                PrayerIllustration(phase, 128.dp)
            }

            // Across the card, since a zone can name many districts.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    SymbolIcon.vector("location.fill"),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(top = 2.dp).size(12.dp),
                )
                Text(
                    schedule.locationName,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}
