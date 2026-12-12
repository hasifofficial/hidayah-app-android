package com.hasifofficial.hidayah.core.hisnulmuslim

import com.hasifofficial.hidayah.core.persistence.Storage
import kotlinx.serialization.Serializable
import java.text.Normalizer
import java.util.Locale

/** The languages Hisnul Muslim is translated into: the app's own. */
enum class HisnLanguage(val code: String, val nativeName: String) {
    ENGLISH("en", "English"),
    MALAY("ms", "Bahasa Melayu"),
    INDONESIAN("id", "Bahasa Indonesia");

    fun save(storage: Storage) = storage.putString(Storage.Key.hisnTranslationLanguage, code)

    companion object {
        /** The language for [code]; Android's old `in` code for Indonesian counts too. */
        fun fromCode(code: String?): HisnLanguage? = when (code) {
            "in" -> INDONESIAN
            else -> entries.firstOrNull { it.code == code }
        }

        /** The translation the reader picked, or [fallback] (the app's language) until they pick one. */
        fun saved(storage: Storage, fallback: HisnLanguage): HisnLanguage =
            fromCode(storage.getString(Storage.Key.hisnTranslationLanguage)) ?: fallback
    }
}

/** One du'a or dhikr of Hisnul Muslim. */
data class HisnDua(
    /** The source's row id, unique across the book. */
    val id: Int,
    val arabic: String,
    val translation: String,
    /** Where the du'a is narrated, such as "Al-Bukhari [6312]". Empty when the source gives none. */
    val reference: String,
)

/** A chapter of Hisnul Muslim: the du'as for one occasion. */
data class HisnChapter(
    /** The chapter's number in the book, starting at 1. Deep links use it. */
    val id: Int,
    val title: String,
    val arabicTitle: String,
    val duas: List<HisnDua>,
) {
    /** Whether the title, in the chosen language or Arabic, contains [query], ignoring case and diacritics. */
    fun titleMatches(query: String): Boolean = title.looselyContains(query) || arabicTitle.looselyContains(query)

    /** Whether the title or any du'a's translation contains [query]. */
    fun matches(query: String): Boolean = titleMatches(query) || duas.any { it.translation.looselyContains(query) }
}

/** A bookmarked du'a. Du'a ids are unique across the book. */
data class HisnBookmark(val duaId: Int, val chapterId: Int)

/** A bookmark matched to its chapter and du'a in the loaded book. */
data class HisnBookmarkedDua(
    val chapter: HisnChapter,
    val dua: HisnDua,
    /** The du'a's position in its chapter, starting at 1. */
    val number: Int,
) {
    val id: Int get() = dua.id
}

/** Case- and diacritic-insensitive `contains`, like Foundation's `localizedStandardContains`. */
internal fun String.looselyContains(query: String): Boolean = fold(this).contains(fold(query))

private fun fold(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)

// region Decoding

/**
 * The layout of `assets/hisnulmuslim/hisn.json`, shared with iOS. Titles, translations and
 * references hold one text per language code (`en`, `ms`, `id`; titles also `ar`).
 */
@Serializable
internal data class HisnFileDTO(val chapters: List<HisnChapterDTO>) {
    fun chapters(language: HisnLanguage): List<HisnChapter> =
        chapters.sortedBy { it.id }.map { it.chapter(language) }
}

@Serializable
internal data class HisnChapterDTO(
    val id: Int,
    val title: Map<String, String>,
    val duas: List<HisnDuaDTO>,
) {
    fun chapter(language: HisnLanguage) = HisnChapter(
        id = id,
        title = title.text(language),
        arabicTitle = title["ar"].orEmpty(),
        duas = duas.sortedBy { it.id }.map { it.dua(language) },
    )
}

@Serializable
internal data class HisnDuaDTO(
    val id: Int,
    val arabic: String,
    val translation: Map<String, String>,
    val reference: Map<String, String>,
) {
    fun dua(language: HisnLanguage) = HisnDua(
        id = id,
        arabic = arabic,
        translation = translation.text(language),
        reference = reference.text(language),
    )
}

/** The text in [language], or the English when that is missing or blank. */
private fun Map<String, String>.text(language: HisnLanguage): String =
    this[language.code]?.takeIf { it.isNotBlank() } ?: this[HisnLanguage.ENGLISH.code].orEmpty()

// endregion
