package com.hasifofficial.hidayah.shared.ui.components

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.prayer.PrayerTimeText
import com.hasifofficial.hidayah.shared.ui.modifiers.rememberReduceMotion
import kotlinx.coroutines.delay
import java.time.Instant
import kotlin.math.min

/** The scene drawn for this time of day, as a picture, for the widget and still icons in settings. */
@get:DrawableRes
val Prayer.illustration: Int
    get() = when (this) {
        Prayer.FAJR -> R.drawable.illustration_prayer_fajr
        Prayer.SUNRISE -> R.drawable.illustration_prayer_sunrise
        Prayer.ISRAK -> R.drawable.illustration_prayer_israk
        Prayer.DHUHA -> R.drawable.illustration_prayer_dhuha
        Prayer.DHUHR -> R.drawable.illustration_prayer_dhuhr
        Prayer.ASR -> R.drawable.illustration_prayer_asr
        Prayer.MAGHRIB -> R.drawable.illustration_prayer_maghrib
        Prayer.ISHA -> R.drawable.illustration_prayer_isha
    }

/**
 * The sky behind a prayer's card, matching its illustration and dark enough for white text. The
 * widget's `widget_prayer_sky_*` drawables have the same colours, and [PrayerSceneStyle] blends
 * between them as the scene moves on.
 */
val Prayer.skyColors: List<Color>
    get() = when (this) {
        Prayer.FAJR -> listOf(Color(0xFF1E2A6B), Color(0xFF6A5BA8))
        Prayer.SUNRISE -> listOf(Color(0xFF9A4A16), Color(0xFFBF6A26))
        Prayer.ISRAK -> listOf(Color(0xFF8A5312), Color(0xFFA8742A))
        Prayer.DHUHA -> listOf(Color(0xFF176580), Color(0xFF2A86A0))
        Prayer.DHUHR -> listOf(Color(0xFF0F5DA6), Color(0xFF1A7CC8))
        Prayer.ASR -> listOf(Color(0xFF6E4710), Color(0xFFA86D1C))
        Prayer.MAGHRIB -> listOf(Color(0xFF4A2163), Color(0xFFB53C72))
        Prayer.ISHA -> listOf(Color(0xFF0B1238), Color(0xFF2A3F85))
    }

/** How one prayer's scene moves on to the next: long enough to watch the sun travel. */
fun <T> prayerSceneChange(): FiniteAnimationSpec<T> = tween(durationMillis = 2_000, easing = FastOutSlowInEasing)

/**
 * The day played from Fajr up to the next prayer when a screen opens: longer the further it goes,
 * and after a moment so the screen has settled first.
 */
private fun prayerSceneSweep(steps: Float): AnimationSpec<Float> =
    tween(durationMillis = (min(1f + steps * 0.3f, 3f) * 1_000).toInt(), delayMillis = 300, easing = FastOutSlowInEasing)

/**
 * The scene phase for [prayer]. When the prayer changes, the phase moves forward through the day
 * instead of jumping, so the sun, moon and sky travel to their new places.
 *
 * With [sweepsFromFajr], it first plays the day from Fajr up to [prayer], once per visit: coming
 * back from a screen pushed on top doesn't replay it. Animations turned off skip straight there.
 */
@Composable
fun rememberPrayerScenePhase(prayer: Prayer, sweepsFromFajr: Boolean = false): State<Float> {
    val reduceMotion = rememberReduceMotion()
    var hasSwept by rememberSaveable { mutableStateOf(false) }
    val start = if (sweepsFromFajr && !hasSwept && !reduceMotion) Prayer.FAJR.scenePhase else prayer.scenePhase
    val phase = remember { Animatable(start) }
    // Where the phase is heading, so a change mid-animation carries on from there.
    var target by remember { mutableFloatStateOf(start) }
    LaunchedEffect(prayer) {
        val sweeping = sweepsFromFajr && !hasSwept
        hasSwept = true
        val from = target
        target = scenePhaseAfter(from, prayer)
        when {
            target == phase.value -> Unit
            reduceMotion -> phase.snapTo(target)
            sweeping -> phase.animateTo(target, prayerSceneSweep(target - from))
            else -> phase.animateTo(target, prayerSceneChange())
        }
    }
    return phase.asState()
}

/** The next prayer's scene, drawn at [phase]; see [rememberPrayerScenePhase]. */
@Composable
fun PrayerIllustration(phase: Float, size: Dp, modifier: Modifier = Modifier) {
    PrayerSceneArt(phase, modifier.size(size))
}

/**
 * The prayer's scene at [phase], blurred into its sky, with a shade toward the text so white stays
 * readable over a bright sun. Blurring needs Android 12; before it the sky shows alone.
 *
 * @param trailingShade how dark the trailing edge is; darker when text reaches it.
 */
@Composable
fun PrayerSceneBackground(phase: Float, modifier: Modifier = Modifier, trailingShade: Float = 0.2f) {
    val card = PrayerSceneStyle.at(phase).card
    Box(modifier.clipToBounds().background(Brush.linearGradient(card))) {
        if (Build.VERSION.SDK_INT >= 31) {
            PrayerSceneArt(
                phase,
                Modifier.fillMaxSize().scale(1.35f).blur(22.dp).alpha(0.75f),
                fill = true,
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Black.copy(alpha = trailingShade))),
            ),
        )
    }
}

/** The time now, ticking as each [periodMillis] of the clock begins while the screen shows. */
@Composable
fun rememberNow(periodMillis: Long): State<Instant> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(Instant.now(), lifecycle, periodMillis) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = Instant.now()
                delay(periodMillis - System.currentTimeMillis() % periodMillis)
            }
        }
    }
}

/** A clock counting down to [date], every second. TalkBack reads it in hours and minutes instead. */
@Composable
fun PrayerCountdownText(date: Instant, fontSize: TextUnit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val now by rememberNow(1_000)
    val spoken = PrayerTimeText.countdown(context, now, date)
    Text(
        PrayerTimeText.clock(now, date),
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        style = tabularStyle(),
        maxLines = 1,
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
    )
}

/** The current text style with digits of one width, so times don't shift as they change. */
@Composable
fun tabularStyle(): TextStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
