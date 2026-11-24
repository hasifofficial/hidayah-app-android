package com.hasifofficial.hidayah.features.tracker.levels

import androidx.compose.ui.graphics.Color
import com.hasifofficial.hidayah.core.models.tracker.TrackerLevel
import com.hasifofficial.hidayah.shared.ui.components.LevelColor

/** This level's colour (iOS `TrackerLevel.color`); levels past the palette reuse the last one. */
val TrackerLevel.color: Color get() = LevelColor.forLevel(number)
