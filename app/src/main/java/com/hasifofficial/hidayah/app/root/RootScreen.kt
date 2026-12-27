package com.hasifofficial.hidayah.app.root

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.app.navigation.AppRoute
import com.hasifofficial.hidayah.app.navigation.AppTab
import com.hasifofficial.hidayah.app.navigation.ListDetailPath
import com.hasifofficial.hidayah.app.navigation.SettingsRoute
import com.hasifofficial.hidayah.app.root.ListDetailSceneStrategy.Companion.listPane
import com.hasifofficial.hidayah.core.models.quran.QuranReadingMode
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
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.LocalOpenReading
import com.hasifofficial.hidayah.shared.ui.components.LocalSidebarButton
import com.hasifofficial.hidayah.shared.ui.components.LocalWidthClass
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.WidthClass
import com.hasifofficial.hidayah.shared.ui.forms.rememberReadingPreferences
import kotlinx.coroutines.launch

/** The narrowest window that keeps the sidebar open beside its content: a tablet in landscape. */
private const val MIN_WIDTH_FOR_OPEN_SIDEBAR_DP = 1000

/** The narrowest window that shows a list beside what is open from it. In a smaller one the page opens over the list. */
private const val MIN_WIDTH_FOR_LIST_AND_DETAIL_DP = 700

/**
 * Owns navigation: a bottom bar of tabs on phones, and a sidebar listing every feature on wide
 * screens, kept open where there is room and behind a menu button elsewhere. Each tab has its own
 * back stack, which both share.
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
    val isWide = widthClass != WidthClass.COMPACT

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
        val fitsListAndDetail = widthDp >= MIN_WIDTH_FOR_LIST_AND_DETAIL_DP
        if (isWide) {
            // Qibla is black with a white status bar, which can't be read over a sidebar kept open.
            val keepsOpen = widthDp >= MIN_WIDTH_FOR_OPEN_SIDEBAR_DP
            val isQiblaOpen = router.currentStack.lastOrNull() is AppRoute.Qibla
            SidebarLayout(keepsOpen, isHidden = router.screenHidesNavigation || (keepsOpen && isQiblaOpen)) {
                TabContent(router.selectedTab, isWide = true, fitsListAndDetail = fitsListAndDetail)
            }
        } else {
            TabBarLayout { TabContent(router.selectedTab, isWide = false, fitsListAndDetail = false) }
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

/** The bottom bar of tabs on phones. */
@Composable
private fun TabBarLayout(content: @Composable () -> Unit) {
    val router = LocalAppContainer.current.router
    val availability = LocalFeatureAvailability.current
    // The bar is hidden while Qibla is on top of the current tab, and while a screen asks.
    val hidesNavigation = router.currentStack.lastOrNull() is AppRoute.Qibla || router.screenHidesNavigation
    val navigationState = rememberNavigationSuiteScaffoldState()
    LaunchedEffect(hidesNavigation) {
        if (hidesNavigation) navigationState.hide() else navigationState.show()
    }

    NavigationSuiteScaffold(
        navigationSuiteType = NavigationSuiteType.NavigationBar,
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
                    navigationSuiteType = NavigationSuiteType.NavigationBar,
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) { content() }
    }
}

/**
 * The sidebar on wide screens: beside the screen when it [keepsOpen], else slid over it from the
 * menu button and closed again after a choice. [isHidden] while a screen needs the whole display.
 */
