package com.hasifofficial.hidayah.features.hisnulmuslim

import com.hasifofficial.hidayah.shared.ui.components.openRow
import com.hasifofficial.hidayah.shared.ui.components.LocalOpenReading
import com.hasifofficial.hidayah.app.navigation.AppRoute
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnChapterRow
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnErrorState
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnLanguageButton
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnPlaceholder
import com.hasifofficial.hidayah.features.quran.components.QuranEmptyState
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.SearchField
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.reader.ReaderHeaderCard
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** The reading column's widest size on tablets. */
internal val HisnMaxWidth = 760.dp

/** The Hisnul Muslim chapters, searchable by number, title or du'a translation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisnulMuslimScreen(
    onSelectChapter: (chapterId: Int) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)?,
) {
    val viewModel = rememberHisnulMuslimViewModel()
    val colors = AppColors.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    LifecycleResumeEffect(viewModel) {
        viewModel.loadIfNeeded()
        viewModel.refreshBookmarks()
        onPauseOrDispose { }
    }

    val openReading = LocalOpenReading.current

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.appBackground,
        topBar = {
            Column {
                AppTopBar(
                    title = stringResource(R.string.hisn_header_title),
                    onBack = onBack,
                    large = true,
                    scrollBehavior = scrollBehavior,
                    actions = {
                        IconButton(onClick = onOpenBookmarks) {
                            Icon(
                                SymbolIcon.vector("bookmark"),
                                contentDescription = stringResource(R.string.hisn_bookmark_list_header_title),
                            )
                        }
                        SettingsButton(onOpenSettings)
                    },
                )
                SearchField(
                    query = viewModel.searchText,
                    onQueryChange = { viewModel.searchText = it },
                    placeholder = stringResource(R.string.hisn_search_prompt),
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .fillMaxWidth()
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = HisnMaxWidth)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp),
                )
            }
        },
    ) { padding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .consumeWindowInsets(padding)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = HisnMaxWidth)
        val chapters = viewModel.filteredChapters
        when {
            viewModel.loadError != null -> HisnErrorState(onRetry = viewModel::retry, modifier = contentModifier)
            !viewModel.isLoaded -> HisnPlaceholder(contentModifier)
            chapters.isEmpty() -> QuranEmptyState(
                title = stringResource(R.string.hisn_search_empty_title),
                description = stringResource(R.string.hisn_search_empty_subtitle),
                illustration = Illustration.search,
                modifier = contentModifier,
            )
            else -> LazyColumn(contentModifier, contentPadding = PaddingValues(bottom = 32.dp)) {
                if (viewModel.searchText.isBlank()) {
                    item(key = "header") {
                        ReaderHeaderCard(
                            icon = AppFeature.HISN.icon,
                            illustration = AppFeature.HISN.illustration,
                            label = stringResource(R.string.hisn_header_label),
                            title = stringResource(R.string.hisn_header_title),
                            outerPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                            modifier = Modifier.loadAnimation(),
                        ) {
                            Text(stringResource(R.string.hisn_about), fontSize = 13.sp, lineHeight = 19.sp, color = colors.textGray)
                            HisnLanguageButton(viewModel)
                        }
                    }
                }
                itemsIndexed(chapters, key = { _, chapter -> chapter.id }) { index, chapter ->
                    HisnChapterRow(
                        chapter = chapter,
                        onClick = { onSelectChapter(chapter.id) },
                        modifier = Modifier.loadAnimation(delayMillis = minOf(index * 25, 300), offset = 10.dp)
                            .openRow(openReading == AppRoute.HisnChapter(chapter.id)),
                    )
                }
            }
        }
    }
}
