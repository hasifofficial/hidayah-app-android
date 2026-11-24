package com.hasifofficial.hidayah.shared.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The round 40dp action button on a reader row: green on grey, or white on green while
 * [isActive] (iOS `ReaderCircleButton(icon:isActive:accessibilityLabel:action:)`).
 *
 * @param icon an SF Symbol name, resolved through [SymbolIcon].
 */
@Composable
fun ReaderCircleButton(
    icon: String,
    isActive: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReaderCircleButton(isActive = isActive, contentDescription = contentDescription, onClick = onClick, modifier = modifier) {
        ReaderCircleIcon(icon)
    }
}

/**
 * A [ReaderCircleButton] with custom content (for example a progress ring while audio loads).
 * The content is tinted through [LocalContentColor] and is at least 40dp, in a capsule.
 */
@Composable
fun ReaderCircleButton(
    isActive: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = AppColors.current
    Box(
        modifier
            .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
            .clip(CircleShape)
            .background(if (isActive) colors.lightGreen else colors.backgroundGray)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides if (isActive) Color.White else colors.lightGreen) {
            content()
        }
    }
}

/** The 40dp icon used inside a [ReaderCircleButton]. */
@Composable
fun ReaderCircleIcon(systemName: String, modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp), contentAlignment = Alignment.Center) {
        Icon(SymbolIcon.vector(systemName), contentDescription = null, modifier = Modifier.size(17.dp))
    }
}
