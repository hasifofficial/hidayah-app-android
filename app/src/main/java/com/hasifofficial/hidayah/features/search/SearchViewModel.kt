package com.hasifofficial.hidayah.features.search

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.mathurat.AssetMathuratLoader
import com.hasifofficial.hidayah.core.mathurat.MathuratEntry
import com.hasifofficial.hidayah.core.mathurat.MathuratLoading
import com.hasifofficial.hidayah.core.mathurat.MathuratTime
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.core.networking.SurahCatalog
import com.hasifofficial.hidayah.core.networking.SurahServiceable
import com.hasifofficial.hidayah.core.networking.requestErrorMessageRes
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import com.hasifofficial.hidayah.features.quran.bookmarks.BookmarkedSurah
import com.hasifofficial.hidayah.shared.ui.components.sharedViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Searches surahs, bookmarked ayahs and the current Al-Mathurat session by name
 * (iOS `SearchViewModel`). Shared app-wide so the keyword survives tab switches; get it
 * with [rememberSearchViewModel].
 */
class SearchViewModel(
    private val surahService: SurahServiceable,
    private val catalog: SurahCatalog,
    private val store: HidayahStore,
    private val mathuratLoader: MathuratLoading,
    private val onError: (messageRes: Int) -> Unit,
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

    /** Matching entries of the Al-Mathurat session for the current time of day. */
    var filteredMathurat by mutableStateOf<List<MathuratEntry>>(emptyList())
        private set

    /** True when the trimmed keyword is empty, so the screen shows its initial state. */
    val isKeywordEmpty: Boolean get() = keyword.isBlank()

    /** True when a keyword is typed but nothing matches it. */
    val hasNoResults: Boolean
        get() = filteredSurahList.isEmpty() && filteredBookmarkedSurahs.isEmpty() && filteredMathurat.isEmpty()

    private var bookmarkedSurahs: List<BookmarkedSurah> = emptyList()
    private val mathuratEntries = mutableMapOf<MathuratTime, List<MathuratEntry>>()
    private var hasLoaded = false

    /** Call each time Search appears: loads once, then re-reads bookmarks (they change in the reader). */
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
            filteredMathurat = emptyList()
            return
        }
        filteredSurahList = surahList.filter { it.englishName?.contains(query, ignoreCase = true) == true }
        filteredBookmarkedSurahs = bookmarkedSurahs.filter { it.surah.englishName?.contains(query, ignoreCase = true) == true }
        filteredMathurat = currentMathuratEntries().filter { it.title?.contains(query, ignoreCase = true) == true }
    }

    /** The bundled entries for the current time of day; a load failure just leaves the section empty. */
    private fun currentMathuratEntries(): List<MathuratEntry> {
        val time = MathuratTime.current(now())
        return mathuratEntries.getOrPut(time) {
            try {
                mathuratLoader.entries(time)
            } catch (e: Exception) {
                Log.w("Search", "Al-Mathurat entries unavailable", e)
                emptyList()
            }
        }
    }
}

/** The app-wide [SearchViewModel] (iOS keeps it in `RootView`). */
@Composable
fun rememberSearchViewModel(): SearchViewModel {
    val container = LocalAppContainer.current
    return sharedViewModel {
        SearchViewModel(
            surahService = container.surahService,
            catalog = container.surahCatalog,
            store = container.store,
            mathuratLoader = AssetMathuratLoader(container.context),
            onError = { res -> container.router.errorMessage = container.context.getString(res) },
        )
    }
}
