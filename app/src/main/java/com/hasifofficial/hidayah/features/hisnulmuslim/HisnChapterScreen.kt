package com.hasifofficial.hidayah.features.hisnulmuslim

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.ReadingBook
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnChapter
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnDuaRow
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnErrorState
import com.hasifofficial.hidayah.features.hisnulmuslim.components.HisnLanguageButton
import com.hasifofficial.hidayah.features.quran.components.QuranEmptyState
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.ReadingSettingsSheet
import com.hasifofficial.hidayah.shared.ui.forms.rememberReadingPreferences
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.reader.ReaderHeaderCard
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts

/**
 * One Hisnul Muslim chapter: its du'as laid out like ayahs in the Quran reader, each with its
 * narration reference. Opens at the du'a in [HisnulMuslimViewModel.focusedDuaId] when a bookmark set it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisnChapterScreen(chapterId: Int, onOpenSettings: () -> Unit, onBack: (() -> Unit)?) {
    val viewModel = rememberHisnulMuslimViewModel()
    val preferences = rememberReadingPreferences(ReadingBook.HISN)
    val colors = AppColors.current
    var showingReadingSettings by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(viewModel) {
        viewModel.loadIfNeeded()
        viewModel.refreshBookmarks()
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = colors.appBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.hisn_chapter_number_format, chapterId),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showingReadingSettings = true }) {
                        Icon(
                            SymbolIcon.vector("textformat.size"),
                            contentDescription = stringResource(R.string.quran_reading_settings_title),
                        )
                    }
                    SettingsButton(onOpenSettings)
                },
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
        val chapter = viewModel.chapter(chapterId)
        when {
            viewModel.loadError != null -> HisnErrorState(onRetry = viewModel::retry, modifier = contentModifier)
            chapter != null -> ChapterContent(
                viewModel = viewModel,
                chapter = chapter,
                arabicFontSize = preferences.arabicFontSize,
                showTranslation = preferences.showTranslation,
                modifier = contentModifier,
            )
            viewModel.isLoaded -> QuranEmptyState(
                title = stringResource(R.string.hisn_chapter_missing),
                description = "",
                illustration = Illustration.quranClosed,
                modifier = contentModifier,
            )
        }
    }

    if (showingReadingSettings) {
        ReadingSettingsSheet(onDismiss = { showingReadingSettings = false }, book = ReadingBook.HISN, preferences = preferences)
    }
}

@Composable
private fun ChapterContent(
    viewModel: HisnulMuslimViewModel,
    chapter: HisnChapter,
    arabicFontSize: Float,
    showTranslation: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val listState = rememberLazyListState()

    // Opens at the du'a whose bookmark was tapped, once. Index 0 is the header card.
    // Beside the bookmark list another du'a of the same chapter can be tapped while it is open.
    LaunchedEffect(chapter.id) {
        snapshotFlow { viewModel.focusedDuaId }.collect { id ->
            val index = chapter.duas.indexOfFirst { it.id == id }
            // Another chapter's du'a is left for that chapter's reader.
            if (index < 0) return@collect
            viewModel.focusedDuaId = null
            listState.animateScrollToItem(index + 1)
        }
    }

    LazyColumn(modifier, state = listState, contentPadding = PaddingValues(bottom = 32.dp)) {
        item(key = "header") {
            ReaderHeaderCard(
                icon = AppFeature.HISN.icon,
                illustration = AppFeature.HISN.illustration,
                label = stringResource(R.string.hisn_chapter_label_format, chapter.id),
                title = chapter.title,
                modifier = Modifier.loadAnimation(offset = 16.dp),
            ) {
                if (chapter.arabicTitle.isNotEmpty()) {
                    Text(
                        chapter.arabicTitle,
                        fontFamily = AppFonts.kitab,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = colors.lightGreen,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HisnLanguageButton(viewModel)
            }
        }
        itemsIndexed(chapter.duas, key = { _, dua -> dua.id }) { index, dua ->
            HisnDuaRow(
                dua = dua,
                number = index + 1,
                arabicFontSize = arabicFontSize,
                showTranslation = showTranslation,
                shareText = viewModel.shareText(dua, chapter),
                isBookmarked = viewModel.isBookmarked(dua),
                onToggleBookmark = { viewModel.toggleBookmark(dua, chapter) },
                modifier = Modifier.loadAnimation(delayMillis = minOf(index * 20, 300)),
            )
        }
    }
}
