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
import com.hasifofficial.hidayah.core.persistence.Storage

/** How the Quran is read: as a list of ayahs, or as Mushaf pages. */
/**
 * The reading preferences shared by the Quran list reader, the Mushaf and Al-Mathurat
 * (the settings `ReadingSettingsView` edits), backed by [Storage].
 *
 * Every property is Compose state: read it in composition and the screen recomposes when it
 * changes. Assigning a property saves it straight away. Get the one shared instance with
 * [rememberReadingPreferences] in a composable, or [ReadingPreferences.from] elsewhere
 * (e.g. to pass into a ViewModel). Changes written to [Storage] directly are picked up too.
 */
@Stable
class ReadingPreferences private constructor(private val storage: Storage) {
    private var fontSizeState by mutableFloatStateOf(storage.getFloat(Storage.Key.quranArabicFontSize, DEFAULT_ARABIC_FONT_SIZE))
    private var showTranslationState by mutableStateOf(storage.getBoolean(Storage.Key.quranShowTranslation, true))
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
            storage.putFloat(Storage.Key.quranArabicFontSize, clamped)
        }

    /** Whether readers show the translation under each ayah. Default true. */
    var showTranslation: Boolean
        get() = showTranslationState
        set(value) {
            showTranslationState = value
            storage.putBoolean(Storage.Key.quranShowTranslation, value)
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

    /** Restores every reading preference to its default (the Reset button). */
    fun reset() {
        arabicFontSize = DEFAULT_ARABIC_FONT_SIZE
        showTranslation = true
        showNotes = true
        showTajweed = SHOWS_TAJWEED_BY_DEFAULT
        readingMode = QuranReadingMode.LIST
        mushafShowsSpread = true
        mushafScrollsVertically = false
    }

    // Held strongly: SharedPreferences keeps listeners in a weak map.
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            Storage.Key.quranArabicFontSize.name ->
                fontSizeState = storage.getFloat(Storage.Key.quranArabicFontSize, DEFAULT_ARABIC_FONT_SIZE)
            Storage.Key.quranShowTranslation.name ->
                showTranslationState = storage.getBoolean(Storage.Key.quranShowTranslation, true)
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

        @Volatile private var shared: ReadingPreferences? = null

        /** The process-wide instance for [storage] (the app container's `storage`). */
        fun from(storage: Storage): ReadingPreferences {
            shared?.takeIf { it.storage === storage }?.let { return it }
            return synchronized(this) {
                shared?.takeIf { it.storage === storage } ?: ReadingPreferences(storage).also { shared = it }
            }
        }
    }
}

/** The shared [ReadingPreferences], backed by the app container's storage. */
@Composable
fun rememberReadingPreferences(): ReadingPreferences = ReadingPreferences.from(LocalAppContainer.current.storage)
