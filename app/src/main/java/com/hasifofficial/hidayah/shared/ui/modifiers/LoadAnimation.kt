package com.hasifofficial.hidayah.shared.ui.modifiers

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * True when the user turned animations off (Developer options or Accessibility "Remove
 * animations"), the Android counterpart of iOS `accessibilityReduceMotion`.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * Fades the content in while sliding it up by [offset] the first time it appears
 * (iOS `.loadAnimation(delay:offset:)`): 400ms ease-out after [delayMillis].
 * Shows the content straight away when animations are turned off.
 */
fun Modifier.loadAnimation(delayMillis: Int = 0, offset: Dp = 12.dp): Modifier = composed {
    val reduceMotion = rememberReduceMotion()
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            progress.animateTo(1f, tween(durationMillis = 400, delayMillis = delayMillis, easing = FastOutSlowInEasing))
        }
    }
    val offsetPx = with(LocalDensity.current) { offset.toPx() }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offsetPx
    }
}
