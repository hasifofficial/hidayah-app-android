package com.hasifofficial.hidayah.features.tracker.components

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * A row being dragged up or down its column: the order so far, and how far to draw the row
 * from its place in it. Rows can differ in height. Lengths are in pixels.
 */
internal data class ReorderDrag(
    val id: String,
    val order: List<String>,
    private val heights: Map<String, Int>,
    private val spacing: Float,
    private val startTop: Float = top(id, order, heights, spacing),
    private val translation: Float = 0f,
) {
    val offset: Float get() = startTop + translation - top(id, order, heights, spacing)

    /** Follows the finger. The row trades places with a neighbour once it covers half of it. */
    fun movedBy(amount: Float): ReorderDrag {
        val moved = translation + amount
        val wantedTop = startTop + moved
        val wantedBottom = wantedTop + (heights[id] ?: 0)
        val ids = order.toMutableList()
        var index = ids.indexOf(id)
        fun middle(other: String) = top(other, ids, heights, spacing) + (heights[other] ?: 0) / 2f

        while (index < ids.lastIndex && wantedBottom > middle(ids[index + 1])) {
            ids.add(index + 1, ids.removeAt(index))
            index += 1
        }
        while (index > 0 && wantedTop < middle(ids[index - 1])) {
            ids.add(index - 1, ids.removeAt(index))
            index -= 1
        }
        return copy(order = ids, translation = moved)
    }

    private companion object {
        fun top(id: String, order: List<String>, heights: Map<String, Int>, spacing: Float): Float =
            order.takeWhile { it != id }.fold(0f) { top, other -> top + (heights[other] ?: 0) + spacing }
    }
}

/** What a row in a [ReorderColumn] needs to be draggable. */
class ReorderRowScope internal constructor(
    val isDragging: Boolean,
    /** Move up / Move down, for the row's semantics: TalkBack users can't drag. */
    val actions: List<CustomAccessibilityAction>,
    private val dragModifier: Modifier,
) {
    /** The grip that drags the row. Hidden from TalkBack, which has [actions]. */
    @Composable
    fun Handle(modifier: Modifier = Modifier) {
        Box(modifier.size(48.dp, 36.dp).then(dragModifier).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
            Icon(SymbolIcon.vector("line.3.horizontal"), contentDescription = null, tint = AppColors.current.textGray)
        }
    }
}

/**
 * A column whose rows can be dragged into order by their [ReorderRowScope.Handle]. [onMove] is
 * called once, when the finger lifts, with positions in [items].
 */
@Composable
fun <T> ReorderColumn(
    items: List<T>,
    id: (T) -> String,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    row: @Composable ReorderRowScope.(T) -> Unit,
) {
    val view = LocalView.current
    val spacingPx = with(LocalDensity.current) { spacing.roundToPx().toFloat() }
    val moveUp = stringResource(R.string.home_shortcuts_move_up)
    val moveDown = stringResource(R.string.home_shortcuts_move_down)
    val heights = remember { mutableMapOf<String, Int>() }
    var drag by remember { mutableStateOf<ReorderDrag?>(null) }

    // The gesture outlives recompositions, so it reads these through state.
    val ids by rememberUpdatedState(items.map(id))
    val currentOnMove by rememberUpdatedState(onMove)

    fun finish(rowId: String) {
        val ended = drag?.takeIf { it.id == rowId } ?: return
        drag = null
        val from = ids.indexOf(rowId)
        val to = ended.order.indexOf(rowId)
        if (from >= 0 && to in ids.indices && from != to) currentOnMove(from, to)
    }

    val shown = drag?.order?.let { order ->
        val ranks = order.withIndex().associate { it.value to it.index }
        items.sortedBy { ranks[id(it)] ?: Int.MAX_VALUE }
    } ?: items

    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        shown.forEachIndexed { index, item ->
            val rowId = id(item)
            key(rowId) {
                val isDragging = drag?.id == rowId
                val scope = ReorderRowScope(
                    isDragging = isDragging,
                    actions = buildList {
                        if (index > 0) add(CustomAccessibilityAction(moveUp) { currentOnMove(index, index - 1); true })
                        if (index < shown.lastIndex) {
                            add(CustomAccessibilityAction(moveDown) { currentOnMove(index, index + 1); true })
                        }
                    },
                    dragModifier = Modifier.pointerInput(rowId) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                // A second finger on another handle does not take over.
                                if (drag == null) {
                                    drag = ReorderDrag(rowId, ids, heights.toMap(), spacingPx)
                                    AppHaptics.selection(view)
                                }
                            },
                            onDragEnd = { finish(rowId) },
                            onDragCancel = { finish(rowId) },
                        ) { change, amount ->
                            change.consume()
                            val current = drag?.takeIf { it.id == rowId } ?: return@detectVerticalDragGestures
                            val moved = current.movedBy(amount)
                            if (moved.order != current.order) AppHaptics.selection(view)
                            drag = moved
                        }
                    },
                )
                Box(
                    Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer { translationY = drag?.takeIf { it.id == rowId }?.offset ?: 0f }
                        .onSizeChanged { heights[rowId] = it.height },
                ) {
                    scope.row(item)
                }
            }
        }
    }
}
