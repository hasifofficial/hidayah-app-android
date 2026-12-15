package com.hasifofficial.hidayah.features.quran.mushaf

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MushafViewModel(
    private val surahNumber: Int,
    private val ayahNumber: Int?,
    private val loader: MushafLoading,
    private val catalog: SurahCatalog,
    private val store: HidayahStore,
    private val fonts: MushafPageFonts,
) : ViewModel() {
    var layout by mutableStateOf<MushafLayout?>(null)
        private set

    /** The words on each line of each page. */
    var lines by mutableStateOf<MushafTajweedLines?>(null)
        private set

    /** Whether pages are drawn in tajweed colours rather than plain. The screen keeps it in step with the reading setting. */
    var showsTajweed by mutableStateOf(false)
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

    /** The ayahs holding a note, as surah to ayah numbers. */
    private var notedAyahs by mutableStateOf<Set<Pair<Int, Int>>>(emptySet())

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
        bookmarkedPages = store.bookmarks().map { layout.page(it.surahNumber, it.numberInSurah) }.toSet()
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
        notedAyahs = store.quranNotes().map { it.surahNumber to it.numberInSurah }.toSet()
    }

    fun hasNote(page: Int): Boolean = readingPosition(page)?.let { it in notedAyahs } == true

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
