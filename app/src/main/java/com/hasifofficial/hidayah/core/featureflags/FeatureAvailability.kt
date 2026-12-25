package com.hasifofficial.hidayah.core.featureflags

import androidx.compose.runtime.compositionLocalOf
import com.hasifofficial.hidayah.app.navigation.AppRoute
import com.hasifofficial.hidayah.app.navigation.AppTab
import com.hasifofficial.hidayah.app.navigation.SettingsRoute
import com.hasifofficial.hidayah.features.explore.AppFeature

/**
 * Which main features the feature flags turn off, handed down the composition so every entry
 * point can hide them. Everything shows by default, so screens shown on their own need no setup.
 */
data class FeatureAvailability(val disabled: Set<AppFeature> = emptySet()) {
    fun isEnabled(feature: AppFeature): Boolean = feature !in disabled

    /** The features Explore lists, in Explore order. */
    val exploreFeatures: List<AppFeature> get() = AppFeature.entries.filter(::isEnabled)

    /** A tab shows while any feature in it is on. Home always shows. */
    fun isVisible(tab: AppTab): Boolean = when (tab) {
        AppTab.HOME -> true
        AppTab.READING, AppTab.SEARCH ->
            isEnabled(AppFeature.QURAN) || isEnabled(AppFeature.MATHURAT) || isEnabled(AppFeature.HISN)
        AppTab.TRACKER -> isEnabled(AppFeature.TRACKER)
    }

    val visibleTabs: List<AppTab> get() = AppTab.entries.filter(::isVisible)

    /** Whether [route] belongs to a feature that is on. Tab roots and Explore belong to none, so they always show. */
    fun allows(route: AppRoute): Boolean = route.feature?.let(::isEnabled) ?: true

    fun allows(route: SettingsRoute): Boolean = route.feature?.let(::isEnabled) ?: true

    /** [path] cut back to just before its first screen whose feature is off. */
    fun allowedPrefix(path: List<AppRoute>): List<AppRoute> = path.takeWhile(::allows)

    companion object {
        val ALL = FeatureAvailability()
    }
}

/** The main feature this screen belongs to; null for tab roots and Explore. */
val AppRoute.feature: AppFeature?
    get() = when (this) {
        AppRoute.Home, AppRoute.Reading, AppRoute.TrackerList, AppRoute.Search, AppRoute.Explore -> null
        AppRoute.QuranList, is AppRoute.SurahDetail, AppRoute.BookmarkList, AppRoute.QuranNoteList, is AppRoute.QuranNoteEditor,
        -> AppFeature.QURAN
        AppRoute.Mathurat -> AppFeature.MATHURAT
        AppRoute.HisnulMuslim, is AppRoute.HisnChapter, AppRoute.HisnBookmarks -> AppFeature.HISN
        AppRoute.Tasbih -> AppFeature.TASBIH
        AppRoute.Qibla -> AppFeature.QIBLA
        AppRoute.Rakaat -> AppFeature.RAKAAT
        AppRoute.QadaFasting, AppRoute.QadaLogFast, AppRoute.QadaAddYear, is AppRoute.QadaEditYear -> AppFeature.QADA
        AppRoute.Haid, AppRoute.HaidCalendar, is AppRoute.HaidStart, AppRoute.HaidEnd, is AppRoute.HaidAdd, is AppRoute.HaidEdit,
        -> AppFeature.HAID
        AppRoute.PrayerTimes -> AppFeature.PRAYER
        AppRoute.TrackerCalendar, AppRoute.TrackerAchievements, AppRoute.TrackerLevels, is AppRoute.TrackerDay,
        AppRoute.TrackerAddTask, AppRoute.TrackerAddCategory, AppRoute.TrackerArrange,
        -> AppFeature.TRACKER
    }

/** The main feature this Settings screen belongs to; null for screens every feature shares. */
val SettingsRoute.feature: AppFeature?
    get() = when (this) {
        SettingsRoute.TrackerSettings, SettingsRoute.ManageCategories -> AppFeature.TRACKER
        SettingsRoute.PrayerSettings, SettingsRoute.PrayerNotifications, SettingsRoute.PrayerAdjustments,
        SettingsRoute.PrayerPlace,
        -> AppFeature.PRAYER
        SettingsRoute.QuranSettings -> AppFeature.QURAN
        SettingsRoute.MathuratSettings -> AppFeature.MATHURAT
        SettingsRoute.HisnSettings -> AppFeature.HISN
        SettingsRoute.Settings, SettingsRoute.HomeShortcuts, SettingsRoute.WidgetGuide -> null
    }

/** The features the feature flags leave on. `RootScreen` provides it; everything is on without it. */
val LocalFeatureAvailability = compositionLocalOf { FeatureAvailability.ALL }
