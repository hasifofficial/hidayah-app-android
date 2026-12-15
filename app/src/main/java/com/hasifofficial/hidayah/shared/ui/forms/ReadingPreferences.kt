package com.hasifofficial.hidayah.shared.ui.forms

import com.hasifofficial.hidayah.core.models.quran.QuranReadingMode

import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.ReadingBook
import com.hasifofficial.hidayah.core.persistence.Storage

/**
 * One book's reading preferences (the settings `ReadingSettingsView` edits), backed by [Storage].
 * The Arabic text size and translation switch are kept for each [ReadingBook]; the rest (List or
 * Mushaf, notes, tajweed) belongs to the Quran and is the same in every instance.
 *
 * Every property is Compose state: read it in composition and the screen recomposes when it
 * changes. Assigning a property saves it straight away. Get the one shared instance with
 * [rememberReadingPreferences] in a composable, or [ReadingPreferences.from] elsewhere
 * (e.g. to pass into a ViewModel). Changes written to [Storage] directly are picked up too.
 */
@Stable
class ReadingPreferences private constructor(private val storage: Storage, val book: ReadingBook) {
    private var fontSizeState by mutableFloatStateOf(storage.getFloat(book.arabicFontSizeKey, DEFAULT_ARABIC_FONT_SIZE))
    private var showTranslationState by mutableStateOf(storage.getBoolean(book.showTranslationKey, true))
    private var showNotesState by mutableStateOf(storage.getBoolean(Storage.Key.quranShowNotes, true))
    private var showTajweedState by mutableStateOf(storage.getBoolean(Storage.Key.quranShowTajweed, SHOWS_TAJWEED_BY_DEFAULT))
    private var readingModeState by mutableStateOf(QuranReadingMode.fromRawValue(storage.getString(Storage.Key.quranReadingMode)))
    private var showsSpreadState by mutableStateOf(storage.getBoolean(Storage.Key.mushafShowsSpread, true))
    private var scrollsVerticallyState by mutableStateOf(storage.getBoolean(Storage.Key.mushafScrollsVertically, false))

    /** Arabic text size in sp, within [ARABIC_FONT_SIZE_RANGE]. Default 22. */
    var arabicFontSize: Float
        get() = fontSizeState
        set(value) {
            val clamped = value.coerceIn(ARABIC_FONT_SIZE_RANGE)
            fontSizeState = clamped
            storage.putFloat(book.arabicFontSizeKey, clamped)
        }

    /** Whether readers show the translation under each ayah. Default true. */
    var showTranslation: Boolean
        get() = showTranslationState
        set(value) {
            showTranslationState = value
            storage.putBoolean(book.showTranslationKey, value)
        }

    /**
     * Whether the list reader shows the reader's notes under their ayahs. The note button stays
     * either way, so notes can still be opened. Default true.
     */
    var showNotes: Boolean
        get() = showNotesState
        set(value) {
            showNotesState = value
            storage.putBoolean(Storage.Key.quranShowNotes, value)
        }

    /**
     * Whether the Quran list reader colours each ayah by tajweed rule. Turning it on makes the
     * reader fetch the tajweed text. On by default ([SHOWS_TAJWEED_BY_DEFAULT]).
     */
    var showTajweed: Boolean
        get() = showTajweedState
        set(value) {
            showTajweedState = value
            storage.putBoolean(Storage.Key.quranShowTajweed, value)
        }

    /** List or Mushaf. Default list. */
    var readingMode: QuranReadingMode
        get() = readingModeState
        set(value) {
            readingModeState = value
            storage.putString(Storage.Key.quranReadingMode, value.rawValue)
        }

    /** On wide screens, whether the Mushaf shows two pages side by side. Default true. */
    var mushafShowsSpread: Boolean
        get() = showsSpreadState
        set(value) {
            showsSpreadState = value
            storage.putBoolean(Storage.Key.mushafShowsSpread, value)
        }

    /** Whether Mushaf pages scroll vertically (true) or swipe one at a time (false). Default false. */
    var mushafScrollsVertically: Boolean
        get() = scrollsVerticallyState
        set(value) {
            scrollsVerticallyState = value
            storage.putBoolean(Storage.Key.mushafScrollsVertically, value)
        }

    /** Restores this book's reading preferences to their defaults (the Reset button); the Quran's settings only for the Quran. */
    fun reset() {
        arabicFontSize = DEFAULT_ARABIC_FONT_SIZE
        showTranslation = true
        if (book != ReadingBook.QURAN) return
        showNotes = true
        showTajweed = SHOWS_TAJWEED_BY_DEFAULT
        readingMode = QuranReadingMode.LIST
        mushafShowsSpread = true
        mushafScrollsVertically = false
    }

    // Held strongly: SharedPreferences keeps listeners in a weak map.
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            book.arabicFontSizeKey.name ->
                fontSizeState = storage.getFloat(book.arabicFontSizeKey, DEFAULT_ARABIC_FONT_SIZE)
            book.showTranslationKey.name ->
                showTranslationState = storage.getBoolean(book.showTranslationKey, true)
            Storage.Key.quranShowNotes.name ->
                showNotesState = storage.getBoolean(Storage.Key.quranShowNotes, true)
            Storage.Key.quranShowTajweed.name ->
                showTajweedState = storage.getBoolean(Storage.Key.quranShowTajweed, SHOWS_TAJWEED_BY_DEFAULT)
            Storage.Key.quranReadingMode.name ->
                readingModeState = QuranReadingMode.fromRawValue(storage.getString(Storage.Key.quranReadingMode))
            Storage.Key.mushafShowsSpread.name ->
                showsSpreadState = storage.getBoolean(Storage.Key.mushafShowsSpread, true)
            Storage.Key.mushafScrollsVertically.name ->
                scrollsVerticallyState = storage.getBoolean(Storage.Key.mushafScrollsVertically, false)
        }
    }

    init {
        storage.prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        const val DEFAULT_ARABIC_FONT_SIZE = 22f
        /** Tajweed Colors until the reader turns them off, in List mode and the Mushaf alike. */
        const val SHOWS_TAJWEED_BY_DEFAULT = true
        /** Up to large print, for reading at arm's length or with low vision. */
        val ARABIC_FONT_SIZE_RANGE = 16f..60f

        @Volatile private var shared: Map<ReadingBook, ReadingPreferences> = emptyMap()

        /** The process-wide instance of [book]'s preferences for [storage] (the app container's `storage`). */
        fun from(storage: Storage, book: ReadingBook = ReadingBook.QURAN): ReadingPreferences {
            shared[book]?.takeIf { it.storage === storage }?.let { return it }
            return synchronized(this) {
                shared[book]?.takeIf { it.storage === storage }
                    ?: ReadingPreferences(storage, book).also { shared = shared + (book to it) }
            }
        }
    }
}

/** [book]'s shared [ReadingPreferences], backed by the app container's storage. */
@Composable
fun rememberReadingPreferences(book: ReadingBook = ReadingBook.QURAN): ReadingPreferences =
    ReadingPreferences.from(LocalAppContainer.current.storage, book)
