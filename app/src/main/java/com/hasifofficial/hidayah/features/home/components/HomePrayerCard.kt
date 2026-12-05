package com.hasifofficial.hidayah.features.home.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.models.prayer.PrayerDay
import com.hasifofficial.hidayah.core.models.prayer.PrayerMoment
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.prayer.PrayerTimeText
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.PrayerCountdownText
import com.hasifofficial.hidayah.shared.ui.components.PrayerIllustration
import com.hasifofficial.hidayah.shared.ui.components.PrayerSceneArt
import com.hasifofficial.hidayah.shared.ui.components.PrayerSceneBackground
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.prayerSceneChange
import com.hasifofficial.hidayah.shared.ui.components.rememberNow
import com.hasifofficial.hidayah.shared.ui.components.rememberPrayerScenePhase
import com.hasifofficial.hidayah.shared.ui.components.tabularStyle
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The next prayer and today's five times, on Home above the tracker card. Until a place is set up
 * it offers to.
 *
 * @param schedule null while there is nothing to show.
 */
@Composable
fun HomePrayerCard(
    schedule: PrayerSchedule?,
    hasPlace: Boolean,
    isRefreshing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val now by rememberNow(60_000)
    val day = schedule?.day(now)
    val next = schedule?.next(now)
    Box(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { },
    ) {
        if (schedule != null && day != null && next != null) {
            val phase by rememberPrayerScenePhase(next.prayer)
            PrayerSceneBackground(phase, Modifier.matchParentSize(), trailingShade = 0.4f)
            Times(schedule, day, next, phase)
        } else {
            val prompt = when {
                !hasPlace -> R.string.home_prayer_setup
                isRefreshing -> R.string.home_prayer_loading
                else -> R.string.home_prayer_unavailable
            }
            Prompt(stringResource(prompt))
        }
    }
}

@Composable
private fun Times(schedule: PrayerSchedule, day: PrayerDay, next: PrayerMoment, phase: Float) {
    val context = LocalContext.current
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            PrayerIllustration(phase, 64.dp)
            // Takes exactly the room between the illustration and the arrow, so long names can't push the card wider.
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(R.string.prayer_next_label),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.8f),
                )
                // Fades to the next prayer as the scene moves on.
                Crossfade(next, animationSpec = prayerSceneChange()) { moment ->
                    ShrinkingText(
                        "${stringResource(moment.prayer.nameRes)} · ${PrayerTimeText.time(context, moment.date, schedule.zone)}",
                        size = 19.sp,
                    )
                }
                PrayerCountdownText(next.date, fontSize = 14.sp)
                Text(
                    schedule.locationName,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                SymbolIcon.vector("chevron.right"),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(14.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Prayer.obligatory.forEach { prayer ->
                val time = day.time(prayer)
                // After Isha the next Fajr is tomorrow's, so none of today's is.
                val isNext = next == PrayerMoment(prayer, time)
                // The highlight moves on with the scene.
                val highlight by animateFloatAsState(if (isNext) 1f else 0f, prayerSceneChange(), label = "highlight")
                Column(
                    Modifier
                        .weight(1f)
                        .background(Color.White.copy(alpha = lerp(0.08f, 0.22f, highlight)), RoundedCornerShape(12.dp))
                        .padding(horizontal = 2.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ShrinkingText(
                        stringResource(prayer.nameRes),
                        size = 11.sp,
                        weight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = lerp(0.8f, 1f, highlight)),
                    )
                    PrayerSceneArt(prayer, Modifier.size(30.dp))
                    ShrinkingText(PrayerTimeText.compactTime(context, time, schedule.zone), size = 12.sp)
                }
            }
        }
    }
}

/** One line that shrinks to fit its width. */
@Composable
private fun ShrinkingText(text: String, size: TextUnit, weight: FontWeight = FontWeight.Bold, color: Color = Color.White) {
    BasicText(
        text,
        style = tabularStyle().merge(TextStyle(color = color, fontSize = size, fontWeight = weight)),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = size * 0.7f, maxFontSize = size, stepSize = 0.5.sp),
    )
}

@Composable
private fun Prompt(text: String) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.backgroundGray)
            .border(1.dp, colors.lightGreen.copy(alpha = 0.08f), shape)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IllustrationImage(AppFeature.PRAYER.illustration, 58.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.prayer_header_title), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.title)
            Text(text, fontSize = 13.sp, color = colors.title.copy(alpha = 0.8f))
        }
        Icon(SymbolIcon.vector("chevron.right"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(14.dp))
    }
}
