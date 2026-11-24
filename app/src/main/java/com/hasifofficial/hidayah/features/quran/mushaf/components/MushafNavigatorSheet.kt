package com.hasifofficial.hidayah.features.quran.mushaf.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.quran.MushafLayout
import com.hasifofficial.hidayah.features.quran.mushaf.MushafViewModel
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts
import kotlinx.coroutines.launch

private enum class NavigatorTab(val titleRes: Int) {
    SURAH(R.string.quran_mushaf_tab_surah),
    JUZ(R.string.quran_mushaf_tab_juz),
    PAGE(R.string.quran_mushaf_tab_page),
    BOOKMARKS(R.string.quran_mushaf_tab_bookmarks),
}

/**
 * Getting around the Mushaf. A card says where the reader is; tabs below it offer the surahs, the
 * thirty juz, a page number with a filmstrip, and the bookmarked pages. Choosing anywhere moves
 * the reader there and closes the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafNavigatorSheet(viewModel: MushafViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val colors = AppColors.current
    var tab by rememberSaveable { mutableStateOf(NavigatorTab.SURAH) }

    fun close() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    fun go(move: () -> Unit) {
        move()
        AppHaptics.tap(view)
        close()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.sheetBackground,
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                Text(
                    stringResource(R.string.quran_mushaf_navigator_title),
                    modifier = Modifier.align(Alignment.Center),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.title,
                )
                TextButton(onClick = { close() }, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Text(stringResource(R.string.quran_reading_done), color = colors.lightGreen, fontWeight = FontWeight.SemiBold)
                }
            }

            MushafLocationCard(viewModel, Modifier.padding(horizontal = 16.dp))

            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                NavigatorTab.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = tab == item,
                        onClick = { tab = item },
                        shape = SegmentedButtonDefaults.itemShape(index, NavigatorTab.entries.size),
                        icon = {},
                        label = { Text(stringResource(item.titleRes), maxLines = 1, fontSize = 13.sp) },
                    )
                }
            }

            Box(Modifier.fillMaxWidth().weight(1f)) {
                when (tab) {
                    NavigatorTab.SURAH -> MushafSurahPicker(viewModel) { surah -> go { viewModel.jumpToSurah(surah) } }
                    NavigatorTab.JUZ -> MushafJuzGrid(viewModel) { juz -> go { viewModel.jumpToJuz(juz) } }
                    NavigatorTab.PAGE -> MushafPagePanel(viewModel) { page -> go { viewModel.jumpToPage(page) } }
                    NavigatorTab.BOOKMARKS -> MushafBookmarkedPages(viewModel) { page -> go { viewModel.jumpToPage(page) } }
                }
            }
        }
    }
}

/** Where the reader is: the surah, juz, hizb and page, and how far through the Mushaf that is. */
@Composable
private fun MushafLocationCard(viewModel: MushafViewModel, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val page = viewModel.currentPage
    // The last surah on the page: where one ends and the next begins, the one that starts here.
    val surah = viewModel.surahs(page).lastOrNull() ?: 1
    val progress = if (viewModel.pageCount > 1) (page - 1).toFloat() / (viewModel.pageCount - 1) else 0f
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(colors.lightGreen.copy(alpha = 0.14f), colors.backgroundGray)))
            .border(1.dp, colors.lightGreen.copy(alpha = 0.16f), shape)
            .padding(14.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.quran_mushaf_reading_now).uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colors.lightGreen,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    viewModel.surahs(page).map { surahDisplayName(viewModel, it) }.joinToString(" · "),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    juzAndHizbLabel(viewModel, page) + " · " +
                        stringResource(R.string.quran_mushaf_page_of_format, page, viewModel.pageCount),
                    style = TextStyle(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                    color = colors.textGray,
                )
            }
            Spacer(Modifier.width(4.dp))
            AppFonts.surahNameLigature(surah)?.let {
                Text(it, fontFamily = AppFonts.surahName, fontSize = 44.sp, color = colors.lightGreen, maxLines = 1)
            }
        }
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(colors.lightGreen.copy(alpha = 0.18f))) {
            Box(
                Modifier
                    .fillMaxWidth(progress.coerceIn(0.01f, 1f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.lightGreen),
            )
        }
    }
}

/** "Juz 2 · Hizb 3", or just the juz when the layout has no hizb data. */
@Composable
fun juzAndHizbLabel(viewModel: MushafViewModel, page: Int): String {
    val juz = stringResource(R.string.quran_mushaf_juz_format, viewModel.juz(page))
    val hizb = viewModel.hizb(page) ?: return juz
    return stringResource(R.string.quran_mushaf_juz_hizb_format, juz, hizb)
}

