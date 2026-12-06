package com.hasifofficial.hidayah.features.haid.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** The Haid & Nifas colours, light and dark. Same values as the iOS `HaidPalette.swift`. */
object HaidPalette {
    val rose: Color
        @Composable
        get() = if (AppColors.current.isDark) Color(0.93f, 0.55f, 0.67f) else Color(0.78f, 0.31f, 0.46f)

    /** Nifas days: a paler rose so the two kinds read apart. */
    val nifas: Color
        @Composable
        get() = if (AppColors.current.isDark) Color(0.72f, 0.42f, 0.53f) else Color(0.93f, 0.62f, 0.72f)

    val roseText: Color
        @Composable
        get() = if (AppColors.current.isDark) Color(0.98f, 0.85f, 0.89f) else Color(0.45f, 0.14f, 0.24f)

    val cardFill: Color
        @Composable
        get() = rose.copy(alpha = 0.12f)

    /** Ghusl uses the app's theme green, so it reads as purity rather than as part of the rose haid tones. */
    val ghuslGreen: Color
        @Composable
        get() = AppColors.current.lightGreen

    @Composable
    fun color(kind: BleedingKind): Color = if (kind == BleedingKind.NIFAS) nifas else rose
}
