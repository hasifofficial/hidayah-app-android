package com.hasifofficial.hidayah.app.navigation

import com.hasifofficial.hidayah.core.mathurat.MathuratEdition
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.featureflags.FeatureAvailability
import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.features.explore.AppFeature

enum class AppTab(@StringRes val titleRes: Int, val icon: String, val selectedIcon: String, val root: AppRoute) {
    HOME(R.string.home_tab_title, "house", "house.fill", AppRoute.Home),
    READING(R.string.reading_tab_title, "book", "book.fill", AppRoute.Reading),
    TRACKER(R.string.tracker_list_tab_bar_title, "checklist.unchecked", "checklist.checked", AppRoute.TrackerList),
    SEARCH(R.string.search_header_title, "magnifyingglass", "magnifyingglass", AppRoute.Search),
}

/** Screens a tab's back stack can hold. Each tab's stack starts with that tab's root. */
sealed interface AppRoute {
    // Tab roots
    data object Home : AppRoute
    data object Reading : AppRoute
    data object TrackerList : AppRoute
    data object Search : AppRoute

    data object Explore : AppRoute
    data object QuranList : AppRoute
    data object Mathurat : AppRoute
    data object HisnulMuslim : AppRoute
    /** A Hisnul Muslim chapter, by its number in the book. */
    data class HisnChapter(val chapterId: Int) : AppRoute
    data object HisnBookmarks : AppRoute
    data object Tasbih : AppRoute
    data object Qibla : AppRoute
    data object Rakaat : AppRoute
    data object PrayerTimes : AppRoute
    data object QadaFasting : AppRoute
    data object QadaLogFast : AppRoute
    data object QadaAddYear : AppRoute
    data class QadaEditYear(val hijriYear: Int) : AppRoute
    data object Haid : AppRoute
    data object HaidCalendar : AppRoute
    /** Pick the day a period started, with [kind] chosen first. */
    data class HaidStart(val kind: BleedingKind) : AppRoute
    /** Pick the last day of the ongoing period. */
    data object HaidEnd : AppRoute
    /** Log a whole past period, starting on [startEpochDay]. */
    data class HaidAdd(val startEpochDay: Long) : AppRoute
    data class HaidEdit(val periodId: String) : AppRoute
    data class SurahDetail(val surahNumber: Int, val title: String?, val bookmarkedAyah: Int?) : AppRoute
    data object TrackerCalendar : AppRoute
    data object TrackerAchievements : AppRoute
    data object TrackerLevels : AppRoute
    data class TrackerDay(val dayKey: String) : AppRoute
    data object TrackerAddTask : AppRoute
    data object TrackerAddCategory : AppRoute
    data object TrackerArrange : AppRoute
    data object BookmarkList : AppRoute
    data object QuranNoteList : AppRoute
    /** Write or edit the note on one ayah; [arabic] is shown above the note when known. */
    data class QuranNoteEditor(val surahNumber: Int, val numberInSurah: Int, val arabic: String? = null) : AppRoute
}

/** Screens inside the Settings sheet. */
sealed interface SettingsRoute {
    data object Settings : SettingsRoute
    data object HomeShortcuts : SettingsRoute
    data object TrackerSettings : SettingsRoute
    data object ManageCategories : SettingsRoute
    data object WidgetGuide : SettingsRoute
    data object PrayerSettings : SettingsRoute
    data object PrayerNotifications : SettingsRoute
    data object PrayerAdjustments : SettingsRoute
    data object PrayerPlace : SettingsRoute
    data object QuranSettings : SettingsRoute
    data object MathuratSettings : SettingsRoute
    data object HisnSettings : SettingsRoute
}

/**
 * Owns tab selection, one back stack per tab, and sheet state.
 * Each tab keeps its own stack, so switching tabs returns to where the user was.
 */
class AppRouter {
    var selectedTab by mutableStateOf(AppTab.HOME)
        private set

    val stacks: Map<AppTab, SnapshotStateList<AppRoute>> =
        AppTab.entries.associateWith { mutableStateListOf(it.root) }

    val settingsStack: SnapshotStateList<SettingsRoute> = mutableStateListOf(SettingsRoute.Settings)

