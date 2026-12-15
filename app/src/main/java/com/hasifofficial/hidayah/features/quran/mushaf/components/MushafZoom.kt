package com.hasifofficial.hidayah.features.quran.mushaf.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import com.hasifofficial.hidayah.core.models.quran.MushafLayout
import com.hasifofficial.hidayah.features.quran.mushaf.MushafViewModel
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlin.math.roundToInt

/**
 * Watches for a two-finger pinch and reports it, leaving one-finger swipes to the pager below.
 * While two fingers are down their moves are consumed, so the pager doesn't turn mid-pinch.
 *
 * @param onPinch the pinch so far: its scale and where it began, in this element's pixels.
 * @param onPinchEnd the whole pinch, once the fingers lift.
 */
fun Modifier.mushafPinch(
    onPinch: (scale: Float, anchor: Offset) -> Unit,
    onPinchEnd: (scale: Float, anchor: Offset) -> Unit,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var pinching = false
        var scale = 1f
        var anchor = Offset.Zero
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.none { it.pressed }) break
            if (event.changes.count { it.pressed } >= 2) {
                if (!pinching) {
                    pinching = true
                    anchor = event.calculateCentroid(useCurrent = true)
                }
                scale *= event.calculateZoom()
                onPinch(scale, anchor)
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        }
        if (pinching) onPinchEnd(scale, anchor)
    }
}

/**
 * The page or spread on screen drawn [MushafViewModel.zoomScale] times larger, scrolled in both
 * directions and opened at [MushafViewModel.zoomAnchor]. It is drawn at its zoomed size, so the
 * text stays sharp. Zooming back out returns to the pager.
 *
 * @param onScroll where the view is scrolled to, in pixels, to find the point of the page under
 *   a pinch.
 */
@Composable
fun MushafZoomedPage(
    layout: MushafLayout,
    viewModel: MushafViewModel,
    isSpread: Boolean,
    onToggleBookmark: (Int) -> Unit,
    onScroll: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(if (isSpread) MushafPaper.canvas else AppColors.current.appBackground)) {
        val zoom = viewModel.zoomScale
        val zoomedSize = DpSize(maxWidth * zoom, maxHeight * zoom)
        val density = LocalDensity.current
        val viewport = with(density) { Offset(maxWidth.toPx(), maxHeight.toPx()) }
        val page = viewModel.currentPage

        // A new zoom starts afresh, scrolled to its anchor.
        key(zoom) {
            val horizontal = rememberScrollState()
            val vertical = rememberScrollState()
            LaunchedEffect(Unit) {
                val anchor = viewModel.zoomAnchor
                horizontal.scrollTo((viewport.x * (zoom - 1) * anchor.x).roundToInt())
                vertical.scrollTo((viewport.y * (zoom - 1) * anchor.y).roundToInt())
            }
            LaunchedEffect(horizontal.value, vertical.value) {
                onScroll(Offset(horizontal.value.toFloat(), vertical.value.toFloat()))
            }
            // Scrolling is physical, whatever the app's language.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .horizontalScroll(horizontal)
                        .verticalScroll(vertical),
                ) {
                    if (isSpread) {
                        // Lays the first page on the right, as the pagers do.
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            MushafSpreadView(
                                pages = layout.spreadPages(page),
                                size = zoomedSize,
                                viewModel = viewModel,
                                onToggleBookmark = onToggleBookmark,
                                modifier = Modifier.size(zoomedSize),
                            )
                        }
                    } else {
                        MushafFramedPage(
                            page = page,
                            size = zoomedSize,
                            viewModel = viewModel,
                            onToggleBookmark = onToggleBookmark,
                        )
                    }
                }
            }
        }
    }
}
