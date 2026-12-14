package com.hasifofficial.hidayah.features.hisnulmuslim

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.hisnulmuslim.AssetHisnLoader
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnBookmark
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnBookmarkedDua
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnChapter
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnDua
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnLanguage
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnLoadError
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnLoadException
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnLoading
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.shared.ui.components.sharedViewModel

/** Where Hisnul Muslim bookmarks are kept, so tests can pass a fake. [HidayahStore] is the real one. */
interface HisnBookmarkStore {
    /** Every bookmark, most recently bookmarked first. */
    fun hisnBookmarks(): List<HisnBookmark>

    /** Adds the bookmark, or removes it if the du'a has one. Returns every bookmark afterwards. */
    fun toggleHisnBookmark(bookmark: HisnBookmark): List<HisnBookmark>
}

/**
 * The Hisnul Muslim chapters, read once and shared app-wide by the chapter list, the chapter
 * reader, the bookmark list and Home (get it with [rememberHisnulMuslimViewModel]).
 */
class HisnulMuslimViewModel(
    private val loader: HisnLoading,
    private val storage: Storage,
    private val bookmarkStore: HisnBookmarkStore,
    defaultLanguage: HisnLanguage,
) : ViewModel() {
    var chapters by mutableStateOf<List<HisnChapter>>(emptyList())
        private set
    var isLoaded by mutableStateOf(false)
        private set
    var loadError by mutableStateOf<HisnLoadError?>(null)
        private set
    var searchText by mutableStateOf("")

    /** The translation shown, kept between launches. */
    var language by mutableStateOf(HisnLanguage.saved(storage, defaultLanguage))
        private set

    /** Bookmarked du'as, most recently bookmarked first. */
    var bookmarks by mutableStateOf<List<HisnBookmark>>(emptyList())
        private set

    /**
     * The du'a the chapter reader scrolls to when it opens, set when a bookmark is tapped.
     * The reader clears it once it has scrolled.
     */
    var focusedDuaId by mutableStateOf<Int?>(null)

    /** Switches the translation, saves the choice and reads the chapters again in it. */
    fun selectLanguage(language: HisnLanguage) {
        if (language == this.language) return
        this.language = language
        language.save(storage)
        if (!isLoaded && loadError == null) return
        loadError = null
        load()
    }

    fun loadIfNeeded() {
        if (isLoaded || loadError != null) return
        load()
    }

    /** Re-reads the bookmarks, which Home and the reader share, when a screen showing them appears. */
    fun refreshBookmarks() {
        if (isLoaded) bookmarks = bookmarkStore.hisnBookmarks()
    }

    fun retry() {
        loadError = null
        load()
    }

    fun chapter(id: Int): HisnChapter? = chapters.firstOrNull { it.id == id }

    /**
     * The chapters whose number, title or du'a translations match the search, ignoring case
     * and diacritics; every chapter when the search is blank.
     */
    val filteredChapters: List<HisnChapter>
        get() {
            val query = searchText.trim()
            if (query.isEmpty()) return chapters
            query.toIntOrNull()?.let { number -> return chapters.filter { it.id == number } }
            return chapters.filter { it.matches(query) }
        }

    // region Bookmarks

    fun isBookmarked(dua: HisnDua): Boolean = bookmarks.any { it.duaId == dua.id }

    fun toggleBookmark(dua: HisnDua, chapter: HisnChapter) {
        bookmarks = bookmarkStore.toggleHisnBookmark(HisnBookmark(dua.id, chapter.id))
    }

    /** The bookmarks found in the loaded book, newest first. A bookmark whose du'a is no longer in the book is left out. */
    val bookmarkedDuas: List<HisnBookmarkedDua>
        get() = bookmarks.mapNotNull { bookmark ->
            val chapter = chapter(bookmark.chapterId) ?: return@mapNotNull null
            val index = chapter.duas.indexOfFirst { it.id == bookmark.duaId }
            if (index < 0) null else HisnBookmarkedDua(chapter, chapter.duas[index], index + 1)
        }

    // endregion

    fun shareText(dua: HisnDua, chapter: HisnChapter): String {
        var reference = "Hisnul Muslim · ${chapter.title}"
        if (dua.reference.isNotEmpty()) reference += " · ${dua.reference}"
        return "${dua.arabic}\n${dua.translation} [$reference]\n\nShared from Hidayah App\nhidayahapp://inAppDeeplink/hisn/${chapter.id}"
    }

    private fun load() {
        try {
            chapters = loader.chapters(language)
            bookmarks = bookmarkStore.hisnBookmarks()
            isLoaded = true
            loadError = null
        } catch (e: HisnLoadException) {
            chapters = emptyList()
            isLoaded = false
            loadError = e.error
        } catch (e: Exception) {
            chapters = emptyList()
            isLoaded = false
            loadError = HisnLoadError.CORRUPT
        }
    }
}

/** The app-wide [HisnulMuslimViewModel]. */
@Composable
fun rememberHisnulMuslimViewModel(): HisnulMuslimViewModel {
    val container = LocalAppContainer.current
    return sharedViewModel {
        val store = container.store
        HisnulMuslimViewModel(
            loader = AssetHisnLoader(container.context),
            storage = container.storage,
            bookmarkStore = object : HisnBookmarkStore {
                override fun hisnBookmarks() = store.hisnBookmarks()
                override fun toggleHisnBookmark(bookmark: HisnBookmark) = store.toggleHisnBookmark(bookmark)
            },
            defaultLanguage = HisnLanguage.fromCode(container.context.getString(R.string.hisn_default_language))
                ?: HisnLanguage.ENGLISH,
        )
    }
}