    /** The order of the Al-Mathurat entry a deep link or search result asked to show. */
    var mathuratFocusOrder by mutableStateOf<Int?>(null)

    /** The edition a deep link's entry belongs to, switched to before scrolling to it. */
    var mathuratFocusEdition by mutableStateOf<MathuratEdition?>(null)

    var settingsPresented by mutableStateOf(false)

    /** Set by a screen that needs the whole display for a while, like the rakaat counter while you pray. */
    var screenHidesNavigation by mutableStateOf(false)
    var whatsNewPresented by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)

    /** The features the feature flags leave on. Opening a feature that is off does nothing. */
    var availability by mutableStateOf(FeatureAvailability.ALL)
        private set

    val currentStack: SnapshotStateList<AppRoute> get() = stacks.getValue(selectedTab)

    /** Selecting the current tab again pops it to its root, as Android users expect. */
    fun selectTab(tab: AppTab) {
        if (tab == selectedTab) {
            popToRoot(tab)
            return
        }
        selectedTab = tab
    }

    fun push(route: AppRoute) {
        currentStack.add(route)
    }

    /** Returns false when already at the tab root (so the system can handle back). */
    fun pop(): Boolean {
        val stack = currentStack
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun popToRoot(tab: AppTab = selectedTab) {
        val stack = stacks.getValue(tab)
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    /** Opens a feature from Explore or the Home shortcuts: screens push, tab features switch tab. */
    fun open(feature: AppFeature) {
        if (!availability.isEnabled(feature)) return
        when (val d = feature.destination) {
            is AppFeature.Destination.Route -> push(d.route)
            is AppFeature.Destination.Tab -> selectTab(d.tab)
        }
    }

    /**
     * Applies new feature flags: closes screens of features turned off (in every tab and in
     * Settings), and leaves a tab that is now hidden for Home.
     */
    fun apply(availability: FeatureAvailability) {
        if (availability == this.availability) return
        this.availability = availability

        for (stack in stacks.values) {
            val allowed = availability.allowedPrefix(stack)
            while (stack.size > allowed.size) stack.removeAt(stack.lastIndex)
        }
        val allowedSettings = settingsStack.takeWhile(availability::allows)
        while (settingsStack.size > allowedSettings.size) settingsStack.removeAt(settingsStack.lastIndex)

        if (!availability.isEnabled(AppFeature.MATHURAT)) {
            mathuratFocusOrder = null
            mathuratFocusEdition = null
        }
        if (!availability.isVisible(selectedTab)) selectedTab = AppTab.HOME
    }

    private fun replace(tab: AppTab, path: List<AppRoute>) {
        selectedTab = tab
        val stack = stacks.getValue(tab)
        stack.clear()
        stack.add(tab.root)
        stack.addAll(path)
    }

    fun openHome(path: List<AppRoute>) = replace(AppTab.HOME, path)

    fun openReading(path: List<AppRoute>) = replace(AppTab.READING, path)

    /** Opens Al-Mathurat in the Reading tab, switched to [edition] and scrolled to the entry with [focusOrder] when given. */
    fun openMathurat(edition: MathuratEdition? = null, focusOrder: Int? = null) {
        openReading(listOf(AppRoute.Mathurat))
        mathuratFocusEdition = edition
        mathuratFocusOrder = focusOrder
    }

    /** Opens Hisnul Muslim in the Reading tab, on the chapter numbered [chapter] when given. */
    fun openHisnulMuslim(chapter: Int? = null) {
        openReading(listOfNotNull(AppRoute.HisnulMuslim, chapter?.let { AppRoute.HisnChapter(it) }))
    }

    /** Opens Settings, straight on [route] with the list behind it when one is given. */
    fun presentSettings(route: SettingsRoute? = null) {
        settingsStack.clear()
        settingsStack.add(SettingsRoute.Settings)
        route?.let(settingsStack::add)
        settingsPresented = true
    }

    fun pushSettings(route: SettingsRoute) = settingsStack.add(route)

    fun popSettings() {
        if (settingsStack.size > 1) settingsStack.removeAt(settingsStack.lastIndex) else settingsPresented = false
    }
}