@Composable
private fun SidebarLayout(keepsOpen: Boolean, isHidden: Boolean, content: @Composable () -> Unit) {
    val router = LocalAppContainer.current.router
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val showsBeside = keepsOpen && !isHidden
    LaunchedEffect(keepsOpen, isHidden) {
        if (keepsOpen || isHidden) drawerState.snapTo(DrawerValue.Closed)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Opened from its button only: a swipe from the edge is the system's back.
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            if (!keepsOpen) {
                ModalSidebar(
                    drawerState = drawerState,
                    selection = router.sidebarItem,
                    onSelect = {
                        router.open(it)
                        scope.launch { drawerState.close() }
                    },
                    onOpenSettings = {
                        router.presentSettings()
                        scope.launch { drawerState.close() }
                    },
                )
            }
        },
    ) {
        Row(Modifier.fillMaxSize()) {
            if (showsBeside) {
                PermanentSidebar(
                    selection = router.sidebarItem,
                    onSelect = router::open,
                    onOpenSettings = { router.presentSettings() },
                )
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (showsBeside) {
                            Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
                        } else {
                            Modifier
                        },
                    ),
            ) {
                CompositionLocalProvider(
                    LocalSidebarButton provides if (keepsOpen) null else ({ scope.launch { drawerState.open() } }),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun TabContent(tab: AppTab, isWide: Boolean, fitsListAndDetail: Boolean) {
    val container = LocalAppContainer.current
    val router = container.router
    val stack = router.stacks.getValue(tab)
    val openSettings = { router.presentSettings() }
    val back: () -> Unit = { router.pop() }
    // For forms that go back once saved: only while still on top, so a second tap during the
    // pop animation doesn't also close the screen underneath.
    val backFrom = { route: AppRoute -> { if (stack.lastOrNull() == route) router.pop() } }
    val openFromList = { surah: Int, title: String?, ayah: Int? ->
        router.openFromList(AppRoute.SurahDetail(surah, title, ayah))
    }
    val openSurah = { surah: Int, title: String?, ayah: Int? -> router.push(AppRoute.SurahDetail(surah, title, ayah)) }

    // On wide screens the sidebar opens a reading feature directly, so the Reading page isn't behind it.
    val startsInSidebar = { route: AppRoute -> isWide && tab == AppTab.READING && stack.getOrNull(1) == route }
    val leave = { route: AppRoute -> if (startsInSidebar(route)) null else ({ router.close(route) }) }

    // The Mushaf takes the whole screen; other readings sit beside the list they came from.
    val isMushafOpen = stack.lastOrNull() is AppRoute.SurahDetail &&
        rememberReadingPreferences().readingMode == QuranReadingMode.MUSHAF
    val showsListAndDetail = fitsListAndDetail && !isMushafOpen
    val openReading = if (showsListAndDetail) ListDetailPath.of(stack)?.detail?.firstOrNull() else null
    val sceneStrategies = remember(showsListAndDetail) {
        listOf(ListDetailSceneStrategy(showsListAndDetail), SinglePaneSceneStrategy())
    }

    // Back from a tab's root returns to Home before leaving the app.
    BackHandler(enabled = stack.size <= 1 && tab != AppTab.HOME) { router.selectTab(AppTab.HOME) }

    CompositionLocalProvider(LocalOpenReading provides openReading) {
        NavDisplay(
            backStack = stack,
            onBack = { router.pop() },
            sceneStrategies = sceneStrategies,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<AppRoute.Home> {
                    HomeScreen(
                        showsLogo = !isWide,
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
                entry<AppRoute.QuranList>(metadata = listPane(Illustration.quranClosed)) {
                    SurahListScreen(
                        onSelectSurah = { number, title -> openFromList(number, title, null) },
                        onOpenBookmarks = { router.openFromList(AppRoute.BookmarkList) },
                        onOpenNotes = { router.openFromList(AppRoute.QuranNoteList) },
                        onOpenLastRead = { surah, title, ayah -> openFromList(surah, title, ayah) },
                        onOpenSettings = openSettings,
                        onBack = leave(AppRoute.QuranList),
                    )
                }
                entry<AppRoute.Mathurat> {
                    MathuratScreen(
                        focusEdition = router.mathuratFocusEdition,
                        focusOrder = router.mathuratFocusOrder,
                        onFocusEditionConsumed = { router.mathuratFocusEdition = null },
                        onFocusConsumed = { router.mathuratFocusOrder = null },
                        onOpenSettings = openSettings,
                        onBack = leave(AppRoute.Mathurat),
                    )
                }
                entry<AppRoute.HisnulMuslim>(metadata = listPane(AppFeature.HISN.illustration)) {
                    HisnulMuslimScreen(
                        onSelectChapter = { router.openFromList(AppRoute.HisnChapter(it)) },
                        onOpenBookmarks = { router.openFromList(AppRoute.HisnBookmarks) },
                        onOpenSettings = openSettings,
                        onBack = leave(AppRoute.HisnulMuslim),
                    )
                }
                entry<AppRoute.HisnChapter> { key ->
                    HisnChapterScreen(chapterId = key.chapterId, onOpenSettings = openSettings, onBack = if (openReading == key) null else back)
                }
                entry<AppRoute.HisnBookmarks>(metadata = listPane(Illustration.bookmark)) {
                    HisnBookmarkListScreen(
                        onSelect = { router.openFromList(AppRoute.HisnChapter(it)) },
                        onOpenSettings = openSettings,
                        onBack = { router.close(AppRoute.HisnBookmarks) },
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
                        // Beside its list there is nothing to go back to.
                        showsBack = openReading != key,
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
                entry<AppRoute.QuranNoteList>(metadata = listPane(Illustration.note)) {
                    QuranNoteListScreen(
                        onSelect = { surah, title, ayah -> openFromList(surah, title, ayah) },
                        onEdit = { surah, ayah -> router.openFromList(AppRoute.QuranNoteEditor(surah, ayah)) },
                        onOpenSettings = openSettings,
                        onBack = { router.close(AppRoute.QuranNoteList) },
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
                entry<AppRoute.BookmarkList>(metadata = listPane(Illustration.bookmark)) {
                    BookmarkListScreen(
                        onSelect = { surah, title, ayah -> openFromList(surah, title, ayah) },
                        onOpenSettings = openSettings,
                        onBack = { router.close(AppRoute.BookmarkList) },
                    )
                }
            },
        )
    }

    // After NavDisplay, so it comes before the display's own back: the Reading page is skipped.
    BackHandler(enabled = isWide && tab == AppTab.READING && stack.size == 2 && router.sidebarItem != null) {
        router.selectTab(AppTab.HOME)
    }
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
