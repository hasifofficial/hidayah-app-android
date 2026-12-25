package com.hasifofficial.hidayah.app.root

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.app.navigation.AppRoute
import com.hasifofficial.hidayah.app.navigation.AppTab
import com.hasifofficial.hidayah.app.navigation.SettingsRoute
import com.hasifofficial.hidayah.core.featureflags.LocalFeatureAvailability
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.explore.ExploreScreen
import com.hasifofficial.hidayah.features.home.HomeScreen
import com.hasifofficial.hidayah.features.hisnulmuslim.HisnBookmarkListScreen
import com.hasifofficial.hidayah.features.hisnulmuslim.HisnChapterScreen
import com.hasifofficial.hidayah.features.hisnulmuslim.HisnulMuslimScreen
import com.hasifofficial.hidayah.features.mathurat.MathuratScreen
import com.hasifofficial.hidayah.features.prayertimes.PrayerTimesScreen
import com.hasifofficial.hidayah.features.prayertimes.settings.PrayerAdjustmentsScreen
import com.hasifofficial.hidayah.features.prayertimes.settings.PrayerNotificationSettingsScreen
import com.hasifofficial.hidayah.features.prayertimes.settings.PrayerPlaceScreen
import com.hasifofficial.hidayah.features.prayertimes.settings.PrayerSettingsScreen
import com.hasifofficial.hidayah.features.haid.HaidEditorScreen
import com.hasifofficial.hidayah.features.haid.HaidEndScreen
import com.hasifofficial.hidayah.features.haid.HaidScreen
import com.hasifofficial.hidayah.features.haid.HaidStartScreen
import com.hasifofficial.hidayah.features.haid.calendar.HaidCalendarScreen
import com.hasifofficial.hidayah.features.qada.QadaFastingScreen
import com.hasifofficial.hidayah.features.qada.QadaLogFastScreen
import com.hasifofficial.hidayah.features.qada.QadaYearEditorScreen
import com.hasifofficial.hidayah.features.qibla.QiblaScreen
import com.hasifofficial.hidayah.features.rakaat.RakaatScreen
import com.hasifofficial.hidayah.features.quran.bookmarks.BookmarkListScreen
import com.hasifofficial.hidayah.features.quran.notes.QuranNoteEditorScreen
import com.hasifofficial.hidayah.features.quran.notes.QuranNoteListScreen
import com.hasifofficial.hidayah.features.quran.detail.SurahDetailScreen
import com.hasifofficial.hidayah.features.quran.components.LocalQuickAccessSurahNumbers
import com.hasifofficial.hidayah.features.quran.list.SurahListScreen
import com.hasifofficial.hidayah.features.reading.ReadingScreen
import com.hasifofficial.hidayah.features.search.SearchScreen
import com.hasifofficial.hidayah.features.settings.SettingsScreen
import com.hasifofficial.hidayah.features.settings.reading.HisnSettingsScreen
import com.hasifofficial.hidayah.features.settings.reading.MathuratSettingsScreen
import com.hasifofficial.hidayah.features.settings.reading.QuranSettingsScreen
import com.hasifofficial.hidayah.features.settings.homeshortcuts.HomeShortcutsScreen
import com.hasifofficial.hidayah.features.settings.widgetguide.WidgetGuideScreen
import com.hasifofficial.hidayah.features.tasbih.TasbihScreen
import com.hasifofficial.hidayah.features.whatsnew.WhatsNewRelease
import com.hasifofficial.hidayah.features.tracker.achievements.TrackerAchievementsScreen
import com.hasifofficial.hidayah.features.tracker.arrange.TrackerArrangeScreen
import com.hasifofficial.hidayah.features.tracker.calendar.TrackerCalendarScreen
import com.hasifofficial.hidayah.features.tracker.daydetail.TrackerDayDetailScreen
import com.hasifofficial.hidayah.features.tracker.home.TrackerListScreen
import com.hasifofficial.hidayah.features.tracker.levels.TrackerLevelsScreen
import com.hasifofficial.hidayah.features.tracker.settings.ManageCategoryScreen
import com.hasifofficial.hidayah.features.tracker.settings.TrackerSettingsScreen
import com.hasifofficial.hidayah.features.tracker.taskeditor.AddCategoryScreen
import com.hasifofficial.hidayah.features.tracker.taskeditor.AddTaskScreen
import com.hasifofficial.hidayah.features.whatsnew.LocalWhatsNewRelease
import com.hasifofficial.hidayah.features.whatsnew.WhatsNewScreen
import com.hasifofficial.hidayah.shared.ui.components.LocalActivityViewModelStoreOwner
import com.hasifofficial.hidayah.shared.ui.components.LocalWidthClass
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.WidthClass

