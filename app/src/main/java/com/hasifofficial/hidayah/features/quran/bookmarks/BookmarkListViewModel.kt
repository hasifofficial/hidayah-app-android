package com.hasifofficial.hidayah.features.quran.bookmarks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.quran.SurahBookmark
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.core.networking.SurahCatalog
import com.hasifofficial.hidayah.core.networking.SurahServiceable
import com.hasifofficial.hidayah.core.networking.requestErrorMessageRes
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import com.hasifofficial.hidayah.shared.ui.components.sharedViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** A bookmarked ayah together with its surah (iOS `BookmarkedSurah`). */
data class BookmarkedSurah(val surah: SurahListResponse, val bookmark: SurahBookmark) {
    val id: String get() = "${bookmark.surahNumber}-${bookmark.numberInSurah}"
}

/**
 * Saved ayahs, sorted by surah then verse (iOS `BookmarkListViewModel`), shared app-wide by
 * the bookmark list and Home (get it with [rememberBookmarkListViewModel]).
 *
 * Bookmarks change in the reader, so call [loadIfNeeded] each time a screen showing them
 * appears: after the first load it just re-reads the store.
 */
class BookmarkListViewModel(
    private val surahService: SurahServiceable,
    private val catalog: SurahCatalog,
    private val store: HidayahStore,
    private val onError: (messageRes: Int) -> Unit,
) : ViewModel() {
    var bookmarks by mutableStateOf<List<BookmarkedSurah>>(emptyList())
        private set
    var isLoading by mutableStateOf(true)
        private set

    /** True while a pull-to-refresh is running. */
    var isRefreshing by mutableStateOf(false)
        private set

    private var hasLoaded = false
    private var loadJob: Job? = null

    fun loadIfNeeded() {
        if (hasLoaded) {
            hydrate(catalog.surahs)
            return
        }
        hasLoaded = true

        if (catalog.isLoaded) {
            isLoading = false
            hydrate(catalog.surahs)
            return
        }
        load()
    }

    /** Reloads the surah list from the network (pull to refresh). */
    fun refresh() {
        isRefreshing = true
        load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (bookmarks.isEmpty()) isLoading = true
            try {
                val surahs = surahService.getSurahList().data.orEmpty()
                if (surahs.isNotEmpty()) catalog.store(surahs)
                hydrate(surahs.ifEmpty { catalog.surahs })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // Unlike iOS, keep showing bookmarks from the cached list when offline.
                hydrate(catalog.surahs)
                onError(e.requestErrorMessageRes())
            } finally {
                isLoading = false
                isRefreshing = false
            }
        }
    }

    private fun hydrate(surahs: List<SurahListResponse>) {
        if (surahs.isEmpty()) {
            bookmarks = emptyList()
            return
        }
        val byNumber = surahs.associateBy { it.number }
        bookmarks = store.bookmarks()
            .sortedWith(compareBy({ it.surahNumber }, { it.numberInSurah }))
            .mapNotNull { bookmark -> byNumber[bookmark.surahNumber]?.let { BookmarkedSurah(it, bookmark) } }
    }
}

/** The app-wide [BookmarkListViewModel], shared by the bookmark list and Home. */
@Composable
fun rememberBookmarkListViewModel(): BookmarkListViewModel {
    val container = LocalAppContainer.current
    return sharedViewModel {
        BookmarkListViewModel(
            surahService = container.surahService,
            catalog = container.surahCatalog,
            store = container.store,
            onError = { res -> container.router.errorMessage = container.context.getString(res) },
        )
    }
}
