package com.hasifofficial.hidayah.shared.ui.modifiers

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Material's date picker is laid out at this fixed width; narrower and its last column is cut off. */
val DATE_PICKER_WIDTH = 360.dp

/**
 * Lays the content out at [width] and, when there's less room (small phones, larger display size),
 * scales it down to fit instead of clipping it. Touches follow the scaled layer.
 */
fun Modifier.scaleToFitWidth(width: Dp): Modifier = layout { measurable, constraints ->
    val naturalWidth = width.roundToPx()
    if (!constraints.hasBoundedWidth || constraints.maxWidth >= naturalWidth) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val scale = constraints.maxWidth.toFloat() / naturalWidth
    val placeable = measurable.measure(
        constraints.copy(minWidth = naturalWidth, maxWidth = naturalWidth, minHeight = 0, maxHeight = Constraints.Infinity),
    )
    layout(constraints.maxWidth, (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}
