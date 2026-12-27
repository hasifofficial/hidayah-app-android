package com.hasifofficial.hidayah.features.quran.detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.ReadingBook
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.quran.QuranReadingMode
import com.hasifofficial.hidayah.features.quran.mushaf.MushafScreen
import com.hasifofficial.hidayah.features.quran.notes.QuranNoteCard
import com.hasifofficial.hidayah.shared.services.QuranEditions
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.ReadingPreferences
import com.hasifofficial.hidayah.shared.ui.forms.ReadingSettingsSheet
import com.hasifofficial.hidayah.shared.ui.forms.SelectionSheet
import com.hasifofficial.hidayah.shared.ui.forms.rememberReadingPreferences
import com.hasifofficial.hidayah.shared.ui.loading.ShimmerBar
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.reader.NumberSealBadge
import com.hasifofficial.hidayah.shared.ui.reader.ReaderCircleButton
import com.hasifofficial.hidayah.shared.ui.reader.ReaderCircleIcon
import com.hasifofficial.hidayah.shared.ui.reader.ReaderHeaderCard
import com.hasifofficial.hidayah.shared.ui.reader.ReaderRowDivider
import com.hasifofficial.hidayah.shared.ui.reader.ReaderSelectionButton
import com.hasifofficial.hidayah.shared.ui.reader.ReaderTextBlock
import com.hasifofficial.hidayah.shared.ui.reader.TajweedGuideSheet
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts
import kotlinx.coroutines.flow.distinctUntilChanged

/** The basmala shown in the surah header card. */
private const val BASMALA = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

/** Widest the reading column grows on a tablet. */
private val readingWidth = 760.dp

private enum class DetailSelection { RECITATION, TRANSLATION }

/**
 * Every way into a surah lands here; it shows the ayah list or the
 * Mushaf pages, following the reading mode, and switches live when the mode changes.
 */
@Composable
fun SurahDetailScreen(
    surahNumber: Int,
    title: String?,
    bookmarkedAyah: Int?,
    onBack: () -> Unit,
    onOpenNote: (surahNumber: Int, numberInSurah: Int, arabic: String?) -> Unit,
    showsBack: Boolean = true,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val unknownLanguage = stringResource(R.string.quran_language_unknown)
    val preferences = rememberReadingPreferences()
    val viewModel = viewModel(key = "surah-detail-$surahNumber-${bookmarkedAyah ?: 0}") {
        SurahDetailViewModel(
            surahNumber = surahNumber,
            initialTitle = title ?: container.surahCatalog.surahs.firstOrNull { it.number == surahNumber }?.englishName,
            bookmarkedAyah = bookmarkedAyah,
            surahService = container.surahService,
            storage = container.storage,
            store = container.store,
            formatString = { res, args -> container.context.getString(res, *args) },
            languageName = { QuranEditions.languageName(it, unknownLanguage) },
            onError = { container.router.errorMessage = it },
        )
    }
    var showingReadingSettings by rememberSaveable { mutableStateOf(false) }
    val openReadingSettings = { showingReadingSettings = true }

    when (preferences.readingMode) {
        QuranReadingMode.LIST -> SurahListReader(
            viewModel = viewModel,
            preferences = preferences,
            onBack = onBack.takeIf { showsBack },
            onOpenReadingSettings = openReadingSettings,
            onShare = { shareText(context, it) },
            onOpenNote = { ayah -> onOpenNote(surahNumber, ayah.numberInSurah, ayah.arabic) },
        )
        QuranReadingMode.MUSHAF -> {
            // Leaving the list reader stops its recitation.
            LaunchedEffect(Unit) { viewModel.stopAudio() }
            MushafScreen(
                surahNumber = surahNumber,
                ayahNumber = bookmarkedAyah,
                onBack = onBack,
                onOpenReadingSettings = openReadingSettings,
                onOpenNote = { surah, ayah -> onOpenNote(surah, ayah, null) },
            )
        }
    }

    if (showingReadingSettings) {
        ReadingSettingsSheet(
            onDismiss = { showingReadingSettings = false },
            book = ReadingBook.QURAN,
            preferences = preferences,
        )
    }
}

