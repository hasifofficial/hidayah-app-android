package com.hasifofficial.hidayah.features.quran.list

import com.hasifofficial.hidayah.shared.ui.components.openRow
import com.hasifofficial.hidayah.shared.ui.components.LocalOpenReading
import com.hasifofficial.hidayah.app.navigation.AppRoute
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.features.quran.components.ContinueReadingCard
import com.hasifofficial.hidayah.features.quran.components.LocalQuickAccessSurahNumbers
import com.hasifofficial.hidayah.features.quran.components.QuickAccessSurahRow
import com.hasifofficial.hidayah.features.quran.components.QuranEmptyState
import com.hasifofficial.hidayah.features.quran.components.QuranListLoadingState
import com.hasifofficial.hidayah.features.quran.components.SurahListRowView
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.columnSideSpace
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * All 114 surahs: a Quick Access row, then every surah. Phones show one
 * column; wide screens show it beside the open surah.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahListScreen(
    onSelectSurah: (surahNumber: Int, title: String?) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenLastRead: (surahNumber: Int, title: String?, ayah: Int) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)?,
) {
    val viewModel = rememberSurahListViewModel()
    val colors = AppColors.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val select = { surah: SurahListResponse, fallback: Int ->
        onSelectSurah(surah.number ?: fallback, surah.englishName)
    }

    LaunchedEffect(Unit) { viewModel.loadIfNeeded() }

    // The reader moves the last-read position along; re-read it each time the list shows again.
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshLastRead()
        onPauseOrDispose { }
    }

    // Beside a surah the list never reappears, so catch up when another one opens.
    val openReading = LocalOpenReading.current
    LaunchedEffect(openReading) { viewModel.refreshLastRead() }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.appBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.surah_list_header_title),
                onBack = onBack,
                large = true,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = onOpenBookmarks) {
                        Icon(SymbolIcon.vector("bookmark"), contentDescription = stringResource(R.string.bookmark_list_header_title))
                    }
                    IconButton(onClick = onOpenNotes) {
                        Icon(SymbolIcon.vector("note.text"), contentDescription = stringResource(R.string.quran_note_list_header_title))
                    }
                    SettingsButton(onOpenSettings)
                },
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            when {
                viewModel.isLoading && viewModel.surahs.isEmpty() -> QuranListLoadingState()
                viewModel.surahs.isEmpty() -> PullToRefreshBox(
                    isRefreshing = viewModel.isRefreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    QuranEmptyState(
                        title = stringResource(R.string.surah_list_empty_list_title),
                        description = stringResource(R.string.surah_list_empty_list_subtitle),
                        illustration = Illustration.quranClosed,
                    )
                }
                else -> PullToRefreshBox(
                    isRefreshing = viewModel.isRefreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    SurahGrid(
                        viewModel = viewModel,
                        onSelect = select,
                        onOpenLastRead = { lastRead ->
                            lastRead.surah.number?.let {
                                onOpenLastRead(it, lastRead.surah.englishName, lastRead.position.numberInSurah)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SurahGrid(
    viewModel: SurahListViewModel,
    onSelect: (SurahListResponse, Int) -> Unit,
    onOpenLastRead: (LastReadSurah) -> Unit,
) {
    val surahs = viewModel.surahs
    val openReading = LocalOpenReading.current as? AppRoute.SurahDetail
    val quickAccessNumbers = LocalQuickAccessSurahNumbers.current
    val gridState = rememberLazyGridState()
    // A lazy grid keeps the first visible item in place when one is inserted above it, so the
    // Continue reading card would appear off screen. Bring it in when the list was at the top.
    val hasLastRead = viewModel.lastRead != null
    LaunchedEffect(hasLastRead) {
        if (hasLastRead && gridState.firstVisibleItemIndex == 1 && gridState.firstVisibleItemScrollOffset == 0) {
            gridState.scrollToItem(0)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // One centred column on every screen size, like the other lists. The grid itself spans the
        // screen and centres the column with side padding, so Quick Access can scroll into that space.
        // Rows carry their own 16dp side padding on top.
        val side = columnSideSpace(maxWidth)
        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = side, end = side, top = 8.dp, bottom = 32.dp),
        ) {
            viewModel.lastRead?.let { lastRead ->
                item(key = "last-read", span = { GridItemSpan(maxLineSpan) }) {
                    ContinueReadingCard(
                        lastRead = lastRead,
                        onClick = { onOpenLastRead(lastRead) },
                        modifier = Modifier.loadAnimation().padding(bottom = 12.dp),
                    )
                }
            }
            val quick = viewModel.quickAccessSurahs(quickAccessNumbers)
            if (quick.isNotEmpty()) {
                item(key = "quick", span = { GridItemSpan(maxLineSpan) }) {
                    QuickAccessSection(
                        surahs = quick,
                        onSelect = { onSelect(it, 0) },
                        horizontalInset = 16.dp,
                        bleed = side,
                        modifier = Modifier.loadAnimation().padding(bottom = 10.dp),
                    )
                }
            }
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                ListHeader(
                    count = surahs.size,
                    modifier = Modifier
                        .loadAnimation(delayMillis = 50)
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 6.dp),
                )
            }
            itemsIndexed(surahs, key = { index, surah -> surah.number ?: -index - 1 }) { index, surah ->
                SurahListRowView(
                    surah = surah,
                    fallbackNumber = index + 1,
                    onClick = { onSelect(surah, index + 1) },
                    modifier = Modifier.loadAnimation(delayMillis = minOf(index * 25, 300), offset = 10.dp)
                        .openRow(openReading != null && openReading.surahNumber == surah.number),
                )
            }
        }
    }
}

@Composable
private fun QuickAccessSection(
    surahs: List<SurahListResponse>,
    onSelect: (SurahListResponse) -> Unit,
    horizontalInset: Dp,
    bleed: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(R.string.surah_list_quick_access_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            modifier = Modifier.padding(horizontal = horizontalInset).semantics { heading() },
        )
        QuickAccessSurahRow(surahs = surahs, onSelect = onSelect, horizontalInset = horizontalInset, bleed = bleed)
    }
}

@Composable
private fun ListHeader(count: Int, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Text(
            stringResource(R.string.surah_list_all_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            modifier = Modifier.semantics { heading() }.alignByBaseline(),
        )
        Spacer(Modifier.weight(1f))
        Text(
            stringResource(R.string.surah_list_count_format, count),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textGray,
            modifier = Modifier.alignByBaseline(),
        )
    }
}
