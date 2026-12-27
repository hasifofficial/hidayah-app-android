package com.hasifofficial.hidayah.shared.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.R

/**
 * The standard screen bar: the sidebar button on wide screens, optional back arrow, a title, and actions. Transparent so the
 * gradient background shows through.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    large: Boolean = false,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val nav: @Composable () -> Unit = {
        Row {
            SidebarButton()
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(SymbolIcon.vector("chevron.backward"), contentDescription = stringResource(R.string.common_back))
                }
            }
        }
    }
    val colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent)
    if (large) {
        // Bold large title; the collapsed bar uses the same text, so it stays bold too.
        LargeTopAppBar(
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold) },
            navigationIcon = nav,
            actions = actions,
            // Material's default (152dp) leaves an empty band between the icon row and the
            // title. 128dp is the icon row (64) + title line (36) + its bottom padding (28),
            // so the title sits right under the icons.
            expandedHeight = 128.dp,
            colors = colors,
            scrollBehavior = scrollBehavior,
        )
    } else {
        // Semibold collapsed title.
        CenterAlignedTopAppBar(
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) },
            navigationIcon = nav,
            actions = actions,
            colors = colors,
            scrollBehavior = scrollBehavior,
        )
    }
}

/** Opens the sidebar on wide screens that keep it hidden; nothing elsewhere. */
@Composable
fun SidebarButton() {
    val open = LocalSidebarButton.current ?: return
    IconButton(onClick = open) {
        Icon(SymbolIcon.vector("sidebar.leading"), contentDescription = stringResource(R.string.sidebar_open))
    }
}

/** The "…" button that opens Settings, used in most screen bars. */
@Composable
fun SettingsButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(SymbolIcon.vector("ellipsis"), contentDescription = stringResource(R.string.setting_header_title))
    }
}
