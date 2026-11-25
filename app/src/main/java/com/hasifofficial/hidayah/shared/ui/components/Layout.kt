package com.hasifofficial.hidayah.shared.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
