package com.hasifofficial.hidayah.features.explore

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.navigation.AppRoute
import com.hasifofficial.hidayah.app.navigation.AppTab

enum class AppFeature(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: String,
    @DrawableRes val illustration: Int,
) {
    QURAN("quran", R.string.surah_list_header_title, R.string.explore_quran_subtitle, "book.fill", R.drawable.illustration_quran),
    MATHURAT("mathurat", R.string.mathurat_header_title, R.string.explore_mathurat_subtitle, "sun.horizon.fill", R.drawable.illustration_mathurat),
    HISN("hisn", R.string.hisn_header_title, R.string.explore_hisn_subtitle, "hands.and.sparkles.fill", R.drawable.illustration_hisn),
    PRAYER("prayer", R.string.prayer_header_title, R.string.explore_prayer_subtitle, "clock.fill", R.drawable.illustration_prayer),
    TASBIH("tasbih", R.string.tasbih_tab_title, R.string.explore_tasbih_subtitle, "circle.grid.3x3.fill", R.drawable.illustration_tasbih),
    QIBLA("qibla", R.string.qibla_header_title, R.string.explore_qibla_subtitle, "location.north.circle.fill", R.drawable.illustration_qibla),
    RAKAAT("rakaat", R.string.rakaat_header_title, R.string.explore_rakaat_subtitle, "figure.mind.and.body", R.drawable.illustration_rakaat),
    QADA("qada", R.string.qada_header_title, R.string.explore_qada_subtitle, "moon.stars.fill", R.drawable.illustration_qada),
    HAID("haid", R.string.haid_header_title, R.string.explore_haid_subtitle, "drop.fill", R.drawable.illustration_haid),
    TRACKER("tracker", R.string.tracker_list_header_title, R.string.explore_tracker_subtitle, "checklist.checked", R.drawable.illustration_tracker);

    /** A shorter name for tight spaces such as the Home shortcut tiles. */
    @get:StringRes
    val shortTitleRes: Int
        get() = when (this) {
            TRACKER -> R.string.tracker_list_tab_bar_title
            PRAYER -> R.string.prayer_short_title
            else -> titleRes
        }

    /** An image used instead of `icon`: Tasbih uses its bead icon, the rakaat counter a prayer mat. */
    @get:DrawableRes
    val assetIcon: Int?
        get() = when (this) {
            TASBIH -> R.drawable.tasbih_icon_fill
            RAKAAT -> R.drawable.rakaat_icon_fill
            else -> null
        }

    sealed interface Destination {
        data class Route(val route: AppRoute) : Destination
        data class Tab(val tab: AppTab) : Destination
    }

    val destination: Destination
        get() = when (this) {
            QURAN -> Destination.Route(AppRoute.QuranList)
            MATHURAT -> Destination.Route(AppRoute.Mathurat)
            HISN -> Destination.Route(AppRoute.HisnulMuslim)
            PRAYER -> Destination.Route(AppRoute.PrayerTimes)
            TASBIH -> Destination.Route(AppRoute.Tasbih)
            QIBLA -> Destination.Route(AppRoute.Qibla)
            RAKAAT -> Destination.Route(AppRoute.Rakaat)
            QADA -> Destination.Route(AppRoute.QadaFasting)
            HAID -> Destination.Route(AppRoute.Haid)
            TRACKER -> Destination.Tab(AppTab.TRACKER)
        }

    companion object {
        @DrawableRes val allIllustration = R.drawable.illustration_all
        fun fromKey(key: String) = entries.firstOrNull { it.key == key }
    }
}
