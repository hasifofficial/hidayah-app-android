package com.hasifofficial.hidayah.shared.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Window width classes, provided by `RootScreen`. */
enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

val LocalWidthClass = staticCompositionLocalOf { WidthClass.COMPACT }

/** True on tablets and unfolded foldables. */
val isWideLayout: Boolean
    @Composable get() = LocalWidthClass.current != WidthClass.COMPACT

/** Keeps reading-width content from stretching across a tablet screen. */
@Composable
fun ContentWidth(maxWidth: Dp = 760.dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = maxWidth).fillMaxWidth(), content = content)
    }
}

/** Readable width of the centred single column used by lists and Home on tablets. */
val ContentMaxWidth = 760.dp

/** Space on each side of a [ContentMaxWidth] column inside [availableWidth]; zero on phones. */
fun columnSideSpace(availableWidth: Dp): Dp = ((availableWidth - ContentMaxWidth) / 2).coerceAtLeast(0.dp)

/**
 * Widens a sideways-scrolling row by [bleed] on each side, so on tablets it runs past the
 * centred column to the screen edges instead of being cut off at the column. Pad the row's
 * content by [bleed] too so its first item still lines up with the column. The parent must
 * not clip (a plain Column, or a lazy list whose content padding provides the space).
 */
fun Modifier.horizontalBleed(bleed: Dp): Modifier = layout { measurable, constraints ->
    val extra = bleed.roundToPx()
    if (extra <= 0 || !constraints.hasBoundedWidth) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val width = constraints.maxWidth + extra * 2
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}
