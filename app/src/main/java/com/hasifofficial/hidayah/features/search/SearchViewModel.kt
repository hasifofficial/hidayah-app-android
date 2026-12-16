package com.hasifofficial.hidayah.features.search

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.hisnulmuslim.AssetHisnLoader
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnChapter
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnLanguage
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnLoading
import com.hasifofficial.hidayah.core.mathurat.AssetMathuratLoader
import com.hasifofficial.hidayah.core.mathurat.MathuratEdition
import com.hasifofficial.hidayah.core.mathurat.MathuratEntry
import com.hasifofficial.hidayah.core.mathurat.MathuratLanguage
import com.hasifofficial.hidayah.core.mathurat.MathuratLoading
import com.hasifofficial.hidayah.core.mathurat.MathuratTime
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.core.networking.SurahCatalog
import com.hasifofficial.hidayah.core.networking.SurahServiceable
import com.hasifofficial.hidayah.core.networking.requestErrorMessageRes
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import com.hasifofficial.hidayah.features.quran.bookmarks.BookmarkedSurah
import com.hasifofficial.hidayah.features.quran.notes.QuranNoteItem
import com.hasifofficial.hidayah.shared.ui.components.sharedViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Searches surahs, bookmarked ayahs, the reader's notes, the current Al-Mathurat session and
 * Hisnul Muslim chapter titles.
 * Shared app-wide so the keyword survives tab switches; get it
 * with [rememberSearchViewModel].
 */