/**
 * Owns tab and back-stack navigation: a bottom bar on phones, a rail on
 * medium widths and a sidebar drawer on large tablets. Each tab has its own back stack.
 */
@Composable
fun RootScreen() {
    val container = LocalAppContainer.current
    val router = container.router
    val widthDp = LocalConfiguration.current.screenWidthDp
    val widthClass = when {
        widthDp >= 840 -> WidthClass.EXPANDED
        widthDp >= 600 -> WidthClass.MEDIUM
        else -> WidthClass.COMPACT
    }
    val layoutType = when (widthClass) {
        WidthClass.COMPACT -> NavigationSuiteType.NavigationBar
        WidthClass.MEDIUM -> NavigationSuiteType.NavigationRail
        WidthClass.EXPANDED -> NavigationSuiteType.NavigationDrawer
    }

    val featureFlags = container.featureFlags
    val availability = featureFlags.availability
    val whatsNewRelease = featureFlags.whatsNew(WhatsNewRelease.current)

    // Closes screens of features the feature flags turn off.
    LaunchedEffect(availability) {
        router.apply(availability)
        container.prayerManager.updateEnabled(availability.isEnabled(AppFeature.PRAYER))
    }

    CompositionLocalProvider(
        LocalWidthClass provides widthClass,
        LocalActivityViewModelStoreOwner provides LocalViewModelStoreOwner.current,
        LocalFeatureAvailability provides availability,
        LocalQuickAccessSurahNumbers provides featureFlags.quickAccessSurahNumbers,
        LocalWhatsNewRelease provides whatsNewRelease,
    ) {
        // Navigation is hidden while Qibla is on top of the current tab, and while a screen asks.
        val hidesNavigation = router.currentStack.lastOrNull() is AppRoute.Qibla || router.screenHidesNavigation
        val navigationState = rememberNavigationSuiteScaffoldState()
        LaunchedEffect(hidesNavigation) {
            if (hidesNavigation) navigationState.hide() else navigationState.show()
        }

        NavigationSuiteScaffold(
            navigationSuiteType = layoutType,
            state = navigationState,
            navigationItems = {
                availability.visibleTabs.forEach { tab ->
                    val selected = router.selectedTab == tab
                    NavigationSuiteItem(
                        selected = selected,
                        onClick = { router.selectTab(tab) },
                        icon = {
                            Icon(SymbolIcon.vector(if (selected) tab.selectedIcon else tab.icon), contentDescription = null)
                        },
                        label = { Text(stringResource(tab.titleRes)) },
                        navigationSuiteType = layoutType,
                        // Inset the sidebar items so the selection highlight doesn't touch the edges.
                        modifier = if (layoutType == NavigationSuiteType.NavigationDrawer) {
                            Modifier.padding(horizontal = 12.dp)
                        } else {
                            Modifier
                        },
                    )
                }
            },
            // The drawer on large tablets carries the logo, which Home then leaves out.
            primaryActionContent = {
                if (widthClass == WidthClass.EXPANDED) HidayahLogo(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp))
            },
        ) {
            Box(Modifier.fillMaxSize()) {
                TabContent(router.selectedTab)
            }
        }

        if (router.settingsPresented) SettingsDialog()

        // What's New shows once per release on launch. It waits for the flags download so a release
        // turned off in the config never flashes up; offline it shows after the timeout.
        LaunchedEffect(Unit) {
            featureFlags.awaitFirstRefresh()
            if (featureFlags.whatsNew(WhatsNewRelease.current)?.isUnseen(container.deviceStorage) == true) {
                router.whatsNewPresented = true
            }
        }
        if (router.whatsNewPresented && whatsNewRelease != null) {
            WhatsNewDialog(release = whatsNewRelease, onDismiss = { router.whatsNewPresented = false })
        }

        router.errorMessage?.let { message ->
            AlertDialog(
                onDismissRequest = { router.errorMessage = null },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = { router.errorMessage = null }) { Text(stringResource(R.string.common_ok)) }
                },
            )
        }
    }
}

