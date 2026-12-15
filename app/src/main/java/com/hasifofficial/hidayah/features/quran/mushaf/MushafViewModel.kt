package com.hasifofficial.hidayah.features.quran.mushaf

import com.hasifofficial.hidayah.shared.ui.forms.ReadingPreferences
import android.graphics.Typeface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.core.models.quran.MushafLayout
import com.hasifofficial.hidayah.core.models.quran.MushafTajweedLines
import com.hasifofficial.hidayah.core.models.quran.SurahBookmark
import com.hasifofficial.hidayah.core.mushaf.MushafLoadError
import com.hasifofficial.hidayah.core.mushaf.MushafLoadException
import com.hasifofficial.hidayah.core.mushaf.MushafLoading
import com.hasifofficial.hidayah.core.mushaf.MushafPageFonts
import com.hasifofficial.hidayah.core.mushaf.MushafTajweedPalette
import com.hasifofficial.hidayah.core.networking.SurahCatalog
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafPageText
import com.hasifofficial.hidayah.core.mushaf.MushafAudioPlayer
import com.hasifofficial.hidayah.core.mushaf.MushafAudioPlaying
import com.hasifofficial.hidayah.core.mushaf.MushafRecitationSource
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.shared.services.QuranEditions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

typealias MushafAyah = MushafLayout.AyahReference

