package com.hasifofficial.hidayah.features.quran.notes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.core.models.quran.QuranNote
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.core.networking.SurahCatalog
import com.hasifofficial.hidayah.core.persistence.HidayahStore

/** A note with the names of the surah it sits in, for lists and search. */
data class QuranNoteItem(
    val note: QuranNote,
    /** The English name, or "Surah 18" while the surah list has not loaded. */
    val surahName: String,
    val surahArabicName: String,
) {
    val id: String get() = note.id

    /**
     * Whether the note turns up for [query]: its text, the surah's name in either script, the
     * surah number ("18") or a reference ("18:10", "18:" for the whole surah).
     */
    fun matches(query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true

        trimmed.toIntOrNull()?.let { surahNumber ->
            return note.surahNumber == surahNumber || note.text.contains(trimmed, ignoreCase = true)
        }

        if (':' in trimmed && note.reference.startsWith(trimmed.replace(" ", ""))) return true

        return note.text.contains(trimmed, ignoreCase = true) ||
            surahName.contains(trimmed, ignoreCase = true) ||
            surahArabicName.contains(trimmed, ignoreCase = true)
    }

    companion object {
        /**
         * Pairs notes with surah names from [surahs], falling back to [fallbackName] ("Surah 18")
         * while the list has not loaded.
         */
        fun make(
            notes: List<QuranNote>,
            surahs: List<SurahListResponse>,
            fallbackName: (surahNumber: Int) -> String,
        ): List<QuranNoteItem> {
            val byNumber = surahs.filter { it.number != null }.associateBy { it.number }
            return notes.map { note ->
                val surah = byNumber[note.surahNumber]
                QuranNoteItem(
                    note = note,
                    surahName = surah?.englishName ?: fallbackName(note.surahNumber),
                    surahArabicName = surah?.name.orEmpty(),
                )
            }
        }
    }
}

/**
 * Every note the reader has written, most recently edited first, searchable with [query].
 * Notes change in the reader and the editor, so call [refresh] each time the list appears.
 */
class QuranNoteListViewModel(
    private val catalog: SurahCatalog,
    private val store: HidayahStore,
    private val fallbackName: (surahNumber: Int) -> String,
) : ViewModel() {
    var notes by mutableStateOf<List<QuranNoteItem>>(emptyList())
        private set
    var query by mutableStateOf("")

    val filteredNotes: List<QuranNoteItem> get() = notes.filter { it.matches(query) }

    val isSearching: Boolean get() = query.isNotBlank()

    fun refresh() {
        notes = QuranNoteItem.make(store.quranNotes(), catalog.surahs, fallbackName)
    }

    fun delete(item: QuranNoteItem) {
        store.deleteQuranNote(item.note.id)
        refresh()
    }
}
