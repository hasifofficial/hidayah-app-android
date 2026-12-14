package com.hasifofficial.hidayah.features.hisnulmuslim

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnBookmarkRow
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnErrorState
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnPlaceholder
import com.hasifofficial.hidayah.features.quran.components.QuranEmptyState
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The bookmarked Hisnul Muslim du'as, newest first, opened from the bookmark button on the
 * chapter list like the Quran's bookmark list.
 *
 * @param onSelect opens the du'a's chapter; `focusedDuaId` is already set, so it scrolls to the du'a.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisnBookmarkListScreen(onSelect: (chapterId: Int) -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    val viewModel = rememberHisnulMuslimViewModel()
    val colors = AppColors.current

    LifecycleResumeEffect(viewModel) {
        viewModel.loadIfNeeded()
        viewModel.refreshBookmarks()
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = colors.appBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.hisn_bookmark_list_header_title),
                onBack = onBack,
                actions = { SettingsButton(onOpenSettings) },
            )
        },
    ) { padding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .consumeWindowInsets(padding)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = HisnMaxWidth)
        val bookmarks = viewModel.bookmarkedDuas
        when {
            viewModel.loadError != null -> HisnErrorState(onRetry = viewModel::retry, modifier = contentModifier)
            !viewModel.isLoaded -> HisnPlaceholder(contentModifier)
            bookmarks.isEmpty() -> QuranEmptyState(
                title = stringResource(R.string.hisn_bookmark_list_empty_title),
                description = stringResource(R.string.hisn_bookmark_list_empty_subtitle),
                illustration = Illustration.bookmark,
                modifier = contentModifier,
            )
            else -> LazyColumn(contentModifier, contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)) {
                item(key = "summary") {
                    Summary(count = bookmarks.size, modifier = Modifier.loadAnimation().padding(bottom = 6.dp))
                }
                itemsIndexed(bookmarks, key = { _, item -> item.id }) { index, item ->
                    HisnBookmarkRow(
                        item = item,
                        onClick = {
                            viewModel.focusedDuaId = item.dua.id
                            onSelect(item.chapter.id)
                        },
                        modifier = Modifier.loadAnimation(delayMillis = minOf(index * 25, 300), offset = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Summary(count: Int, modifier: Modifier = Modifier) {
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
                stringResource(R.string.hisn_bookmark_list_saved_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                if (count == 1) {
                    stringResource(R.string.hisn_bookmark_list_count_one)
                } else {
                    stringResource(R.string.hisn_bookmark_list_count_format, count)
                },
                fontSize = 12.sp,
                color = colors.textGray,
            )
        }
    }
}