@Composable
private fun TabContent(tab: AppTab) {
    val container = LocalAppContainer.current
    val router = container.router
    val stack = router.stacks.getValue(tab)
    val openSettings = { router.presentSettings() }
    val back: () -> Unit = { router.pop() }
    // For forms that go back once saved: only while still on top, so a second tap during the
    // pop animation doesn't also close the screen underneath.
    val backFrom = { route: AppRoute -> { if (stack.lastOrNull() == route) router.pop() } }
    val openSurah = { surah: Int, title: String?, ayah: Int? -> router.push(AppRoute.SurahDetail(surah, title, ayah)) }

    // Back from a tab's root returns to Home before leaving the app.
    BackHandler(enabled = stack.size <= 1 && tab != AppTab.HOME) { router.selectTab(AppTab.HOME) }

    NavDisplay(
        backStack = stack,
        onBack = { router.pop() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<AppRoute.Home> {
                HomeScreen(
                    showsLogo = LocalWidthClass.current != WidthClass.EXPANDED,
                    onOpenFeature = { router.open(it) },
                    onOpenExplore = { router.push(AppRoute.Explore) },
                    onOpenTracker = { router.selectTab(AppTab.TRACKER) },
                    onOpenBookmarks = { router.push(AppRoute.BookmarkList) },
                    onSelectSurah = openSurah,
                    onOpenSettings = openSettings,
                    onOpenQada = { router.push(AppRoute.QadaFasting) },
                    onOpenPrayerTimes = { router.push(AppRoute.PrayerTimes) },
                    onOpenHisnBookmarks = { router.push(AppRoute.HisnBookmarks) },
                    onSelectHisnChapter = { router.push(AppRoute.HisnChapter(it)) },
                )
            }
            entry<AppRoute.Reading> {
                ReadingScreen(
                    onOpenQuran = { router.push(AppRoute.QuranList) },
                    onOpenMathurat = { router.push(AppRoute.Mathurat) },
                    onOpenHisnulMuslim = { router.push(AppRoute.HisnulMuslim) },
                    onOpenSettings = openSettings,
                )
            }
            entry<AppRoute.TrackerList> {
                TrackerListScreen(
                    onOpenCalendar = { router.push(AppRoute.TrackerCalendar) },
                    onOpenAchievements = { router.push(AppRoute.TrackerAchievements) },
                    onOpenLevels = { router.push(AppRoute.TrackerLevels) },
                    onAddTask = { router.push(AppRoute.TrackerAddTask) },
                    onAddCategory = { router.push(AppRoute.TrackerAddCategory) },
                    onArrange = { router.push(AppRoute.TrackerArrange) },
                    onOpenSettings = openSettings,
                )
            }
            entry<AppRoute.Search> {
                SearchScreen(
                    onSelectSurah = openSurah,
                    onSelectMathurat = { order -> router.openMathurat(focusOrder = order) },
                    onSelectHisnChapter = { router.push(AppRoute.HisnChapter(it)) },
                    onOpenSettings = openSettings,
                )
            }
            entry<AppRoute.Explore> {
                ExploreScreen(onOpenFeature = { router.open(it) }, onOpenSettings = openSettings, onBack = back)
            }
            entry<AppRoute.QuranList> {
                SurahListScreen(
                    onSelectSurah = { number, title -> openSurah(number, title, null) },
                    onOpenBookmarks = { router.push(AppRoute.BookmarkList) },
                    onOpenNotes = { router.push(AppRoute.QuranNoteList) },
                    onOpenLastRead = { surah, title, ayah -> openSurah(surah, title, ayah) },
                    onOpenSettings = openSettings,
                    onBack = back,
                )
            }
            entry<AppRoute.Mathurat> {
                MathuratScreen(
                    focusEdition = router.mathuratFocusEdition,
                    focusOrder = router.mathuratFocusOrder,
                    onFocusEditionConsumed = { router.mathuratFocusEdition = null },
                    onFocusConsumed = { router.mathuratFocusOrder = null },
                    onOpenSettings = openSettings,
                    onBack = back,
                )
            }
            entry<AppRoute.HisnulMuslim> {
                HisnulMuslimScreen(
                    onSelectChapter = { router.push(AppRoute.HisnChapter(it)) },
                    onOpenBookmarks = { router.push(AppRoute.HisnBookmarks) },
                    onOpenSettings = openSettings,
                    onBack = back,
                )
            }
            entry<AppRoute.HisnChapter> { key ->
                HisnChapterScreen(chapterId = key.chapterId, onOpenSettings = openSettings, onBack = back)
            }
            entry<AppRoute.HisnBookmarks> {
                HisnBookmarkListScreen(
                    onSelect = { router.push(AppRoute.HisnChapter(it)) },
                    onOpenSettings = openSettings,
                    onBack = back,
                )
            }
            entry<AppRoute.Tasbih> { TasbihScreen(onOpenSettings = openSettings, onBack = back) }
            entry<AppRoute.Qibla> { QiblaScreen(onBack = back) }
            entry<AppRoute.QadaFasting> {
                QadaFastingScreen(
                    onLogFast = { router.push(AppRoute.QadaLogFast) },
                    onAddYear = { router.push(AppRoute.QadaAddYear) },
                    onEditYear = { router.push(AppRoute.QadaEditYear(it)) },
                    onOpenSettings = openSettings,
                    onBack = back,
                )
            }
            entry<AppRoute.QadaLogFast> { key -> QadaLogFastScreen(onBack = backFrom(key)) }
            entry<AppRoute.QadaAddYear> { key -> QadaYearEditorScreen(hijriYear = null, onBack = backFrom(key)) }
            entry<AppRoute.QadaEditYear> { key -> QadaYearEditorScreen(hijriYear = key.hijriYear, onBack = backFrom(key)) }
            entry<AppRoute.Haid> {
                HaidScreen(
                    onStart = { router.push(AppRoute.HaidStart(it)) },
                    onEnd = { router.push(AppRoute.HaidEnd) },
                    onEdit = { router.push(AppRoute.HaidEdit(it.toString())) },
                    onOpenCalendar = { router.push(AppRoute.HaidCalendar) },
                    onOpenSettings = openSettings,
                    onBack = back,
                )
            }
            entry<AppRoute.HaidCalendar> {
                HaidCalendarScreen(
                    onAdd = { router.push(AppRoute.HaidAdd(it.toEpochDay())) },
                    onEdit = { router.push(AppRoute.HaidEdit(it.toString())) },
                    onBack = back,
                )
            }
            entry<AppRoute.HaidStart> { key -> HaidStartScreen(initialKind = key.kind, onBack = backFrom(key)) }
            entry<AppRoute.HaidEnd> { key -> HaidEndScreen(onBack = backFrom(key)) }
            entry<AppRoute.HaidAdd> { key ->
                HaidEditorScreen(periodId = null, startDate = java.time.LocalDate.ofEpochDay(key.startEpochDay), onBack = backFrom(key))
            }
            entry<AppRoute.HaidEdit> { key -> HaidEditorScreen(periodId = key.periodId, startDate = null, onBack = backFrom(key)) }
            entry<AppRoute.Rakaat> {
                val showsTasbih = LocalFeatureAvailability.current.isEnabled(AppFeature.TASBIH)
                RakaatScreen(
                    onBack = back,
                    onOpenTasbih = if (showsTasbih) ({ router.open(AppFeature.TASBIH) }) else null,
                    onOpenSettings = openSettings,
                )
            }
            entry<AppRoute.PrayerTimes> {
                PrayerTimesScreen(
                    onChoosePlace = { router.presentSettings(SettingsRoute.PrayerPlace) },
                    onOpenSettings = { router.presentSettings(SettingsRoute.PrayerSettings) },
                    onBack = back,
                )
            }
            entry<AppRoute.SurahDetail> { key ->
                SurahDetailScreen(
                    surahNumber = key.surahNumber,
                    title = key.title,
                    bookmarkedAyah = key.bookmarkedAyah,
                    onBack = back,
                    onOpenNote = { surah, ayah, arabic -> router.push(AppRoute.QuranNoteEditor(surah, ayah, arabic)) },
                )
            }
            entry<AppRoute.TrackerCalendar> {
                TrackerCalendarScreen(onSelectDay = { router.push(AppRoute.TrackerDay(it)) }, onBack = back)
            }
            entry<AppRoute.TrackerAchievements> {
                TrackerAchievementsScreen(onOpenLevels = { router.push(AppRoute.TrackerLevels) }, onBack = back)
            }
            entry<AppRoute.TrackerLevels> { TrackerLevelsScreen(onBack = back) }
            entry<AppRoute.TrackerDay> { key -> TrackerDayDetailScreen(dayKey = key.dayKey, onBack = back) }
            entry<AppRoute.TrackerAddTask> { key -> AddTaskScreen(onBack = backFrom(key)) }
            entry<AppRoute.TrackerAddCategory> { key -> AddCategoryScreen(onBack = backFrom(key)) }
            entry<AppRoute.TrackerArrange> { TrackerArrangeScreen(onBack = back) }
            entry<AppRoute.QuranNoteList> {
                QuranNoteListScreen(
                    onSelect = { surah, title, ayah -> openSurah(surah, title, ayah) },
                    onEdit = { surah, ayah -> router.push(AppRoute.QuranNoteEditor(surah, ayah)) },
                    onOpenSettings = openSettings,
                    onBack = back,
                )
            }
            entry<AppRoute.QuranNoteEditor> { key ->
                QuranNoteEditorScreen(
                    surahNumber = key.surahNumber,
                    numberInSurah = key.numberInSurah,
                    arabic = key.arabic,
                    onBack = backFrom(key),
                )
            }
            entry<AppRoute.BookmarkList> {
                BookmarkListScreen(
                    onSelect = { surah, title, ayah -> openSurah(surah, title, ayah) },
                    onOpenSettings = openSettings,
                    onBack = back,
                )
            }
        },
    )
}

