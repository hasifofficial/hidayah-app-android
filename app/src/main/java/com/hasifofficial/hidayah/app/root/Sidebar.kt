package com.hasifofficial.hidayah.app.root

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.navigation.AppTab
import com.hasifofficial.hidayah.app.navigation.SidebarItem
import com.hasifofficial.hidayah.app.navigation.SidebarSection
import com.hasifofficial.hidayah.core.featureflags.LocalFeatureAvailability
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

private val SidebarWidth = 280.dp

/** The sidebar kept open beside the screen, where there is room for both. */
@Composable
fun PermanentSidebar(selection: SidebarItem?, onSelect: (SidebarItem) -> Unit, onOpenSettings: () -> Unit) {
    PermanentDrawerSheet(Modifier.width(SidebarWidth), drawerContainerColor = AppColors.current.backgroundGray) {
        SidebarContent(selection, onSelect, onOpenSettings)
    }
}

/** The sidebar slid over the screen from its menu button. */
@Composable
fun ModalSidebar(
    drawerState: DrawerState,
    selection: SidebarItem?,
    onSelect: (SidebarItem) -> Unit,
    onOpenSettings: () -> Unit,
) {
    ModalDrawerSheet(
        drawerState = drawerState,
        modifier = Modifier.width(SidebarWidth),
        drawerContainerColor = AppColors.current.sheetBackground,
    ) {
        SidebarContent(selection, onSelect, onOpenSettings)
    }
}

/** Home, Search and every feature that is on, grouped, with Settings at the end. */
@Composable
private fun ColumnScope.SidebarContent(
    selection: SidebarItem?,
    onSelect: (SidebarItem) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val availability = LocalFeatureAvailability.current
    Column(
        Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        HidayahLogo(Modifier.padding(start = 8.dp, bottom = 8.dp))

        TabRow(AppTab.HOME, isSelected = selection == SidebarItem.Home) { onSelect(SidebarItem.Home) }
        if (availability.isVisible(AppTab.SEARCH)) {
            TabRow(AppTab.SEARCH, isSelected = selection == SidebarItem.Search) { onSelect(SidebarItem.Search) }
        }

        SidebarSection.entries.forEach { section ->
            val features = section.features.filter(availability::isEnabled)
            if (features.isEmpty()) return@forEach
            Text(
                stringResource(section.titleRes),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.current.textGray,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 6.dp).semantics { heading() },
            )
            features.forEach { feature ->
                val item = SidebarItem.Feature(feature)
                SidebarRow(stringResource(feature.titleRes), isSelected = selection == item, onClick = { onSelect(item) }) {
                    FeatureRowIcon(feature)
                }
            }
        }

        SidebarRow(
            stringResource(R.string.setting_header_title),
            isSelected = false,
            onClick = onOpenSettings,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Icon(SymbolIcon.vector("gearshape"), contentDescription = null)
        }
    }
}

@Composable
private fun TabRow(tab: AppTab, isSelected: Boolean, onClick: () -> Unit) {
    SidebarRow(stringResource(tab.titleRes), isSelected, onClick) {
        Icon(SymbolIcon.vector(tab.selectedIcon), contentDescription = null)
    }
}

@Composable
private fun FeatureRowIcon(feature: AppFeature) {
    val asset = feature.assetIcon
    if (asset != null) {
        Icon(painterResource(asset), contentDescription = null, modifier = Modifier.size(24.dp))
    } else {
        Icon(SymbolIcon.vector(feature.icon), contentDescription = null)
    }
}

@Composable
private fun SidebarRow(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val colors = AppColors.current
    NavigationDrawerItem(
        label = { Text(title, fontSize = 15.sp, maxLines = 2) },
        icon = icon,
        selected = isSelected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = colors.lightGreen.copy(alpha = 0.16f),
            unselectedContainerColor = Color.Transparent,
            selectedIconColor = colors.lightGreen,
            unselectedIconColor = colors.lightGreen,
            selectedTextColor = colors.title,
            unselectedTextColor = colors.title,
        ),
        modifier = modifier,
    )
}
