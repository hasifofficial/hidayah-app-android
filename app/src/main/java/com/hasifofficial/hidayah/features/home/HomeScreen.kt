package com.hasifofficial.hidayah.features.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.app.root.HidayahLogo
import com.hasifofficial.hidayah.core.featureflags.LocalFeatureAvailability
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.home.components.HomePrayerCard
import com.hasifofficial.hidayah.features.home.components.HomeQadaCard
import com.hasifofficial.hidayah.features.home.components.HomeSectionHeader
import com.hasifofficial.hidayah.features.home.components.HomeSeeMoreCard
import com.hasifofficial.hidayah.features.home.components.HomeShortcutRow
import com.hasifofficial.hidayah.features.home.components.HomeTrackerCard
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnBookmarkCard
import com.hasifofficial.hidayah.features.hisnulmuslim.rememberHisnulMuslimViewModel
import com.hasifofficial.hidayah.features.quran.bookmarks.rememberBookmarkListViewModel
import com.hasifofficial.hidayah.features.quran.components.LocalQuickAccessSurahNumbers
import com.hasifofficial.hidayah.features.quran.components.QuickAccessSurahCard
import com.hasifofficial.hidayah.features.quran.components.QuickAccessSurahRow
import com.hasifofficial.hidayah.features.quran.list.rememberSurahListViewModel
import com.hasifofficial.hidayah.shared.ui.components.AppGradientBackground
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.horizontalBleed
import com.hasifofficial.hidayah.shared.ui.components.columnSideSpace
import com.hasifofficial.hidayah.shared.ui.components.ContentMaxWidth
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** How many bookmarks Home shows; a "See more" card follows when there are more. */
private const val MAX_BOOKMARKS = 5

/** Side space for the sideways rows, so their first card lines up with the other sections. */
private val RowInset = 16.dp