/** The thirty juz as a grid of tiles, each with the page it starts on. */
@Composable
private fun MushafJuzGrid(viewModel: MushafViewModel, onSelect: (Int) -> Unit) {
    val colors = AppColors.current
    val current = viewModel.juz(viewModel.currentPage)
    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(maxOf(viewModel.juzCount, 1)) { index ->
            val juz = index + 1
            val isCurrent = juz == current
            val startPage = viewModel.startPageOfJuz(juz)
            val label = stringResource(R.string.quran_mushaf_juz_format, juz) + ", " +
                stringResource(R.string.quran_mushaf_page_format, startPage)
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCurrent) colors.lightGreen else colors.backgroundGray)
                    .clickable { onSelect(juz) }
                    .semantics(mergeDescendants = true) { contentDescription = label },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val textColor = if (isCurrent) androidx.compose.ui.graphics.Color.White else colors.title
                Text(
                    "$juz",
                    style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = textColor,
                )
                Text(
                    stringResource(R.string.quran_mushaf_page_short_format, startPage),
                    style = TextStyle(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                    color = textColor.copy(alpha = 0.75f),
                )
            }
        }
    }
}

/** A page number to type, above a filmstrip of every page. */
@Composable
private fun MushafPagePanel(viewModel: MushafViewModel, onSelect: (Int) -> Unit) {
    val colors = AppColors.current
    val focus = LocalFocusManager.current
    var pageText by rememberSaveable { mutableStateOf("") }
    var pageError by remember { mutableStateOf<String?>(null) }
    val errorText = stringResource(R.string.quran_mushaf_page_error_format, viewModel.pageCount)
    val fieldLabel = stringResource(R.string.quran_mushaf_page_field)

    fun goToTypedPage() {
        val page = pageText.trim().toIntOrNull()
        if (page == null || page !in 1..viewModel.pageCount) {
            pageError = errorText
            return
        }
        focus.clearFocus()
        onSelect(page)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.backgroundGray)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(SymbolIcon.vector("number"), contentDescription = null, tint = colors.lightGreen, modifier = Modifier.size(18.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (pageText.isEmpty()) {
                        Text(
                            stringResource(R.string.quran_mushaf_page_range_placeholder, viewModel.pageCount),
                            fontSize = 16.sp,
                            color = colors.textGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = pageText,
                        onValueChange = { text ->
                            pageText = text.filter { it.isDigit() }.take(4)
                            pageError = null
                        },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 16.sp, color = colors.title),
                        cursorBrush = SolidColor(colors.lightGreen),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { goToTypedPage() }),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = fieldLabel },
                    )
                }
                Box(
                    Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(colors.lightGreen)
                        .clickable { goToTypedPage() }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.quran_mushaf_go),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = androidx.compose.ui.graphics.Color.White,
                    )
                }
            }
            pageError?.let { Text(it, fontSize = 13.sp, color = MushafRibbonColor) }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.quran_mushaf_nearby_pages).uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textGray,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Filmstrip(viewModel, onSelect)
        }
    }
}

@Composable
private fun Filmstrip(viewModel: MushafViewModel, onSelect: (Int) -> Unit) {
    val count = maxOf(viewModel.pageCount, 1)
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        // Roughly centre the current page: about three thumbnails sit to each side.
        listState.scrollToItem((viewModel.currentPage - 1 - 3).coerceIn(0, count - 1))
    }
    // Page 1 on the right, as the reader pages.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().height(THUMBNAIL_HEIGHT),
        ) {
            items(count, key = { it + 1 }) { index ->
                val page = index + 1
                MushafThumbnail(
                    page = page,
                    isCurrent = page == viewModel.currentPage,
                    isBookmarked = viewModel.isBookmarked(page),
                    viewModel = viewModel,
                    onClick = { onSelect(page) },
                )
            }
        }
    }
}

private val THUMBNAIL_HEIGHT = 104.dp

