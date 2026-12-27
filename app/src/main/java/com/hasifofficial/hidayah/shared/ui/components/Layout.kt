package com.hasifofficial.hidayah.shared.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.app.navigation.AppRoute
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** Window width classes, provided by `RootScreen`. */
enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

val LocalWidthClass = staticCompositionLocalOf { WidthClass.COMPACT }

/** True on tablets and unfolded foldables. */
val isWideLayout: Boolean
    @Composable get() = LocalWidthClass.current != WidthClass.COMPACT

/** Opens the sidebar on wide screens that keep it hidden; null where there is no sidebar or it is always open. */
val LocalSidebarButton = staticCompositionLocalOf<(() -> Unit)?> { null }

/** True in a list beside what is open from it, and in a column of Home, where rows have less room than on a phone. */
val LocalIsNarrowPane = staticCompositionLocalOf { false }

/** What is open beside a list, so the list can mark its row. Null when the list has the screen to itself. */
val LocalOpenReading = compositionLocalOf<AppRoute?> { null }

/** The narrowest content that splits into two columns: an unfolded foldable or a tablet. */
val MinWidthForTwoColumns = 640.dp

/** The widest a two-column page grows on a large tablet. */
val TwoColumnMaxWidth = 1200.dp

/** Outlines a list row (16dp side and 4dp vertical padding of its own) while it is open beside the list. */
@Composable
fun Modifier.openRow(isOpen: Boolean): Modifier {
    if (!isOpen) return this
    val color = AppColors.current.lightGreen
    return this
        .semantics { selected = true }
        .drawWithContent {
            drawContent()
            inset(horizontal = 16.dp.toPx(), vertical = 4.dp.toPx()) {
                val radius = CornerRadius(16.dp.toPx())
                drawRoundRect(color.copy(alpha = 0.10f), cornerRadius = radius)
                drawRoundRect(color, cornerRadius = radius, style = Stroke(1.5.dp.toPx()))
            }
        }
}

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
