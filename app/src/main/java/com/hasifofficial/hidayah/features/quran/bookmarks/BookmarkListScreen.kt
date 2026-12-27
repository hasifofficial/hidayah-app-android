package com.hasifofficial.hidayah.features.quran.bookmarks

import com.hasifofficial.hidayah.shared.ui.components.openRow
import com.hasifofficial.hidayah.shared.ui.components.LocalOpenReading
import androidx.compose.runtime.LaunchedEffect
import com.hasifofficial.hidayah.app.navigation.AppRoute
import com.hasifofficial.hidayah.app.LocalAppContainer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.features.quran.components.QuranEmptyState
import com.hasifofficial.hidayah.features.quran.components.QuranListLoadingState
import com.hasifofficial.hidayah.features.quran.components.SurahListRowView
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** Saved ayahs. Re-reads the bookmarks each time it is shown. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkListScreen(
    onSelect: (surahNumber: Int, title: String?, ayah: Int) -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit,
) {
    val viewModel = rememberBookmarkListViewModel()
    val colors = AppColors.current

    // Runs when the screen appears, and again when returning from the reader or the background.
    LifecycleResumeEffect(viewModel) {
        viewModel.loadIfNeeded()
        onPauseOrDispose { }
    }

    // Marks can change in the surah open beside the list.
    val marksVersion = LocalAppContainer.current.store.quranMarksVersion
    LaunchedEffect(marksVersion) { viewModel.loadIfNeeded() }

    Scaffold(
        containerColor = colors.appBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.bookmark_list_header_title),
                onBack = onBack,
                actions = { SettingsButton(onOpenSettings) },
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
            if (viewModel.isLoading && viewModel.bookmarks.isEmpty()) {
                QuranListLoadingState()
            } else {
                PullToRefreshBox(
                    isRefreshing = viewModel.isRefreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (viewModel.bookmarks.isEmpty()) {
                        QuranEmptyState(
                            title = stringResource(R.string.bookmark_list_empty_list_title),
                            description = stringResource(R.string.bookmark_list_empty_list_subtitle),
                            illustration = Illustration.bookmark,
                        )
                    } else {
                        BookmarkGrid(viewModel.bookmarks, onSelect)
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkGrid(
    bookmarks: List<BookmarkedSurah>,
    onSelect: (surahNumber: Int, title: String?, ayah: Int) -> Unit,
) {
    val openReading = LocalOpenReading.current as? AppRoute.SurahDetail
    LazyVerticalGrid(
        columns = GridCells.Fixed(1),
        modifier = Modifier
            .fillMaxSize()
            // One centred column on every screen size, like the other lists.
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
    ) {
        item(key = "summary", span = { GridItemSpan(maxLineSpan) }) {
            BookmarkSummary(
                count = bookmarks.size,
                modifier = Modifier.loadAnimation().padding(bottom = 6.dp),
            )
        }
        itemsIndexed(bookmarks, key = { _, item -> item.id }) { index, item ->
            SurahListRowView(
                title = item.surah.englishName.orEmpty(),
                subtitle = stringResource(R.string.bookmark_list_subtitle, item.bookmark.numberInSurah.toString()),
                arabicTitle = item.surah.name.orEmpty(),
                surahNumber = item.surah.number,
                badgeIllustration = Illustration.bookmark,
                onClick = {
                    onSelect(item.bookmark.surahNumber, item.surah.englishName, item.bookmark.numberInSurah)
                },
                modifier = Modifier.loadAnimation(delayMillis = minOf(index * 25, 300), offset = 10.dp).openRow(
                    openReading != null && openReading.surahNumber == item.bookmark.surahNumber &&
                        openReading.bookmarkedAyah == item.bookmark.numberInSurah,
                ),
            )
        }
    }
}

@Composable
private fun BookmarkSummary(count: Int, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(colors.lightGreen.copy(alpha = 0.14f), colors.backgroundGray)), shape)
            .border(1.dp, colors.lightGreen.copy(alpha = 0.16f), shape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IllustrationImage(Illustration.bookmark, size = 48.dp)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                stringResource(R.string.bookmark_list_saved_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.bookmark_list_count_format, count), fontSize = 12.sp, color = colors.textGray)
        }
    }
}
