package com.hasifofficial.hidayah.features.quran.mushaf

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.core.models.quran.MushafLayout
import com.hasifofficial.hidayah.core.models.quran.SurahBookmark
import com.hasifofficial.hidayah.core.mushaf.MushafLoadError
import com.hasifofficial.hidayah.core.mushaf.MushafLoadException
import com.hasifofficial.hidayah.core.mushaf.MushafLoading
import com.hasifofficial.hidayah.core.networking.SurahCatalog
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MushafViewModel(
    private val surahNumber: Int,
    private val ayahNumber: Int?,
    private val loader: MushafLoading,
    private val catalog: SurahCatalog,
    private val store: HidayahStore,
) : ViewModel() {
    var layout by mutableStateOf<MushafLayout?>(null)
        private set
    var loadError by mutableStateOf<MushafLoadError?>(null)
        private set

    private var scrolledPageState by mutableStateOf<Int?>(null)

    /** The page on screen, kept in step with the pager. Turning to a page makes it the last-read position. */
    var scrolledPage: Int?
        get() = scrolledPageState
        private set(value) {
            val old = scrolledPageState
            scrolledPageState = value
            if (value != null && value != old) recordLastRead(value)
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

    /**
     * Decoded pages near the ones on screen. Each phone-width page is several megabytes, so the
     * cache is bounded by bytes: enough for a spread and its neighbours.
     */
    private val images = object : LruCache<Int, ImageBitmap>(pageCacheBytes()) {
        override fun sizeOf(key: Int, value: ImageBitmap): Int = value.width * value.height * 4
    }

    /** Small page images for the navigator's filmstrip, kept apart from the full pages. */
    private val thumbnails = LruCache<Int, ImageBitmap>(40)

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
            val result = withContext(Dispatchers.IO) { runCatching { loader.layout() } }
            isLoading = false
            result.onSuccess {
                layout = it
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

    fun toggleChrome() {
        isChromeHidden = !isChromeHidden
    }

    // endregion

    // region Images

    /** A cached page, if it is still in memory. */
    fun cachedImage(page: Int): ImageBitmap? = images.get(page)

    /** The page decoded off the main thread, from the cache when it is still there. */
    suspend fun image(page: Int, maxPixelWidth: Int): ImageBitmap? {
        images.get(page)?.let { if (it.width >= maxPixelWidth * 0.9 || it.width >= MAX_DECODED_WIDTH) return it }
        val bitmap = withContext(Dispatchers.IO) {
            loader.pageImage(page, maxPixelWidth.coerceIn(1, MAX_DECODED_WIDTH))?.toImage()
        }
        bitmap?.let { images.put(page, it) }
        return bitmap
    }

    fun cachedThumbnail(page: Int): ImageBitmap? = thumbnails.get(page)

    /** A small copy of the page for the navigator. */
    suspend fun thumbnail(page: Int): ImageBitmap? {
        thumbnails.get(page)?.let { return it }
        val bitmap = withContext(Dispatchers.IO) {
            loader.pageImage(page, THUMBNAIL_PIXEL_WIDTH)?.toImage()
        }
        bitmap?.let { thumbnails.put(page, it) }
        return bitmap
    }

    private fun Bitmap.toImage(): ImageBitmap {
        prepareToDraw()
        return asImageBitmap()
    }

    override fun onCleared() {
        images.evictAll()
        thumbnails.evictAll()
    }

    // endregion

    companion object {
        const val THUMBNAIL_PIXEL_WIDTH = 180

        /** Wider than the source text block (1880 px) gains nothing. */
        const val MAX_DECODED_WIDTH = 1880

        /** An eighth of the heap, up to 64 MB: about eight phone-width pages. */
        private fun pageCacheBytes(): Int =
            (Runtime.getRuntime().maxMemory() / 8).coerceAtMost(64L * 1024 * 1024).toInt()

        /** Arabic-Indic digits, mapped one by one so the page always matches print. */
        fun arabicNumber(number: Int): String =
            number.toString().map { c -> if (c in '0'..'9') (0x0660 + (c - '0')).toChar() else c }.joinToString("")
    }
}
