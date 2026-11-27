package com.hasifofficial.hidayah.features.rakaat

import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** How long the controls stay after a tap. */
private const val CONTROLS_MILLIS = 8_000L

/** How far the text drifts, so the same pixels aren't lit for the whole prayer. */
private val DriftRadius = 12.dp

/** Low enough to read in a dark room without lighting it up. */
private const val FOCUS_BRIGHTNESS = 0.05f

/**
 * The screen while you pray: pure black, which leaves OLED pixels off, with only the count and
 * the tashahhud cue in dim text, the system bars hidden and the display dimmed. Tap to show the
 * controls for a few seconds. Back ends the prayer.
 */
@Composable
fun RakaatFocusDialog(viewModel: RakaatViewModel) {
    Dialog(
        onDismissRequest = viewModel::stop,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        // Dims this window only; Android puts your brightness back as soon as it closes.
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            window?.let {
                it.attributes = it.attributes.apply { screenBrightness = FOCUS_BRIGHTNESS }
                it.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowCompat.getInsetsController(it, view).apply {
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
            onDispose {
                window?.let {
                    it.attributes = it.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
                }
            }
        }
        FocusContent(viewModel)
    }
}

@Composable
private fun FocusContent(viewModel: RakaatViewModel) {
    var showsControls by remember { mutableStateOf(false) }
    var revealTick by remember { mutableIntStateOf(0) }
    val reveal: () -> Unit = {
        showsControls = true
        revealTick++
    }
    LaunchedEffect(revealTick) {
        if (revealTick == 0) return@LaunchedEffect
        delay(CONTROLS_MILLIS)
        showsControls = false
    }

    // A slow drift that moves once a minute, going round a small circle.
    var minute by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            minute++
        }
    }
    val angle = (minute % 8) * PI / 4
    val drift by animateOffsetAsState(
        Offset((cos(angle) * DriftRadius.value).toFloat(), (sin(angle) * DriftRadius.value).toFloat()),
        tween(2_000),
        label = "drift",
    )

    // The black fills the screen and takes the taps, so a tap anywhere shows the controls.
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = stringResource(R.string.rakaat_focus_hint),
                onClick = reveal,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Count(viewModel, Modifier.offset { IntOffset(drift.x.dp.roundToPx(), drift.y.dp.roundToPx()) })

        AnimatedVisibility(
            visible = showsControls,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(400)),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FocusButton("−1", stringResource(R.string.rakaat_decrement)) { viewModel.decrement(); reveal() }
                FocusButton(stringResource(R.string.rakaat_end), null) { viewModel.stop() }
                FocusButton("+1", stringResource(R.string.rakaat_increment)) { viewModel.increment(); reveal() }
            }
        }
    }
}

@Composable
private fun Count(viewModel: RakaatViewModel, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val tashahhud = stringResource(R.string.rakaat_tashahhud_prompt)
    var description = stringResource(R.string.rakaat_accessibility_progress_format, viewModel.completedRakaat, viewModel.rakaatCount)
    if (viewModel.isTashahhudPrompt) description += ". $tashahhud"
    val promptAlpha by animateFloatAsState(if (viewModel.isTashahhudPrompt) 1f else 0f, tween(300), label = "prompt")

    Column(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = description
            liveRegion = LiveRegionMode.Polite
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AnimatedContent(
            targetState = viewModel.completedRakaat,
            transitionSpec = {
                val up = targetState > initialState
                (slideInVertically(tween(400)) { if (up) it / 3 else -it / 3 } + fadeIn(tween(400))) togetherWith
                    (slideOutVertically(tween(400)) { if (up) -it / 3 else it / 3 } + fadeOut(tween(400)))
            },
            label = "count",
        ) { completed ->
            Text(
                "$completed",
                fontSize = 180.sp,
                lineHeight = 180.sp,
                fontWeight = FontWeight.ExtraLight,
                color = Color.White.copy(alpha = 0.55f),
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            )
        }
        Text(
            stringResource(R.string.rakaat_count_of_format, viewModel.rakaatCount),
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.3f),
        )
        Text(
            tashahhud,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.lightGreen.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 16.dp).alpha(promptAlpha),
        )
    }
}

@Composable
private fun FocusButton(title: String, label: String?, onClick: () -> Unit) {
    Box(
        Modifier
            .height(46.dp)
            .widthIn(min = 64.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.6f))
    }
}
