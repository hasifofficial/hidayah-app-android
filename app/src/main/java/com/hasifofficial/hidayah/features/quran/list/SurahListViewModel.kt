package com.hasifofficial.hidayah.features.quran.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.quran.QuranLastRead
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.core.networking.SurahCatalog
import com.hasifofficial.hidayah.core.networking.SurahServiceable
import com.hasifofficial.hidayah.core.networking.requestErrorMessageRes
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import com.hasifofficial.hidayah.features.quran.components.quickAccessSurahs
import com.hasifofficial.hidayah.shared.ui.components.sharedViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The last-read position with the surah it is in. */
data class LastReadSurah(val surah: SurahListResponse, val position: QuranLastRead)

/**
 * The surah list, shared app-wide: the Quran list, Home and Search
 * all read the same instance (get it with [rememberSurahListViewModel]).
 *
 * The list is cached on disk by [SurahCatalog]: a cached list shows straight away and is then
 * refreshed quietly in the background.
 */
class SurahListViewModel(
    private val surahService: SurahServiceable,
    private val catalog: SurahCatalog,
    private val store: HidayahStore,
    private val onError: (messageRes: Int) -> Unit,
) : ViewModel() {
    var surahs by mutableStateOf<List<SurahListResponse>>(emptyList())
        private set
    var isLoading by mutableStateOf(true)
        private set

    /** Where the reader last stopped, once the surah list is known. */
    var lastRead by mutableStateOf<LastReadSurah?>(null)
        private set

    /** True while a pull-to-refresh is running. */
    var isRefreshing by mutableStateOf(false)
        private set

    /** The surahs from [numbers] present in [surahs], in that order. */
    fun quickAccessSurahs(numbers: List<Int>): List<SurahListResponse> = surahs.quickAccessSurahs(numbers)

    private var hasLoaded = false
    private var loadJob: Job? = null

    fun loadIfNeeded() {
        if (hasLoaded) return
        hasLoaded = true

        if (catalog.isLoaded) {
            surahs = catalog.surahs
            isLoading = false
            refreshLastRead()
            // Keep the cached copy fresh without bothering the user if offline.
            load(silent = true)
            return
        }
        load(silent = false)
    }

    /** Re-reads the last-read position, which the reader moves along. Call each time the list appears. */
    fun refreshLastRead() {
        val position = store.quranLastRead()
        val surah = position?.let { surah(it.surahNumber) }
        lastRead = if (position != null && surah != null) LastReadSurah(surah, position) else null
    }

    /** Reloads from the network (pull to refresh). */
    fun refresh() {
        isRefreshing = true
        load(silent = false)
    }

    /** The surah with [number], from the loaded or cached list. */
    fun surah(number: Int): SurahListResponse? =
        surahs.firstOrNull { it.number == number } ?: catalog.surahs.firstOrNull { it.number == number }

    private fun load(silent: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (!silent && surahs.isEmpty()) isLoading = true
            try {
                val list = surahService.getSurahList().data.orEmpty()
                if (list.isNotEmpty()) {
                    surahs = list
                    catalog.store(list)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                surahs = catalog.surahs
                // Nothing to show yet: let the next appearance try again.
                if (surahs.isEmpty()) hasLoaded = false
                if (!silent) onError(e.requestErrorMessageRes())
            } finally {
                isLoading = false
                isRefreshing = false
                refreshLastRead()
            }
        }
    }
}

/** The app-wide [SurahListViewModel], shared by the Quran list, Home and Search. */
@Composable
fun rememberSurahListViewModel(): SurahListViewModel {
    val container = LocalAppContainer.current
    return sharedViewModel {
        SurahListViewModel(
            surahService = container.surahService,
            catalog = container.surahCatalog,
            store = container.store,
            onError = { res -> container.router.errorMessage = container.context.getString(res) },
        )
    }
}
