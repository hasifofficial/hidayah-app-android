package com.hasifofficial.hidayah.widget.quicksurah

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/** Picking up to [QuickSurahCatalog.LIMIT] surahs for one Quick Surahs widget, in tap order. */
class QuickSurahConfigureViewModel : ViewModel() {
    var selected by mutableStateOf(QuickSurahCatalog.defaultNumbers)
        private set
    var query by mutableStateOf("")
        private set
    var hasLoaded by mutableStateOf(false)
        private set

    val limit: Int get() = QuickSurahCatalog.LIMIT
    val canSave: Boolean get() = hasLoaded && selected.isNotEmpty()

    /** The chosen surahs, in widget order. Listed first so they can be seen and removed. */
    val selectedSurahs: List<QuickSurah> get() = selected.mapNotNull(QuickSurahCatalog::surah)

    /** Every surah matching the search; while not searching, those already chosen are left out. */
    val results: List<QuickSurah>
        get() {
            val term = query.trim()
            if (term.isEmpty()) return QuickSurahCatalog.all.filter { it.number !in selected }
            return QuickSurahCatalog.all.filter {
                it.englishName.contains(term, ignoreCase = true) || it.arabicName.contains(term) || it.number.toString() == term
            }
        }

    val isSearching: Boolean get() = query.isNotBlank()

    /** The widget's current surahs. Only the first call counts, so a rotation keeps edits. */
    fun load(numbers: List<Int>) {
        if (hasLoaded) return
        selected = numbers
        hasLoaded = true
    }

    fun updateQuery(value: String) {
        query = value
    }

    fun isSelected(number: Int) = number in selected

    fun canToggle(number: Int) = isSelected(number) || selected.size < limit

    fun toggle(number: Int) {
        selected = when {
            isSelected(number) -> selected - number
            selected.size < limit -> selected + number
            else -> selected
        }
    }
}