/**
 * The first tab: today's date, feature shortcuts, the Today section with
 * tracker progress, the quick access surahs and bookmarks at a glance. On tablets, Today and
 * Quick Access sit side by side and bookmarks become a grid.
 *
 * @param showsLogo false beside the tablet drawer, which shows the logo itself; the greeting
 *   then becomes the large bar title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    showsLogo: Boolean,
    onOpenFeature: (AppFeature) -> Unit,
    onOpenExplore: () -> Unit,
    onOpenTracker: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onSelectSurah: (surahNumber: Int, title: String?, bookmarkedAyah: Int?) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQada: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onOpenHisnBookmarks: () -> Unit,
    /** Opens the bookmarked du'a's chapter, with the view model's `focusedDuaId` already set. */
    onSelectHisnChapter: (chapterId: Int) -> Unit,
) {
    val container = LocalAppContainer.current
    val quranViewModel = rememberSurahListViewModel()
    val bookmarkViewModel = rememberBookmarkListViewModel()
    val hisnViewModel = rememberHisnulMuslimViewModel()
    val viewModel = viewModel { HomeViewModel(container.taskManager) }
    val savedShortcuts by rememberHomeShortcuts(container.storage)
    val availability = LocalFeatureAvailability.current
    val quickAccessNumbers = LocalQuickAccessSurahNumbers.current
    // Shortcuts to features that are turned off stay saved, only hidden.
    val shortcuts = savedShortcuts.filter(availability::isEnabled)

    LaunchedEffect(Unit) {
        quranViewModel.loadIfNeeded()
        bookmarkViewModel.loadIfNeeded()
    }
    // Refresh `today` on appear and whenever the app returns to the foreground.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshToday()
        onPauseOrDispose { }
    }
    // Du'as are bookmarked in the chapter reader; re-read them whenever Home shows again.
    val showsHisn = availability.isEnabled(AppFeature.HISN)
    LifecycleResumeEffect(showsHisn) {
        if (showsHisn) {
            hisnViewModel.loadIfNeeded()
            hisnViewModel.refreshBookmarks()
        }
        onPauseOrDispose { }
    }

    val scrollBehavior = if (showsLogo) {
        TopAppBarDefaults.pinnedScrollBehavior()
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    }

    AppGradientBackground {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            topBar = {
                if (showsLogo) {
                    TopAppBar(
                        title = {},
                        navigationIcon = { HidayahLogo(Modifier.padding(start = 8.dp)) },
                        actions = { SettingsButton(onOpenSettings) },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                        ),
                        scrollBehavior = scrollBehavior,
                    )
                } else {
                    AppTopBar(
                        title = stringResource(R.string.home_greeting),
                        large = true,
                        scrollBehavior = scrollBehavior,
                        actions = { SettingsButton(onOpenSettings) },
                    )
                }
            },
        ) { padding ->
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                // Card rows scroll into the space beside the column rather than stopping at its edge.
                val bleed = columnSideSpace(maxWidth)
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        // One column on every screen size; on tablets it is centred and kept to a readable width.
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = ContentMaxWidth)
                        .padding(top = 4.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DateHeader(
                        showsGreeting = showsLogo,
                        gregorian = viewModel.gregorianDate,
                        hijri = stringResource(R.string.home_hijri_date_format, viewModel.hijriDate),
                        modifier = Modifier.padding(bottom = 10.dp).loadAnimation(),
                    )

                    HomeShortcutRow(
                        features = shortcuts,
                        onOpen = onOpenFeature,
                        onOpenAll = onOpenExplore,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp)
                            .loadAnimation(delayMillis = 40),
                    )

                    val showsTracker = availability.isEnabled(AppFeature.TRACKER)
                    // The Qada card shows while fasts are still owed.
                    val showsQada = availability.isEnabled(AppFeature.QADA) && container.qadaManager.ledger.totalRemaining > 0
                    val showsPrayer = availability.isEnabled(AppFeature.PRAYER)
                    if (showsPrayer || showsTracker || showsQada) {
                        TodaySection(
                            viewModel = viewModel,
                            showsPrayer = showsPrayer,
                            showsTracker = showsTracker,
                            showsQada = showsQada,
                            onOpenTracker = onOpenTracker,
                            onOpenQada = onOpenQada,
                            onOpenPrayerTimes = onOpenPrayerTimes,
                            modifier = Modifier.loadAnimation(delayMillis = 80),
                        )
                    }

                    val showsQuran = availability.isEnabled(AppFeature.QURAN)
                    if (showsQuran) {
                        QuickAccessSection(
                            surahs = quranViewModel.quickAccessSurahs(quickAccessNumbers),
                            onSelect = { onSelectSurah(it.number ?: 0, it.englishName, null) },
                            bleed = bleed,
                            modifier = Modifier.loadAnimation(delayMillis = 120),
                        )
                    }

                    // One bookmark section per feature that's on, each shown once it has bookmarks.
                    // With one section it's just "Bookmarks"; with two, each says what it holds.
                    val namesKinds = showsQuran && showsHisn
                    val ayahs = bookmarkViewModel.bookmarks
                    if (showsQuran && ayahs.isNotEmpty()) {
                        BookmarksSection(
                            title = stringResource(if (namesKinds) R.string.bookmark_list_saved_title else R.string.bookmark_list_header_title),
                            seeAllLabel = stringResource(R.string.home_see_all_bookmarks_accessibility),
                            seeMoreLabel = stringResource(R.string.home_see_more_bookmarks_accessibility),
                            items = ayahs,
                            onOpenList = onOpenBookmarks,
                            bleed = bleed,
                            modifier = Modifier.loadAnimation(delayMillis = 160),
                        ) { item, cardModifier ->
                            QuickAccessSurahCard(
                                surah = item.surah,
                                onClick = { onSelectSurah(item.bookmark.surahNumber, item.surah.englishName, item.bookmark.numberInSurah) },
                                detail = stringResource(R.string.bookmark_list_subtitle, item.bookmark.numberInSurah.toString()),
                                illustration = Illustration.bookmark,
                                width = 142.dp,
                                modifier = cardModifier,
                            )
                        }
                    }
                    val duas = if (showsHisn) hisnViewModel.bookmarkedDuas else emptyList()
                    if (duas.isNotEmpty()) {
                        BookmarksSection(
                            title = stringResource(if (namesKinds) R.string.hisn_bookmark_list_saved_title else R.string.bookmark_list_header_title),
                            seeAllLabel = stringResource(R.string.home_see_all_hisn_bookmarks_accessibility),
                            seeMoreLabel = stringResource(R.string.home_see_more_hisn_bookmarks_accessibility),
                            items = duas,
                            onOpenList = onOpenHisnBookmarks,
                            bleed = bleed,
                            modifier = Modifier.loadAnimation(delayMillis = 160),
                        ) { item, cardModifier ->
                            HisnBookmarkCard(
                                item = item,
                                onClick = {
                                    hisnViewModel.focusedDuaId = item.dua.id
                                    onSelectHisnChapter(item.chapter.id)
                                },
                                modifier = cardModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateHeader(showsGreeting: Boolean, gregorian: String, hijri: String, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Column(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showsGreeting) {
            Text(
                stringResource(R.string.home_greeting),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(gregorian, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.title)
            Text(hijri, fontSize = 13.sp, color = colors.textGray)
        }
    }
}

@Composable
private fun TodaySection(
    viewModel: HomeViewModel,
    showsPrayer: Boolean,
    showsTracker: Boolean,
    showsQada: Boolean,
    onOpenTracker: () -> Unit,
    onOpenQada: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val qadaManager = LocalAppContainer.current.qadaManager
    val prayerManager = LocalAppContainer.current.prayerManager
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(stringResource(R.string.home_today_title))
        if (showsPrayer) {
            HomePrayerCard(
                schedule = prayerManager.schedule,
                hasPlace = prayerManager.hasPlace,
                isRefreshing = prayerManager.isRefreshing,
                onClick = onOpenPrayerTimes,
            )
        }
        if (showsTracker) {
            HomeTrackerCard(
                completed = viewModel.completedCount,
                total = viewModel.totalCount,
                streak = viewModel.currentStreak,
                level = viewModel.level,
                summary = viewModel.trackerSummary(context),
                onClick = onOpenTracker,
            )
        }
        // Shows under the tracker while Qada fasts are still owed.
        AnimatedVisibility(showsQada, enter = fadeIn(), exit = fadeOut()) {
            HomeQadaCard(
                ledger = qadaManager.ledger,
                daysUntilRamadan = viewModel.daysUntilRamadan,
                onClick = onOpenQada,
            )
        }
    }
}

@Composable
private fun QuickAccessSection(
    surahs: List<SurahListResponse>,
    onSelect: (SurahListResponse) -> Unit,
    bleed: Dp,
    modifier: Modifier = Modifier,
) {
    if (surahs.isEmpty()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(stringResource(R.string.surah_list_quick_access_title))
        QuickAccessSurahRow(surahs = surahs, onSelect = onSelect, horizontalInset = RowInset, bleed = bleed)
    }
}

/** A bookmark section: a row of up to five cards, then a "See more" card when there are more. */
@Composable
private fun <T> BookmarksSection(
    title: String,
    seeAllLabel: String,
    seeMoreLabel: String,
    items: List<T>,
    onOpenList: () -> Unit,
    bleed: Dp,
    modifier: Modifier = Modifier,
    card: @Composable (item: T, cardModifier: Modifier) -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(title = title, seeAllLabel = seeAllLabel, onSeeAll = onOpenList)
        SidewaysRow(bleed) {
            items.take(MAX_BOOKMARKS).forEach { card(it, Modifier.fillMaxHeight()) }
            if (items.size > MAX_BOOKMARKS) {
                HomeSeeMoreCard(onClick = onOpenList, label = seeMoreLabel, modifier = Modifier.width(110.dp))
            }
        }
    }
}

/**
 * A sideways-scrolling row whose cards share the tallest card's height. On tablets it scrolls
 * into the [bleed] space beside the column instead of being cut off at the column's edge.
 */
@Composable
private fun SidewaysRow(bleed: Dp, content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalBleed(bleed)
            .horizontalScroll(rememberScrollState())
            .height(IntrinsicSize.Max)
            .padding(horizontal = RowInset + bleed),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}

