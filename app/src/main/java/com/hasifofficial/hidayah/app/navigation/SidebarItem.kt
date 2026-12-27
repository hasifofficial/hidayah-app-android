package com.hasifofficial.hidayah.app.navigation

import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.features.explore.AppFeature

/**
 * A row in the sidebar shown on wide screens (tablets, unfolded foldables). It lists every
 * feature, not just the tabs.
 */
sealed interface SidebarItem {
    data object Home : SidebarItem
    data object Search : SidebarItem
    data class Feature(val feature: AppFeature) : SidebarItem

    /** The tab whose back stack the item opens in, so folding back to the tab bar stays on the same screen. */
    val tab: AppTab
        get() = when (this) {
            Home -> AppTab.HOME
            Search -> AppTab.SEARCH
            is Feature -> when (feature) {
                AppFeature.QURAN, AppFeature.MATHURAT, AppFeature.HISN -> AppTab.READING
                AppFeature.TRACKER -> AppTab.TRACKER
                else -> AppTab.HOME
            }
        }
}

/** The sidebar's groups of features, in display order. */
enum class SidebarSection(@StringRes val titleRes: Int, val features: List<AppFeature>) {
    READ(R.string.sidebar_read_title, listOf(AppFeature.QURAN, AppFeature.MATHURAT, AppFeature.HISN)),
    PRAY(R.string.sidebar_pray_title, listOf(AppFeature.PRAYER, AppFeature.QIBLA, AppFeature.RAKAAT, AppFeature.TASBIH)),
    TRACK(R.string.sidebar_track_title, listOf(AppFeature.TRACKER, AppFeature.QADA, AppFeature.HAID)),
}
