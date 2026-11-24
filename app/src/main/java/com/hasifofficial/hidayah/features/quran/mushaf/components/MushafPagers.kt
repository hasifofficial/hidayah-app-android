package com.hasifofficial.hidayah.features.quran.mushaf.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.core.models.quran.MushafLayout
import com.hasifofficial.hidayah.features.quran.mushaf.MushafViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop

/**
 * Keeps a pager and the view model in step: a settled swipe records the page, and a jump from
 * the navigator (a new [target]) moves the pager without turning through the pages between.
 */
@Composable
private fun PagerSync(state: PagerState, target: Int, onSettled: (Int) -> Unit) {
    val currentOnSettled by rememberUpdatedState(onSettled)
    LaunchedEffect(state) {
        snapshotFlow { state.settledPage }.distinctUntilChanged().drop(1).collect { currentOnSettled(it) }
    }
    LaunchedEffect(state, target) {
        if (state.settledPage != target && !state.isScrollInProgress) state.scrollToPage(target)
    }
}

/** One page per screen, swiped right to left: page 1 on the right, the next page coming in from the left. */
@Composable
fun MushafPagePager(
    layout: MushafLayout,
    viewModel: MushafViewModel,
    onToggleBookmark: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val size = DpSize(maxWidth, maxHeight)
        val pagerState = rememberPagerState(initialPage = viewModel.currentPage - 1) { layout.pageCount }
        PagerSync(pagerState, viewModel.currentPage - 1) { viewModel.onPageSettled(it + 1) }

        // An RTL pager puts index 0 on the right, like a printed Mushaf.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { it + 1 },
                modifier = Modifier.fillMaxSize(),
            ) { index ->
                MushafFramedPage(
                    page = index + 1,
                    size = size,
                    viewModel = viewModel,
                    onToggleBookmark = onToggleBookmark,
                )
            }
        }
    }
}

/**
 * One spread per screen, the odd page on the right. The position is the spread's first page, so
 * folding back to one page keeps the place.
 */
@Composable
fun MushafSpreadPager(
    layout: MushafLayout,
    viewModel: MushafViewModel,
    onToggleBookmark: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val size = DpSize(maxWidth, maxHeight)
        val starts = layout.spreadStarts
        val target = (layout.spreadStart(viewModel.currentPage) - 1) / 2
        val pagerState = rememberPagerState(initialPage = target) { starts.size }
        PagerSync(pagerState, target) { viewModel.onPageSettled(starts[it]) }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { starts[it] },
                modifier = Modifier.fillMaxSize(),
            ) { index ->
                MushafSpreadView(
                    pages = layout.spreadPages(starts[index]),
                    size = size,
                    viewModel = viewModel,
                    onToggleBookmark = onToggleBookmark,
                )
            }
        }
    }
}

/** Wider pages than this are taller than any screen; on a tablet the page stays a readable size and centres. */
private val maxScrollingPageWidth = 620.dp

/** Pages one under another, each as wide as the screen allows. */
@Composable
fun MushafVerticalPager(
    layout: MushafLayout,
    viewModel: MushafViewModel,
    onToggleBookmark: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = minOf(maxWidth, maxScrollingPageWidth)
        val pageSize = DpSize(width, MushafPageMetrics.height(width))
        val target = viewModel.currentPage - 1
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = target)

        LaunchedEffect(listState) {
            snapshotFlow { listState.firstVisibleItemIndex }.distinctUntilChanged().drop(1)
                .collect { viewModel.onPageSettled(it + 1) }
        }
        LaunchedEffect(listState, target) {
            if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != target) {
                listState.scrollToItem(target)
            }
        }

        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            items(layout.pageCount, key = { it + 1 }) { index ->
                Box(Modifier.fillMaxWidth().height(pageSize.height), contentAlignment = Alignment.Center) {
                    MushafFramedPage(
                        page = index + 1,
                        size = pageSize,
                        viewModel = viewModel,
                        onToggleBookmark = onToggleBookmark,
                    )
                }
            }
        }
    }
}