/** Settings, shown full screen over the app with its own back stack. */
@Composable
private fun SettingsDialog() {
    val container = LocalAppContainer.current
    val router = container.router
    val taskManager = container.taskManager

    Dialog(
        onDismissRequest = { router.popSettings() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        NavDisplay(
            backStack = router.settingsStack,
            onBack = { router.popSettings() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<SettingsRoute.Settings> {
                    SettingsScreen(
                        onOpenTrackerSettings = { router.pushSettings(SettingsRoute.TrackerSettings) },
                        onOpenHomeShortcuts = { router.pushSettings(SettingsRoute.HomeShortcuts) },
                        onOpenWidgetGuide = { router.pushSettings(SettingsRoute.WidgetGuide) },
                        onOpenPrayerSettings = { router.pushSettings(SettingsRoute.PrayerSettings) },
                        onOpenQuranSettings = { router.pushSettings(SettingsRoute.QuranSettings) },
                        onOpenMathuratSettings = { router.pushSettings(SettingsRoute.MathuratSettings) },
                        onOpenHisnSettings = { router.pushSettings(SettingsRoute.HisnSettings) },
                        onClose = { router.settingsPresented = false },
                    )
                }
                entry<SettingsRoute.HomeShortcuts> { HomeShortcutsScreen(onBack = { router.popSettings() }) }
                entry<SettingsRoute.TrackerSettings> {
                    TrackerSettingsScreen(
                        onManageCategories = { router.pushSettings(SettingsRoute.ManageCategories) },
                        onResetDailyProgress = { taskManager.resetDailyTasks(); router.popSettings() },
                        onResetAll = { taskManager.resetAll(); router.popSettings() },
                        onBack = { router.popSettings() },
                    )
                }
                entry<SettingsRoute.ManageCategories> { ManageCategoryScreen(onBack = { router.popSettings() }) }
                entry<SettingsRoute.PrayerSettings> {
                    PrayerSettingsScreen(
                        onOpenPlace = { router.pushSettings(SettingsRoute.PrayerPlace) },
                        onOpenNotifications = { router.pushSettings(SettingsRoute.PrayerNotifications) },
                        onOpenAdjustments = { router.pushSettings(SettingsRoute.PrayerAdjustments) },
                        onBack = { router.popSettings() },
                    )
                }
                entry<SettingsRoute.PrayerNotifications> { PrayerNotificationSettingsScreen(onBack = { router.popSettings() }) }
                entry<SettingsRoute.PrayerAdjustments> { PrayerAdjustmentsScreen(onBack = { router.popSettings() }) }
                // Only while still on top: choosing a place takes a moment, and the user may have left.
                entry<SettingsRoute.PrayerPlace> { key ->
                    PrayerPlaceScreen(onBack = { if (router.settingsStack.lastOrNull() == key) router.popSettings() })
                }
                entry<SettingsRoute.QuranSettings> { QuranSettingsScreen(onBack = { router.popSettings() }) }
                entry<SettingsRoute.MathuratSettings> { MathuratSettingsScreen(onBack = { router.popSettings() }) }
                entry<SettingsRoute.HisnSettings> { HisnSettingsScreen(onBack = { router.popSettings() }) }
                entry<SettingsRoute.WidgetGuide> { WidgetGuideScreen(onBack = { router.popSettings() }) }
            },
        )
    }
}

/** What's New, full screen over the app. Back dismisses it. */
@Composable
fun WhatsNewDialog(release: WhatsNewRelease, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        WhatsNewScreen(release = release, onDismiss = onDismiss)
    }
}

/** The Hidayah wordmark shown in the Home bar and the tablet sidebar. */
@Composable
fun HidayahLogo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.hidayah_logo),
        contentDescription = "Hidayah",
        modifier = modifier.padding(horizontal = 4.dp).size(width = 96.dp, height = 44.dp),
    )
}