/** The ayah list. */
@Composable
private fun SurahListReader(
    viewModel: SurahDetailViewModel,
    preferences: ReadingPreferences,
    onBack: (() -> Unit)?,
    onOpenReadingSettings: () -> Unit,
    onShare: (String) -> Unit,
    onOpenNote: (SurahDetailAyah) -> Unit,
) {
    val colors = AppColors.current
    val listState = rememberLazyListState()
    var activeSelection by rememberSaveable { mutableStateOf<DetailSelection?>(null) }
    var showingTajweedGuide by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadIfNeeded() }

    // Turning Tajweed Colors on after the surah loaded fetches the tajweed text.
    LaunchedEffect(preferences.showTajweed) { viewModel.showTajweedChanged(preferences.showTajweed) }

    // Notes change in the editor; re-read them each time the reader shows again.
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshNotes()
        onPauseOrDispose { }
    }

    // The ayah at the top of the screen is where the reader is; the header card is item 0.
    LaunchedEffect(listState, viewModel) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { index ->
                viewModel.ayahs.getOrNull(index - 1)?.let { viewModel.onTopVisibleAyah(it.numberInSurah) }
            }
    }

    val target = viewModel.scrollToAyah
    LaunchedEffect(target, viewModel.ayahs) {
        if (target == null) return@LaunchedEffect
        val index = viewModel.ayahs.indexOfFirst { it.numberInSurah == target }
        if (index >= 0) {
            // The header card is the first item.
            listState.animateScrollToItem(index + 1)
            viewModel.consumeScrollToAyah()
        }
    }

    Scaffold(
        containerColor = colors.appBackground,
        topBar = {
            AppTopBar(
                title = viewModel.title,
                onBack = onBack,
                actions = {
                    // Only while the colours are on, so the key is one tap away while reading.
                    if (preferences.showTajweed) {
                        IconButton(onClick = { showingTajweedGuide = true }) {
                            Icon(
                                SymbolIcon.vector("info.circle"),
                                contentDescription = stringResource(R.string.tajweed_guide_title),
                            )
                        }
                    }
                    IconButton(onClick = onOpenReadingSettings) {
                        Icon(
                            SymbolIcon.vector("textformat.size"),
                            contentDescription = stringResource(R.string.quran_reading_settings_title),
                        )
                    }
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
            if (viewModel.isLoading && viewModel.ayahs.isEmpty()) {
                ContentWidth(readingWidth) { DetailPlaceholder() }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                ) {
                    item(key = "header") {
                        ContentWidth(readingWidth) {
                            DetailHeaderCard(
                                viewModel = viewModel,
                                onSelect = { activeSelection = it },
                                modifier = Modifier.loadAnimation(offset = 16.dp),
                            )
                        }
                    }
                    itemsIndexed(viewModel.ayahs, key = { _, ayah -> ayah.id }) { index, ayah ->
                        ContentWidth(readingWidth) {
                            AyahRow(
                                ayah = ayah,
                                viewModel = viewModel,
                                preferences = preferences,
                                onShare = onShare,
                                onOpenNote = { onOpenNote(ayah) },
                                modifier = Modifier.loadAnimation(delayMillis = minOf(index * 20, 300), offset = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showingTajweedGuide) TajweedGuideSheet(onDismiss = { showingTajweedGuide = false })

    when (activeSelection) {
        DetailSelection.RECITATION -> SelectionSheet(
            title = stringResource(R.string.surah_recitation_drawer_title),
            items = viewModel.recitationItems,
            selectedValue = viewModel.selectedRecitationValue,
            onSelect = viewModel::selectRecitation,
            onDismiss = { activeSelection = null },
        )
        DetailSelection.TRANSLATION -> SelectionSheet(
            title = stringResource(R.string.surah_translation_drawer_title),
            items = viewModel.translationItems,
            selectedValue = viewModel.selectedTranslationValue,
            onSelect = viewModel::selectTranslation,
            onDismiss = { activeSelection = null },
        )
        null -> Unit
    }
}

@Composable
private fun DetailHeaderCard(
    viewModel: SurahDetailViewModel,
    onSelect: (DetailSelection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    ReaderHeaderCard(
        icon = "book.closed.fill",
        illustration = Illustration.quran,
        label = stringResource(R.string.surah_detail_heading),
        title = viewModel.surahName,
        modifier = modifier,
    ) {
        Text(
            BASMALA,
            style = TextStyle(fontFamily = AppFonts.amiri, fontSize = 23.sp, textDirection = TextDirection.Rtl, textAlign = TextAlign.Left),
            color = colors.lightGreen,
            modifier = Modifier.fillMaxWidth(),
        )
        if (viewModel.descriptionText.isNotEmpty()) {
            Text(viewModel.descriptionText, fontSize = 13.sp, lineHeight = 18.sp, color = colors.textGray)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderSelectionButton(
                icon = "speaker.wave.2.bubble",
                title = viewModel.reciterName,
                onClick = { onSelect(DetailSelection.RECITATION) },
                modifier = Modifier.weight(1f),
            )
            ReaderSelectionButton(
                icon = "globe",
                title = viewModel.translationName,
                onClick = { onSelect(DetailSelection.TRANSLATION) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AyahRow(
    ayah: SurahDetailAyah,
    viewModel: SurahDetailViewModel,
    preferences: ReadingPreferences,
    onShare: (String) -> Unit,
    onOpenNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val isPlaying = viewModel.playingAyahId == ayah.id
    val isBookmarked = viewModel.isBookmarked(ayah)
    val note = viewModel.note(ayah)
    val shareLabel = stringResource(R.string.surah_detail_share_ayah)

    Column(modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberSealBadge(ayah.numberInSurah)
            Spacer(Modifier.weight(1f))

            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.backgroundGray)
                    .clickable(role = Role.Button) { onShare(viewModel.shareText(ayah)) }
                    .semantics { contentDescription = shareLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    SymbolIcon.vector("square.and.arrow.up"),
                    contentDescription = null,
                    tint = colors.lightGreen,
                    modifier = Modifier.size(16.dp),
                )
            }

            ReaderCircleButton(
                isActive = isPlaying,
                contentDescription = stringResource(
                    if (isPlaying) R.string.surah_detail_pause_ayah else R.string.surah_detail_play_ayah,
                ),
                onClick = { viewModel.toggleAudio(ayah) },
            ) {
                if (isPlaying && viewModel.isPreparingAudio) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = LocalContentColor.current,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    ReaderCircleIcon(if (isPlaying) "pause.fill" else "play.fill")
                }
            }

            ReaderCircleButton(
                icon = if (isBookmarked) "bookmark.fill" else "bookmark",
                isActive = isBookmarked,
                contentDescription = stringResource(
                    if (isBookmarked) R.string.surah_detail_remove_bookmark_ayah else R.string.surah_detail_bookmark_ayah,
                ),
                onClick = { viewModel.toggleBookmark(ayah) },
            )

            ReaderCircleButton(
                icon = if (note == null) "note.text.badge.plus" else "note.text",
                isActive = note != null,
                contentDescription = stringResource(
                    if (note == null) R.string.surah_detail_add_note_ayah else R.string.surah_detail_edit_note_ayah,
                ),
                onClick = onOpenNote,
            )
        }

        ReaderTextBlock(
            arabic = ayah.arabic,
            arabicFontSize = preferences.arabicFontSize,
            translation = if (preferences.showTranslation) ayah.translation else null,
            translationIsRTL = ayah.translationIsRTL,
            tajweed = if (preferences.showTajweed) ayah.tajweed else null,
        )
        if (preferences.showNotes && note != null) {
            QuranNoteCard(
                text = note.text,
                onClick = onOpenNote,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
            )
        }
        ReaderRowDivider()
    }
}

@Composable
private fun DetailPlaceholder() {
    val colors = AppColors.current
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(colors.lightGreen.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
        )
        repeat(3) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .background(colors.backgroundGray, RoundedCornerShape(10.dp)),
                )
                ShimmerBar(Modifier.fillMaxWidth().height(16.dp))
                ShimmerBar(Modifier.width(200.dp).height(12.dp))
            }
        }
    }
}

/** Opens the system share sheet with [text]. */
private fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.surah_detail_share_ayah)))
    } catch (_: ActivityNotFoundException) {
        // No app can share text; nothing to do.
    }
}
