package com.hasifofficial.hidayah.core.models.quran

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.hasifofficial.hidayah.R
import kotlinx.serialization.Serializable

/** How the Quran is read: as a list of ayahs, or as Mushaf pages. Saved under `Storage.Key.quranReadingMode` by [rawValue]. */
enum class QuranReadingMode(val rawValue: String, @StringRes val titleRes: Int) {
    LIST("list", R.string.quran_reading_mode_list),
    MUSHAF("mushaf", R.string.quran_reading_mode_mushaf),
    ;

    companion object {
        fun fromRaw(raw: String?): QuranReadingMode? = entries.firstOrNull { it.rawValue == raw }

        /** The saved mode, or the list reader when unset. */
        fun fromRawValue(value: String?): QuranReadingMode = fromRaw(value) ?: LIST
    }
}

/** Where surahs, ayahs and juz fall in the 604-page Madani Mushaf. */
@Immutable
data class MushafLayout(
    val pageCount: Int,
    /** The first page of each surah, indexed from surah 1. */
    val surahStartPages: List<Int>,
    /** The first ayah on each page, indexed from page 1. */
    val pageStarts: List<AyahReference>,
    /** The first ayah of each juz, indexed from juz 1. */
    val juzStarts: List<AyahReference>,
    /**
     * The first ayah of each quarter hizb (rub'), indexed from quarter 1.
     * Four quarters make a hizb and two hizb a juz.
     */
    val hizbQuarterStarts: List<AyahReference> = emptyList(),
) {
    data class AyahReference(val surah: Int, val ayah: Int) : Comparable<AyahReference> {
        override fun compareTo(other: AyahReference): Int =
            compareValuesBy(this, other, { it.surah }, { it.ayah })
    }

    fun clampedPage(page: Int): Int = page.coerceIn(1, pageCount)

    fun startPageOfSurah(surah: Int): Int = surahStartPages[surah.coerceIn(1, surahStartPages.size) - 1]

    /** The page an ayah is on: the last page starting at or before it. */
    fun page(forSurah: Int, ayah: Int): Int {
        val target = AyahReference(forSurah, maxOf(ayah, 1))
        val index = pageStarts.indexOfLast { it <= target }.coerceAtLeast(0)
        return index + 1
    }

    /** The surahs with text on [page], in order. */
    fun surahs(onPage: Int): List<Int> {
        val page = clampedPage(onPage)
        val first = pageStarts[page - 1].surah
        if (page >= pageCount) return (first..SURAH_COUNT).toList()
        val next = pageStarts[page]
        val last = if (next.ayah == 1) next.surah - 1 else next.surah
        return (first..maxOf(first, last)).toList()
    }

    /**
     * The first page of each two-page spread. As in a printed Madani Mushaf, odd pages sit on the
     * right and the even page after on the left, starting with pages 1 and 2.
     */
    val spreadStarts: List<Int> get() = (1..pageCount step 2).toList()

    fun spreadStart(forPage: Int): Int {
        val page = clampedPage(forPage)
        return if (page % 2 == 0) page - 1 else page
    }

    /** The pages of the spread [forPage] is in, right page first. */
    fun spreadPages(forPage: Int): List<Int> {
        val start = spreadStart(forPage)
        return if (start < pageCount) listOf(start, start + 1) else listOf(start)
    }

    /** The juz the page starts in. */
    fun juz(onPage: Int): Int {
        val start = pageStarts[clampedPage(onPage) - 1]
        return juzStarts.indexOfLast { it <= start }.coerceAtLeast(0) + 1
    }

    /** The hizb the page starts in, from 1 to 60, or null when the layout has no hizb data. */
    fun hizb(onPage: Int): Int? {
        if (hizbQuarterStarts.isEmpty()) return null
        val start = pageStarts[clampedPage(onPage) - 1]
        val quarter = hizbQuarterStarts.indexOfLast { it <= start }.coerceAtLeast(0)
        return quarter / QUARTERS_PER_HIZB + 1
    }

    /** The quarters, numbered from 1, that begin on [onPage]. A printed Mushaf marks each in the margin. */
    fun quarterStarts(onPage: Int): List<Int> {
        val page = clampedPage(onPage)
        val start = pageStarts[page - 1]
        val next = if (page < pageCount) pageStarts[page] else null
        return hizbQuarterStarts.indices
            .filter { index ->
                val quarter = hizbQuarterStarts[index]
                quarter >= start && (next == null || quarter < next)
            }
            .map { it + 1 }
    }

    /** The first page of a juz, from 1. */
    fun startPageOfJuz(juz: Int): Int {
        val start = juzStarts[juz.coerceIn(1, juzStarts.size) - 1]
        return page(start.surah, start.ayah)
    }

    companion object {
        const val SURAH_COUNT = 114
        const val QUARTERS_PER_HIZB = 4
    }
}

/** The layout of `assets/mushaf/pages.json`. Ayah references are `[surah, ayah]` pairs. */
@Serializable
data class MushafLayoutDTO(
    val pageCount: Int,
    val surahStartPages: List<Int>,
    val pageStarts: List<List<Int>>,
    val juzStarts: List<List<Int>>,
    /** Optional so older files without it still load. */
    val hizbQuarterStarts: List<List<Int>>? = null,
) {
    class InvalidLayoutException : Exception("Invalid Mushaf layout")

    fun layout(): MushafLayout {
        val pages = pageStarts.map(::reference)
        val juz = juzStarts.map(::reference)
        val quarters = (hizbQuarterStarts ?: emptyList()).map(::reference)

        if (pageCount <= 0 || pages.size != pageCount ||
            surahStartPages.size != MushafLayout.SURAH_COUNT || juz.isEmpty()
        ) {
            throw InvalidLayoutException()
        }
        return MushafLayout(pageCount, surahStartPages, pages, juz, quarters)
    }

    private fun reference(pair: List<Int>): MushafLayout.AyahReference {
        if (pair.size != 2) throw InvalidLayoutException()
        return MushafLayout.AyahReference(pair[0], pair[1])
    }
}