class MushafViewModel(
    private val surahNumber: Int,
    private val ayahNumber: Int?,
    private val loader: MushafLoading,
    private val catalog: SurahCatalog,
    private val store: HidayahStore,
    private val fonts: MushafPageFonts,
    private val recitation: MushafRecitationSource? = null,
    private val storage: Storage? = null,
    private val makeAudioPlayer: () -> MushafAudioPlaying = { MushafAudioPlayer() },
) : ViewModel() {
    var layout by mutableStateOf<MushafLayout?>(null)
        private set

    /** The words on each line of each page. */
    var lines by mutableStateOf<MushafTajweedLines?>(null)
        private set

    /** Whether pages are drawn in tajweed colours rather than plain. The screen keeps it in step with the reading setting. */
    var showsTajweed by mutableStateOf(ReadingPreferences.SHOWS_TAJWEED_BY_DEFAULT)
    var loadError by mutableStateOf<MushafLoadError?>(null)
        private set

    private var scrolledPageState by mutableStateOf<Int?>(null)

    /** The page on screen, kept in step with the pager. Turning to a page makes it the last-read position. */
    var scrolledPage: Int?
        get() = scrolledPageState
        private set(value) {
            val old = scrolledPageState
            scrolledPageState = value
            if (value != null && value != old) {
                recordLastRead(value)
                resetZoom()
            }
        }

    /** Ayahs with a note, marked on their pages. */
    var notedAyahs by mutableStateOf<Set<MushafAyah>>(emptySet())
        private set

    /** Ayahs with a bookmark, marked on their pages. */
    var bookmarkedAyahs by mutableStateOf<Set<MushafAyah>>(emptySet())
        private set

    /** The ayah picked by a long press, whose actions show in a bar. */
    var selectedAyah by mutableStateOf<MushafAyah?>(null)
        private set

    /** The ayah being recited. */
    var recitingAyah by mutableStateOf<MushafAyah?>(null)
        private set
    var isRecitationPaused by mutableStateOf(false)
        private set

    /** While an ayah's audio is being looked up. */
    var isLoadingRecitation by mutableStateOf(false)
        private set

    /** Set when the recitation can't be loaded, for an alert. */
    var recitationFailed by mutableStateOf(false)

    /** Whether two pages show side by side, so the recitation only turns the page when it reads past both. The screen keeps it current. */
    var showsSpread = false

    private var audioPlayer: MushafAudioPlaying? = null
    /** Each surah's ayah audio, by ayah, once looked up. */
    private val audioUrls = HashMap<Int, Map<Int, String>>()
    private var recitationJob: Job? = null

    /** Pages holding at least one bookmarked ayah. */
    var bookmarkedPages by mutableStateOf<Set<Int>>(emptySet())
        private set

    /** Whether the toolbar and status bar are tucked away so only the page shows. Tapping the page toggles it. */
    var isChromeHidden by mutableStateOf(false)
        private set

    private var isLoading = false

    /** How far the page on screen is zoomed in: 1 when it fits the screen. */
    var zoomScale by mutableFloatStateOf(1f)
        private set

    /** The point of the page to keep in view when zooming in, as fractions of its width and height. */
    var zoomAnchor by mutableStateOf(Offset(0.5f, 0.5f))
        private set

    /** The reading area in root coordinates, so a double tap anywhere on a page zooms in around that spot. */
    var readingArea: Rect = Rect.Zero

    /** The page the reader opens on: the ayah's page when one was given, otherwise the surah's first page. */
    val startPage: Int
        get() {
            val layout = layout ?: return 1
            return if (ayahNumber != null && ayahNumber > 0) {
                layout.page(surahNumber, ayahNumber)
            } else {
                layout.startPageOfSurah(surahNumber)
            }
        }

    val currentPage: Int get() = scrolledPage ?: startPage

    fun loadIfNeeded() {
        if (layout != null || isLoading) return
        isLoading = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val layout = loader.layout()
                    val lines = loader.tajweedLines()
                    if (lines.pageCount != layout.pageCount) throw MushafLoadException(MushafLoadError.CORRUPT)
                    layout to lines
                }
            }
            isLoading = false
            result.onSuccess { (loadedLayout, loadedLines) ->
                lines = loadedLines
                layout = loadedLayout
                loadError = null
                scrolledPage = startPage
                refreshBookmarks()
                refreshNotes()
            }.onFailure {
                loadError = (it as? MushafLoadException)?.error ?: MushafLoadError.CORRUPT
            }
        }
    }

    fun retry() {
        loadError = null
        loadIfNeeded()
    }

    // region Bookmarks
    // A page bookmark is an ayah bookmark on its first ayah, so it shows in the Bookmarks list and
    // opens on the same place in List mode.

    /** Re-reads bookmarks, which List mode may have changed. */
    fun refreshBookmarks() {
        val layout = layout ?: return
        val bookmarks = store.bookmarks()
        bookmarkedPages = bookmarks.map { layout.page(it.surahNumber, it.numberInSurah) }.toSet()
        bookmarkedAyahs = bookmarks.map { MushafAyah(it.surahNumber, it.numberInSurah) }.toSet()
    }

    fun isBookmarked(page: Int): Boolean = page in bookmarkedPages

    /**
     * Bookmarks the page's first ayah, or clears every bookmark on the page when it already has one.
     * Returns true when a bookmark was added, false when removed, null when not loaded.
     */
    fun toggleBookmark(page: Int): Boolean? {
        val layout = layout ?: return null
        val clamped = layout.clampedPage(page)
        val onPage = store.bookmarks().filter { layout.page(it.surahNumber, it.numberInSurah) == clamped }
        val added = if (onPage.isEmpty()) {
            val start = layout.pageStarts[clamped - 1]
            store.toggleBookmark(SurahBookmark(start.surah, start.ayah))
            true
        } else {
            onPage.forEach { store.toggleBookmark(it) }
            false
        }
        refreshBookmarks()
        return added
    }

    /** Bookmarked pages in reading order. */
    val sortedBookmarkedPages: List<Int> get() = bookmarkedPages.sorted()

    // endregion

    // region Last read and notes
    // Like a page bookmark, a page note is written on the ayah the page stands for, so it shows
    // under that ayah in List mode.

    /** The ayah a page stands for: the one the reader opened on when it is on this page, otherwise the page's first ayah. */
    fun readingPosition(page: Int): Pair<Int, Int>? {
        val layout = layout ?: return null
        val clamped = layout.clampedPage(page)
        if (ayahNumber != null && ayahNumber > 0 && layout.page(surahNumber, ayahNumber) == clamped) {
            return surahNumber to ayahNumber
        }
        val start = layout.pageStarts[clamped - 1]
        return start.surah to start.ayah
    }

    private fun recordLastRead(page: Int) {
        val (surah, ayah) = readingPosition(page) ?: return
        store.saveQuranLastRead(surah, ayah)
    }

    /** Re-reads which ayahs hold notes, which the editor changes. */
    fun refreshNotes() {
        notedAyahs = store.quranNotes().map { MushafAyah(it.surahNumber, it.numberInSurah) }.toSet()
    }

    fun hasNote(page: Int): Boolean =
        readingPosition(page)?.let { (surah, ayah) -> MushafAyah(surah, ayah) in notedAyahs } == true

    // endregion

    fun surahs(onPage: Int): List<Int> = layout?.surahs(onPage) ?: listOf(surahNumber)

    fun juz(onPage: Int): Int = layout?.juz(onPage) ?: 1

    fun hizb(onPage: Int): Int? = layout?.hizb(onPage)

    /** The quarters beginning on the page, numbered from 1. */
    fun quarterStarts(onPage: Int): List<Int> = layout?.quarterStarts(onPage) ?: emptyList()

    val juzCount: Int get() = layout?.juzStarts?.size ?: 30

    val pageCount: Int get() = layout?.pageCount ?: 0

    fun startPageOfSurah(surah: Int): Int = layout?.startPageOfSurah(surah) ?: 1

    /** The page a juz begins on, or 1 before the layout has loaded. */
    fun startPageOfJuz(juz: Int): Int = layout?.startPageOfJuz(juz) ?: 1

    /** The English name, or null when the surah catalog hasn't loaded (callers show "Surah N"). */
    fun surahName(number: Int): String? = catalog.surahs.firstOrNull { it.number == number }?.englishName

    fun surahArabicName(number: Int): String = catalog.surahs.firstOrNull { it.number == number }?.name ?: ""

    // region Navigation

    /** Records the page the pager settled on. */
    fun onPageSettled(page: Int) {
        val layout = layout ?: return
        scrolledPage = layout.clampedPage(page)
    }

    /** Moves to [page], clamped to the Mushaf. */
    fun jumpToPage(page: Int) {
        val layout = layout ?: return
        scrolledPage = layout.clampedPage(page)
    }

    fun jumpToJuz(juz: Int) {
        val layout = layout ?: return
        scrolledPage = layout.startPageOfJuz(juz)
    }

    fun jumpToSurah(surah: Int) {
        val layout = layout ?: return
        scrolledPage = layout.startPageOfSurah(surah)
    }

    // region Zoom
    // While zoomed, the reader shows only the page or spread on screen, drawn larger and scrolled
    // around. Turning a page zooms back out.

    val isZoomed: Boolean get() = zoomScale > 1f

    /** Zooms by a pinch's [factor], keeping [anchor] of the page (fractions of it) in view. */
    fun zoom(by: Float, around: Offset) {
        val scale = (zoomScale * by).coerceIn(1f, MAX_ZOOM)
        zoomAnchor = Offset(around.x.coerceIn(0f, 1f), around.y.coerceIn(0f, 1f))
        zoomScale = if (scale < SNAP_TO_FIT) 1f else scale
    }

    /** A double tap zooms in around [point], in root coordinates, or back out when zoomed. */
    fun toggleZoom(point: Offset) {
        if (isZoomed) {
            resetZoom()
            return
        }
        val area = readingArea
        val anchor = if (area.width > 0 && area.height > 0) {
            Offset((point.x - area.left) / area.width, (point.y - area.top) / area.height)
        } else {
            Offset(0.5f, 0.5f)
        }
        zoom(DOUBLE_TAP_ZOOM, anchor)
    }

    fun resetZoom() {
        if (isZoomed) zoomScale = 1f
    }

    // endregion

    fun toggleChrome() {
        isChromeHidden = !isChromeHidden
    }

    // region Ayahs
    // A long press on an ayah selects it, and its bookmark and note are the same as in List mode.

    fun select(ayah: MushafAyah) {
        selectedAyah = ayah
    }

    fun clearSelection() {
        selectedAyah = null
    }

    /** A tap on the page lets go of the selected ayah, or else shows or hides the bars. */
    fun tapPage() {
        if (selectedAyah != null) selectedAyah = null else toggleChrome()
    }

    /** The ayah drawn highlighted: the one selected, else the one recited. */
    val highlightedAyah: MushafAyah? get() = selectedAyah ?: recitingAyah

    fun isBookmarked(ayah: MushafAyah): Boolean = ayah in bookmarkedAyahs

    /** Returns true when the bookmark was added. */
    fun toggleBookmark(ayah: MushafAyah): Boolean {
        val added = !isBookmarked(ayah)
        store.toggleBookmark(SurahBookmark(ayah.surah, ayah.ayah))
        refreshBookmarks()
        return added
    }

    fun hasNote(ayah: MushafAyah): Boolean = ayah in notedAyahs

    // endregion

    // region Recitation
    // Plays from an ayah on through the ones after it, turning the page when the recitation reads
    // past it, in the reciter chosen in List mode.

    val isReciting: Boolean get() = recitingAyah != null

    fun startRecitation(from: MushafAyah) {
        selectedAyah = null
        audioPlayer?.stop()
        recitingAyah = from
        isRecitationPaused = false
        showPage(from)
        play(from)
    }

    /** Recites from the page's first ayah. */
    fun startRecitation(onPage: Int) {
        val layout = layout ?: return
        startRecitation(layout.pageStarts[layout.clampedPage(onPage) - 1])
    }

    fun toggleRecitationPause() {
        if (!isReciting || isLoadingRecitation) return
        if (isRecitationPaused) audioPlayer?.resume() else audioPlayer?.pause()
        isRecitationPaused = !isRecitationPaused
    }

    fun stopRecitation() {
        recitationJob?.cancel()
        recitationJob = null
        audioPlayer?.stop()
        recitingAyah = null
        isRecitationPaused = false
        isLoadingRecitation = false
    }

    /** Moves on when an ayah's audio ends, stopping after An-Nas. */
    fun recitationDidFinishAyah() {
        val current = recitingAyah ?: return
        val next = ayahAfter(current)
        if (next == null) {
            stopRecitation()
            return
        }
        recitingAyah = next
        showPage(next)
        play(next)
    }

    private fun ayahAfter(ayah: MushafAyah): MushafAyah? {
        if (audioUrls[ayah.surah]?.containsKey(ayah.ayah + 1) == true) return MushafAyah(ayah.surah, ayah.ayah + 1)
        if (ayah.surah >= MushafLayout.SURAH_COUNT) return null
        return MushafAyah(ayah.surah + 1, 1)
    }

    /** Turns to the ayah's page unless it is already on screen. */
    private fun showPage(ayah: MushafAyah) {
        val layout = layout ?: return
        val page = layout.page(ayah.surah, ayah.ayah)
        val onScreen = if (showsSpread) layout.spreadPages(currentPage) else listOf(currentPage)
        if (page !in onScreen) scrolledPage = page
    }

    private fun play(ayah: MushafAyah) {
        recitationJob?.cancel()
        recitationJob = viewModelScope.launch {
            val urls = audioUrls(ayah.surah)
            if (recitingAyah != ayah) return@launch
            val url = urls?.get(ayah.ayah)
            if (url == null) {
                failRecitation()
                return@launch
            }
            val player = audioPlayer ?: makeAudioPlayer().also { audioPlayer = it }
            player.play(
                url,
                onFinish = { recitationDidFinishAyah() },
                onError = { failRecitation() },
            )
            // Paused while the audio was looked up: the new ayah waits too.
            if (isRecitationPaused) player.pause()
        }
    }

    private fun failRecitation() {
        stopRecitation()
        recitationFailed = true
    }

    private suspend fun audioUrls(surah: Int): Map<Int, String>? {
        audioUrls[surah]?.let { return it }
        val recitation = recitation ?: return null
        isLoadingRecitation = true
        try {
            val recitationId = storage?.let { QuranEditions.recitationId(it) } ?: QuranEditions.DEFAULT_RECITATION_ID
            val urls = runCatching { recitation.audioUrls(surah, recitationId) }
                .onFailure { if (it is CancellationException) throw it }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() } ?: return null
            audioUrls[surah] = urls
            return urls
        } finally {
            isLoadingRecitation = false
        }
    }

    override fun onCleared() {
        stopRecitation()
        audioPlayer = null
    }

    // endregion

    // endregion

    // region Page text

    /** The page's lines, or null before they load. */
    fun pageText(page: Int): MushafPageText? {
        val lines = lines ?: return null
        val pageLines = lines.lines(page) ?: return null
        return MushafPageText(
            lines = pageLines,
            endsSurah = pageLines.indices.map { lines.endsSurah(page, it) },
            centresLines = page <= 2,
            bismillah = lines.bismillahWords,
        )
    }

    /** The palette pages are drawn in: tajweed colours or plain, light or dark. */
    fun palette(isDark: Boolean): MushafTajweedPalette = MushafTajweedPalette.of(showsTajweed, isDark)

    /** The page's font if it is already read. */
    fun cachedTypeface(page: Int, palette: MushafTajweedPalette): Typeface? = fonts.cached(page, palette)

    /** The page's font, read off the main thread, or null when it can't be read. */
    suspend fun typeface(page: Int, palette: MushafTajweedPalette): Typeface? =
        fonts.cached(page, palette) ?: withContext(Dispatchers.IO) { fonts.typeface(page, palette) }

    // endregion

    companion object {
        const val MAX_ZOOM = 4f
        const val DOUBLE_TAP_ZOOM = 2.5f
        /** Pinching back to within this of fitting the screen snaps to it. */
        private const val SNAP_TO_FIT = 1.1f

        /** Arabic-Indic digits, mapped one by one so the page always matches print. */
        fun arabicNumber(number: Int): String =
            number.toString().map { c -> if (c in '0'..'9') (0x0660 + (c - '0')).toChar() else c }.joinToString("")
    }
}