/** A small page in the navigator's filmstrip. */
@Composable
private fun MushafThumbnail(
    page: Int,
    isCurrent: Boolean,
    isBookmarked: Boolean,
    viewModel: MushafViewModel,
    onClick: () -> Unit,
) {
    val colors = AppColors.current
    var image by remember(page) { mutableStateOf<ImageBitmap?>(viewModel.cachedThumbnail(page)) }
    LaunchedEffect(page) { if (image == null) image = viewModel.thumbnail(page) }
    val label = stringResource(R.string.quran_mushaf_go_to_page_format, page)
    val shape = RoundedCornerShape(4.dp)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            Modifier
                .clickable(onClick = onClick)
                .semantics(mergeDescendants = true) { contentDescription = label },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                Modifier
                    .size(52.dp, 52.dp / MushafPageMetrics.PAGE_ASPECT)
                    .clip(shape)
                    .background(colors.appBackground)
                    .border(
                        if (isCurrent) 2.dp else 0.5.dp,
                        if (isCurrent) colors.lightGreen else colors.textGray.copy(alpha = 0.2f),
                        shape,
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                image?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.title),
                        modifier = Modifier.fillMaxSize().padding(3.dp),
                    )
                }
                if (isBookmarked) {
                    Icon(
                        SymbolIcon.vector("bookmark.fill"),
                        contentDescription = null,
                        tint = MushafRibbonColor,
                        modifier = Modifier.padding(top = 1.dp).size(11.dp),
                    )
                }
            }
            Text(
                "$page",
                style = TextStyle(
                    fontSize = 10.sp,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    fontFeatureSettings = "tnum",
                ),
                color = if (isCurrent) colors.lightGreen else colors.textGray,
            )
        }
    }
}

/** The bookmarked pages, in the same rows as the surah list. */
@Composable
private fun MushafBookmarkedPages(viewModel: MushafViewModel, onSelect: (Int) -> Unit) {
    val pages = viewModel.sortedBookmarkedPages
    val colors = AppColors.current
    if (pages.isEmpty()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IllustrationImage(Illustration.bookmark, Illustration.emptyStateSize)
            Text(
                stringResource(R.string.bookmark_list_empty_list_title).trim(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
            )
            Text(
                stringResource(R.string.bookmark_list_empty_list_subtitle),
                fontSize = 15.sp,
                color = colors.textGray,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    } else {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(pages, key = { it }) { page ->
                val surah = viewModel.surahs(page).firstOrNull() ?: 1
                NavigatorRow(
                    title = surahDisplayName(viewModel, surah),
                    subtitle = stringResource(R.string.quran_mushaf_page_format, page),
                    surahNumber = surah,
                    badge = { IllustrationImage(Illustration.bookmark, 28.dp) },
                    onClick = { onSelect(page) },
                )
            }
        }
    }
}

/** Every surah with its first page, searchable by name or number. */
@Composable
private fun MushafSurahPicker(viewModel: MushafViewModel, onSelect: (Int) -> Unit) {
    val colors = AppColors.current
    var query by rememberSaveable { mutableStateOf("") }
    val trimmed = query.trim()
    val fallbackNames = (1..MushafLayout.SURAH_COUNT).associateWith { surahDisplayName(viewModel, it) }
    val surahs = remember(trimmed, fallbackNames) {
        val all = (1..MushafLayout.SURAH_COUNT).toList()
        when {
            trimmed.isEmpty() -> all
            trimmed.toIntOrNull() != null -> all.filter { it == trimmed.toInt() }
            else -> all.filter { fallbackNames.getValue(it).contains(trimmed, ignoreCase = true) }
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        // Start at the surah being read.
        val current = viewModel.surahs(viewModel.currentPage).firstOrNull() ?: 1
        listState.scrollToItem((current - 1).coerceAtLeast(0))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.backgroundGray)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(SymbolIcon.vector("magnifyingglass"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(18.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(stringResource(R.string.quran_mushaf_surah_search), fontSize = 15.sp, color = colors.textGray, maxLines = 1)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 15.sp, color = colors.title),
                    cursorBrush = SolidColor(colors.lightGreen),
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        SymbolIcon.vector("xmark.circle.fill"),
                        contentDescription = stringResource(R.string.quran_mushaf_clear_search),
                        tint = colors.textGray,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(surahs, key = { it }) { surah ->
                NavigatorRow(
                    title = fallbackNames.getValue(surah),
                    subtitle = stringResource(R.string.quran_mushaf_page_format, viewModel.startPageOfSurah(surah)),
                    surahNumber = surah,
                    badge = {
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(colors.lightGreen.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$surah", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.lightGreen)
                        }
                    },
                    onClick = { onSelect(surah) },
                )
            }
        }
    }
}

/** A surah row like the Quran tab's list: badge, English name and page, calligraphic name on the trailing side. */
@Composable
private fun NavigatorRow(
    title: String,
    subtitle: String,
    surahNumber: Int,
    badge: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val colors = AppColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { badge() }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 13.sp, color = colors.textGray, maxLines = 1)
        }
        AppFonts.surahNameLigature(surahNumber)?.let {
            Text(it, fontFamily = AppFonts.surahName, fontSize = 30.sp, color = colors.title, maxLines = 1)
        }
    }
}
