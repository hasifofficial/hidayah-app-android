package com.hasifofficial.hidayah.shared.ui.components

import androidx.compose.ui.graphics.Color

object LevelColor {
    val palette = listOf(
        Color(0.28f, 0.72f, 0.51f), // 1 green
        Color(0.12f, 0.64f, 0.60f), // 2 teal
        Color(0.18f, 0.56f, 0.85f), // 3 blue
        Color(0.31f, 0.42f, 0.86f), // 4 indigo
        Color(0.48f, 0.36f, 0.84f), // 5 purple
        Color(0.69f, 0.31f, 0.78f), // 6 magenta
        Color(0.85f, 0.28f, 0.49f), // 7 pink
        Color(0.91f, 0.40f, 0.24f), // 8 orange
        Color(0.88f, 0.54f, 0.12f), // 9 amber
        Color(0.72f, 0.53f, 0.04f), // 10 gold
    )

    /** The colour for `level`; levels past the palette reuse the last one. */
    fun forLevel(level: Int): Color = palette[level.coerceIn(1, palette.size) - 1]
}
