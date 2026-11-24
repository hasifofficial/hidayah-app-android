package com.hasifofficial.hidayah.features.home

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
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.home.components.HomeBookmarksEmptyState
import com.hasifofficial.hidayah.features.home.components.HomeSectionHeader
import com.hasifofficial.hidayah.features.home.components.HomeSeeMoreCard
import com.hasifofficial.hidayah.features.home.components.HomeShortcutRow
import com.hasifofficial.hidayah.features.home.components.HomeTrackerCard
import com.hasifofficial.hidayah.features.quran.bookmarks.BookmarkedSurah
import com.hasifofficial.hidayah.features.quran.bookmarks.rememberBookmarkListViewModel
import com.hasifofficial.hidayah.features.quran.components.QuickAccessSurahCard
import com.hasifofficial.hidayah.features.quran.list.rememberSurahListViewModel
import com.hasifofficial.hidayah.shared.services.reflection.HomeReflectionModel
import com.hasifofficial.hidayah.shared.services.reflection.TrackerReflection
import com.hasifofficial.hidayah.shared.ui.components.AppGradientBackground
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.isWideLayout
import com.hasifofficial.hidayah.shared.ui.components.sharedViewModel
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** How many bookmarks Home shows; a "See more" card follows when there are more. */
private const val MAX_BOOKMARKS = 5

/** Side space for the sideways rows, so their first card lines up with the other sections. */
private val RowInset = 16.dp

/**
 * The first tab (iOS `HomeView`): today's date, feature shortcuts, the Today section with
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
) {
    val container = LocalAppContainer.current
    val quranViewModel = rememberSurahListViewModel()
    val bookmarkViewModel = rememberBookmarkListViewModel()
    val reflectionModel = sharedViewModel { HomeReflectionModel(TrackerReflection.makeDefault()) }
    val viewModel = viewModel { HomeViewModel(container.taskManager) }
    val shortcuts by rememberHomeShortcuts(container.storage)
    val wide = isWideLayout

    LaunchedEffect(Unit) {
        quranViewModel.loadIfNeeded()
        bookmarkViewModel.loadIfNeeded()
    }
    // iOS refreshes `today` on appear and whenever the app becomes active again.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshToday()
        onPauseOrDispose { }
    }
    val snapshot = viewModel.trackerSnapshot
    LaunchedEffect(snapshot) { reflectionModel.generate(snapshot) }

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
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .verticalScroll(rememberScrollState())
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

                val todaySection = @Composable { modifier: Modifier ->
                    TodaySection(viewModel, reflectionModel.message, onOpenTracker, modifier)
                }
                val quickAccess = @Composable { modifier: Modifier ->
                    QuickAccessSection(
                        surahs = quranViewModel.quickAccessSurahs,
                        onSelect = { onSelectSurah(it.number ?: 0, it.englishName, null) },
                        modifier = modifier,
                    )
                }

                if (wide) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        todaySection(Modifier.weight(1f).loadAnimation(delayMillis = 80))
                        quickAccess(Modifier.weight(1f).loadAnimation(delayMillis = 120))
                    }
                } else {
                    todaySection(Modifier.loadAnimation(delayMillis = 80))
                    quickAccess(Modifier.loadAnimation(delayMillis = 120))
                }

                BookmarksSection(
                    bookmarks = bookmarkViewModel.bookmarks,
                    wide = wide,
                    onOpenBookmarks = onOpenBookmarks,
                    onSelect = { onSelectSurah(it.bookmark.surahNumber, it.surah.englishName, it.bookmark.numberInSurah) },
                    modifier = Modifier.loadAnimation(delayMillis = 160),
                )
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
    reflection: String?,
    onOpenTracker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(stringResource(R.string.home_today_title))
        HomeTrackerCard(
            completed = viewModel.completedCount,
            total = viewModel.totalCount,
            streak = viewModel.currentStreak,
            level = viewModel.level,
            summary = viewModel.trackerSummary(context),
            reflection = reflection,
            onClick = onOpenTracker,
        )
    }
}

@Composable
private fun QuickAccessSection(
    surahs: List<SurahListResponse>,
    onSelect: (SurahListResponse) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (surahs.isEmpty()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(stringResource(R.string.surah_list_quick_access_title))
        SidewaysRow {
            surahs.forEach { surah ->
                QuickAccessSurahCard(surah = surah, onClick = { onSelect(surah) }, modifier = Modifier.fillMaxHeight())
            }
        }
    }
}

@Composable
private fun BookmarksSection(
    bookmarks: List<BookmarkedSurah>,
    wide: Boolean,
    onOpenBookmarks: () -> Unit,
    onSelect: (BookmarkedSurah) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            title = stringResource(R.string.bookmark_list_header_title),
            seeAllLabel = stringResource(R.string.home_see_all_bookmarks_accessibility),
            onSeeAll = if (bookmarks.isEmpty()) null else onOpenBookmarks,
        )
        val shown = bookmarks.take(MAX_BOOKMARKS)
        val hasMore = bookmarks.size > MAX_BOOKMARKS
        val card = @Composable { item: BookmarkedSurah, cardModifier: Modifier, width: Dp ->
            QuickAccessSurahCard(
                surah = item.surah,
                onClick = { onSelect(item) },
                detail = stringResource(R.string.bookmark_list_subtitle, item.bookmark.numberInSurah.toString()),
                illustration = Illustration.bookmark,
                width = width,
                modifier = cardModifier,
            )
        }
        when {
            bookmarks.isEmpty() -> HomeBookmarksEmptyState()
            wide -> BookmarkGrid(shown.size + if (hasMore) 1 else 0) { index, cellModifier ->
                if (index < shown.size) {
                    card(shown[index], cellModifier, Dp.Unspecified)
                } else {
                    HomeSeeMoreCard(onClick = onOpenBookmarks, modifier = cellModifier)
                }
            }
            else -> SidewaysRow {
                shown.forEach { card(it, Modifier.fillMaxHeight(), 142.dp) }
                if (hasMore) HomeSeeMoreCard(onClick = onOpenBookmarks, modifier = Modifier.width(110.dp))
            }
        }
    }
}

/** A sideways-scrolling row whose cards share the tallest card's height. */
@Composable
private fun SidewaysRow(content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .height(IntrinsicSize.Max)
            .padding(horizontal = RowInset),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}

/** Lays [count] cells out in rows of equal-width, equal-height cards that fill the width. */
@Composable
private fun BookmarkGrid(count: Int, cell: @Composable (index: Int, modifier: Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = RowInset)) {
        val columns = (maxWidth / 180.dp).toInt().coerceIn(2, 6)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            (0 until count).chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { index -> cell(index, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