class SearchViewModel(
    private val surahService: SurahServiceable,
    private val catalog: SurahCatalog,
    private val store: HidayahStore,
    private val mathuratLoader: MathuratLoading,
    private val hisnLoader: HisnLoading,
    /** The translation Hisnul Muslim is shown in, read on each search so a change made there applies here too. */
    private val hisnLanguage: () -> HisnLanguage,
    /** The Al-Mathurat edition and translation chosen, read on each search so a change made there applies here too. */
    private val mathuratEdition: () -> MathuratEdition,
    private val mathuratLanguage: () -> MathuratLanguage,
    private val onError: (messageRes: Int) -> Unit,
    private val surahFallbackName: (surahNumber: Int) -> String,
    /** The reader's prayer times, which set when morning and evening start. */
    private val prayers: () -> PrayerSchedule? = { null },
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {
    var keyword by mutableStateOf("")
        private set
    var isLoading by mutableStateOf(false)
        private set
    var surahList by mutableStateOf<List<SurahListResponse>>(emptyList())
        private set
    var filteredSurahList by mutableStateOf<List<SurahListResponse>>(emptyList())
        private set
    var filteredBookmarkedSurahs by mutableStateOf<List<BookmarkedSurah>>(emptyList())
        private set

    /** Notes matching by text, surah or a reference such as "18:10". */
    var filteredNotes by mutableStateOf<List<QuranNoteItem>>(emptyList())
        private set

    /** Matching entries of the Al-Mathurat session for the current time of day. */
    var filteredMathurat by mutableStateOf<List<MathuratEntry>>(emptyList())
        private set

    /** Hisnul Muslim chapters whose title matches, in the chosen translation or Arabic. */
    var filteredHisn by mutableStateOf<List<HisnChapter>>(emptyList())
        private set

    /** True when the trimmed keyword is empty, so the screen shows its initial state. */
    val isKeywordEmpty: Boolean get() = keyword.isBlank()

    /** True when a keyword is typed but nothing matches it. */
    val hasNoResults: Boolean
        get() = filteredSurahList.isEmpty() && filteredBookmarkedSurahs.isEmpty() && filteredNotes.isEmpty() &&
            filteredMathurat.isEmpty() && filteredHisn.isEmpty()

    private var bookmarkedSurahs: List<BookmarkedSurah> = emptyList()
    private var notes: List<QuranNoteItem> = emptyList()
    private val mathuratEntries = mutableMapOf<Triple<MathuratEdition, MathuratLanguage, MathuratTime>, List<MathuratEntry>>()
    private val hisnChapters = mutableMapOf<HisnLanguage, List<HisnChapter>>()
    private var hasLoaded = false

    /** Call each time Search appears: loads once, then re-reads bookmarks and notes (they change in the reader). */
    fun loadIfNeeded() {
        if (hasLoaded) {
            refreshBookmarks()
            return
        }
        if (catalog.isLoaded) {
            surahList = catalog.surahs
            hasLoaded = true
            refreshBookmarks()
            return
        }
        load()
    }

    fun load() {
        if (isLoading) return
        isLoading = true
        viewModelScope.launch {
            try {
                val surahs = surahService.getSurahList().data.orEmpty()
                surahList = surahs
                if (surahs.isNotEmpty()) catalog.store(surahs)
                hasLoaded = true
                refreshBookmarks()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                onError(e.requestErrorMessageRes())
            } finally {
                isLoading = false
            }
        }
    }

    fun refreshBookmarks() {
        notes = QuranNoteItem.make(store.quranNotes(), surahList.ifEmpty { catalog.surahs }, surahFallbackName)
        val byNumber = surahList.associateBy { it.number }
        bookmarkedSurahs = if (surahList.isEmpty()) {
            emptyList()
        } else {
            store.bookmarks()
                .sortedWith(compareBy({ it.surahNumber }, { it.numberInSurah }))
                .mapNotNull { bookmark -> byNumber[bookmark.surahNumber]?.let { BookmarkedSurah(it, bookmark) } }
        }
        applyFilter()
    }

    fun updateKeyword(value: String) {
        keyword = value
        applyFilter()
    }

    private fun applyFilter() {
        val query = keyword.trim()
        if (query.isEmpty()) {
            filteredSurahList = emptyList()
            filteredBookmarkedSurahs = emptyList()
            filteredNotes = emptyList()
            filteredMathurat = emptyList()
            filteredHisn = emptyList()
            return
        }
        filteredSurahList = surahList.filter { it.englishName?.contains(query, ignoreCase = true) == true }
        filteredBookmarkedSurahs = bookmarkedSurahs.filter { it.surah.englishName?.contains(query, ignoreCase = true) == true }
        filteredNotes = notes.filter { it.matches(query) }
        filteredMathurat = currentMathuratEntries().filter { it.title?.contains(query, ignoreCase = true) == true }
        filteredHisn = allHisnChapters().filter { it.titleMatches(query) }
    }

    /** The bundled chapters in the chosen translation, read once per language; a load failure just leaves the section empty. */
    private fun allHisnChapters(): List<HisnChapter> {
        val language = hisnLanguage()
        return hisnChapters.getOrPut(language) {
            try {
                hisnLoader.chapters(language)
            } catch (e: Exception) {
                Log.w("Search", "Hisnul Muslim chapters unavailable", e)
                emptyList()
            }
        }
    }

    /** The bundled entries of the chosen edition for the current time of day; a load failure just leaves the section empty. */
    private fun currentMathuratEntries(): List<MathuratEntry> {
        val time = MathuratTime.current(now(), prayers())
        val edition = mathuratEdition()
        val language = mathuratLanguage()
        return mathuratEntries.getOrPut(Triple(edition, language, time)) {
            try {
                mathuratLoader.entries(time, edition, language)
            } catch (e: Exception) {
                Log.w("Search", "Al-Mathurat entries unavailable", e)
                emptyList()
            }
        }
    }
}

/** The app-wide [SearchViewModel]. */
@Composable
fun rememberSearchViewModel(): SearchViewModel {
    val container = LocalAppContainer.current
    return sharedViewModel {
        SearchViewModel(
            surahService = container.surahService,
            catalog = container.surahCatalog,
            store = container.store,
            mathuratLoader = AssetMathuratLoader(container.context),
            hisnLoader = AssetHisnLoader(container.context),
            hisnLanguage = {
                HisnLanguage.saved(
                    container.storage,
                    HisnLanguage.fromCode(container.context.getString(R.string.hisn_default_language)) ?: HisnLanguage.ENGLISH,
                )
            },
            mathuratEdition = { MathuratEdition.saved(container.storage) },
            mathuratLanguage = { MathuratLanguage.saved(container.storage) },
            prayers = { container.prayerManager.sharedSchedule },
            onError = { res -> container.router.errorMessage = container.context.getString(res) },
            surahFallbackName = { container.context.getString(R.string.quran_mushaf_surah_fallback, it) },
        )
    }
}
