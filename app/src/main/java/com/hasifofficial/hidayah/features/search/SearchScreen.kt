package com.hasifofficial.hidayah.features.search

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.featureflags.FeatureAvailability
import com.hasifofficial.hidayah.core.featureflags.LocalFeatureAvailability
import com.hasifofficial.hidayah.core.mathurat.MathuratEntry
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.quran.bookmarks.BookmarkedSurah
import com.hasifofficial.hidayah.features.mathurat.displayTitle
import com.hasifofficial.hidayah.features.quran.components.QuranEmptyState
import com.hasifofficial.hidayah.features.quran.components.QuranListLoadingState
import com.hasifofficial.hidayah.features.quran.components.SurahListRowView
import com.hasifofficial.hidayah.features.quran.components.surahListSubtitle
import com.hasifofficial.hidayah.features.quran.notes.QuranNoteItem
import com.hasifofficial.hidayah.features.quran.notes.QuranNoteRow
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The Search tab: a large title with a
 * pinned search field, then matching bookmarks, notes, surahs and Al-Mathurat entries.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onSelectSurah: (surahNumber: Int, title: String?, bookmarkedAyah: Int?) -> Unit,
    onSelectMathurat: (order: Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val viewModel = rememberSearchViewModel()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val results = SearchResultLists.of(viewModel, LocalFeatureAvailability.current)

    LaunchedEffect(Unit) { viewModel.loadIfNeeded() }

    // Plain background; only Home and Tasbih use the green gradient.
    Box(Modifier.fillMaxSize().background(AppColors.current.appBackground)) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    AppTopBar(
                        title = stringResource(R.string.search_header_title),
                        large = true,
                        scrollBehavior = scrollBehavior,
                        actions = { SettingsButton(onOpenSettings) },
                    )
                    SearchField(
                        query = viewModel.keyword,
                        onQueryChange = viewModel::updateKeyword,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            // Same centred 760dp column as the results (and the other tablet screens).
                            .fillMaxWidth()
                            .wrapContentWidth(Alignment.CenterHorizontally)
                            .widthIn(max = 760.dp)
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
                .widthIn(max = 760.dp)
            when {
                viewModel.isLoading && viewModel.surahList.isEmpty() -> QuranListLoadingState(contentModifier)
                viewModel.isKeywordEmpty || results.isEmpty -> QuranEmptyState(
                    title = stringResource(R.string.surah_list_search_empty_title),
                    description = stringResource(R.string.surah_list_search_empty_subtitle),
                    illustration = Illustration.search,
                    modifier = contentModifier,
                )
                else -> SearchResults(
                    results = results,
                    onSelectSurah = onSelectSurah,
                    onSelectMathurat = onSelectMathurat,
                    modifier = contentModifier,
                )
            }
        }
    }
}

/** A Material 3 search input with a magnifier and a clear button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    val colors = AppColors.current
    Box(modifier.fillMaxWidth()) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.lightGreen.copy(alpha = 0.12f), SearchBarDefaults.inputFieldShape),
            placeholder = { Text(stringResource(R.string.search_textfield_placeholder), maxLines = 1) },
            leadingIcon = { Icon(SymbolIcon.vector("magnifyingglass"), contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(SymbolIcon.vector("xmark.circle.fill"), contentDescription = stringResource(R.string.search_clear_accessibility))
                    }
                }
            },
            singleLine = true,
            shape = SearchBarDefaults.inputFieldShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.backgroundGray,
                unfocusedContainerColor = colors.backgroundGray,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = colors.lightGreen,
                focusedLeadingIconColor = colors.textGray,
                unfocusedLeadingIconColor = colors.textGray,
                // textGray, not placeholderGray: that one is the faint shimmer colour, too light for text.
                focusedPlaceholderColor = colors.textGray,
                unfocusedPlaceholderColor = colors.textGray,
            ),
        )
    }
}

/** The search results, only from features the feature flags leave on. */
private data class SearchResultLists(
    val bookmarks: List<BookmarkedSurah>,
    val notes: List<QuranNoteItem>,
    val surahs: List<SurahListResponse>,
    val mathurat: List<MathuratEntry>,
) {
    val isEmpty: Boolean get() = bookmarks.isEmpty() && notes.isEmpty() && surahs.isEmpty() && mathurat.isEmpty()

    companion object {
        fun of(viewModel: SearchViewModel, availability: FeatureAvailability): SearchResultLists {
            val showsQuran = availability.isEnabled(AppFeature.QURAN)
            return SearchResultLists(
                bookmarks = if (showsQuran) viewModel.filteredBookmarkedSurahs else emptyList(),
                notes = if (showsQuran) viewModel.filteredNotes else emptyList(),
                surahs = if (showsQuran) viewModel.filteredSurahList else emptyList(),
                mathurat = if (availability.isEnabled(AppFeature.MATHURAT)) viewModel.filteredMathurat else emptyList(),
            )
        }
    }
}

@Composable
private fun SearchResults(
    results: SearchResultLists,
    onSelectSurah: (surahNumber: Int, title: String?, bookmarkedAyah: Int?) -> Unit,
    onSelectMathurat: (order: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Rows carry their own 16dp side padding, so the grid adds none.
    // One column on every screen size, like the other lists.
    LazyVerticalGrid(
        columns = GridCells.Fixed(1),
        modifier = modifier,
        contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
    ) {
        if (results.bookmarks.isNotEmpty()) {
            sectionHeader("bookmarks", R.string.search_bookmarked_surah_section_title)
            items(results.bookmarks, key = { "b-${it.id}" }) { item ->
                SurahListRowView(
                    title = item.surah.englishName.orEmpty(),
                    subtitle = stringResource(R.string.bookmark_list_subtitle, item.bookmark.numberInSurah.toString()),
                    arabicTitle = item.surah.name.orEmpty(),
                    surahNumber = item.surah.number,
                    onClick = {
                        onSelectSurah(item.bookmark.surahNumber, item.surah.englishName, item.bookmark.numberInSurah)
                    },
                )
            }
        }
        if (results.notes.isNotEmpty()) {
            sectionHeader("notes", R.string.search_note_section_title)
            items(results.notes, key = { "n-${it.id}" }) { item ->
                QuranNoteRow(
                    item = item,
                    onClick = { onSelectSurah(item.note.surahNumber, item.surahName, item.note.numberInSurah) },
                )
            }
        }
        if (results.surahs.isNotEmpty()) {
            sectionHeader("surahs", R.string.search_surah_section_title)
            items(results.surahs, key = { "s-${it.number}" }) { surah ->
                SurahListRowView(
                    title = surah.englishName.orEmpty(),
                    subtitle = surahListSubtitle(surah),
                    arabicTitle = surah.name.orEmpty(),
                    surahNumber = surah.number,
                    onClick = { surah.number?.let { onSelectSurah(it, surah.englishName, null) } },
                )
            }
        }
        if (results.mathurat.isNotEmpty()) {
            sectionHeader("mathurat", R.string.search_mathurat_section_title)
            items(results.mathurat, key = { "m-${it.id}" }) { entry ->
                SurahListRowView(
                    title = entry.displayTitle(context),
                    subtitle = entry.translation,
                    arabicTitle = "",
                    badgeText = entry.order.toString(),
                    onClick = { onSelectMathurat(entry.order) },
                )
            }
        }
    }
}

private fun LazyGridScope.sectionHeader(key: String, titleRes: Int) {
    item(key = "header-$key", span = { GridItemSpan(maxLineSpan) }) {
        Text(
            stringResource(titleRes),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.current.title,
            modifier = Modifier
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp)
                .semantics { heading() },
        )
    }
}
