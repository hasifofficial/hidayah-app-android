package com.hasifofficial.hidayah.shared.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** The app's soft green gradient, drawn behind screens. */
@Composable
fun AppGradientBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit = {}) {
    val c = AppColors.current
    Box(modifier.fillMaxSize().background(c.appBackground)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.linearGradient(
                    colors = listOf(
                        c.lightGreen.copy(alpha = 0.18f),
                        c.lightGreen.copy(alpha = 0.06f),
                        c.appBackground,
                        c.backgroundGray.copy(alpha = 0.7f),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
            val radius = 200.dp.toPx()
            drawCircle(
                Brush.radialGradient(
                    listOf(c.lightGreen.copy(alpha = 0.13f), c.lightGreen.copy(alpha = 0f)),
                    center = Offset(size.width / 2, size.height / 2 - 120.dp.toPx()),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(size.width / 2, size.height / 2 - 120.dp.toPx()),
            )
        }
        content()
    }
}
