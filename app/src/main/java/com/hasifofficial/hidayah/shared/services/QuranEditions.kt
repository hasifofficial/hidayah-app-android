package com.hasifofficial.hidayah.shared.services

import com.hasifofficial.hidayah.core.models.quran.EditionResponse
import com.hasifofficial.hidayah.core.models.quran.Format
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.shared.ui.forms.ItemSelector
import java.util.Locale

/**
 * The chosen Quran recitation and translation. As on iOS, the whole [EditionResponse] is
 * saved as JSON under `Storage.Key.selectedRecitation` / `selectedTranslation`; nothing is
 * saved until the user picks one, and readers fall back to the defaults below.
 * Shared by Settings and the Quran reader so both read and write the same way.
 */
object QuranEditions {
    const val DEFAULT_RECITATION_ID = "ar.alafasy"
    const val DEFAULT_RECITATION_NAME = "Alafasy"
    const val DEFAULT_TRANSLATION_ID = "en.asad"
    const val DEFAULT_TRANSLATION_LANGUAGE = "English"

    fun selectedRecitation(storage: Storage): EditionResponse? =
        storage.getObject(Storage.Key.selectedRecitation, EditionResponse.serializer())

    fun selectedTranslation(storage: Storage): EditionResponse? =
        storage.getObject(Storage.Key.selectedTranslation, EditionResponse.serializer())

    fun recitationId(storage: Storage): String = selectedRecitation(storage)?.identifier ?: DEFAULT_RECITATION_ID
    fun translationId(storage: Storage): String = selectedTranslation(storage)?.identifier ?: DEFAULT_TRANSLATION_ID

    fun saveRecitation(storage: Storage, edition: EditionResponse) =
        storage.putObject(Storage.Key.selectedRecitation, EditionResponse.serializer(), edition)

    fun saveTranslation(storage: Storage, edition: EditionResponse) =
        storage.putObject(Storage.Key.selectedTranslation, EditionResponse.serializer(), edition)

    /** Verse-by-verse Arabic audio editions, as picker items titled by reciter. */
    fun recitationItems(editions: List<EditionResponse>): List<ItemSelector<EditionResponse>> =
        editions
            .filter { it.format == Format.AUDIO && it.language == "ar" && it.type == "versebyverse" }
            .map { ItemSelector(title = it.englishName.orEmpty(), value = it.identifier.orEmpty(), item = it) }
            .distinctBy { it.value }

    /** Text translations, as picker items titled "Language - Name". */
    fun translationItems(
        editions: List<EditionResponse>,
        languageName: (String) -> String,
    ): List<ItemSelector<EditionResponse>> =
        editions
            .filter { it.format == Format.TEXT && it.type == "translation" }
            .map {
                ItemSelector(
                    title = "${languageName(it.language.orEmpty())} - ${it.name.orEmpty()}",
                    value = it.identifier.orEmpty(),
                    item = it,
                )
            }
            .distinctBy { it.value }

    /**
     * The language name for an ISO code such as "en", in the user's language
     * (iOS `Constants.getLanguageFromCode`), or [unknown] when the code isn't recognised.
     */
    fun languageName(code: String, unknown: String): String {
        if (code.isBlank()) return unknown
        val name = Locale.forLanguageTag(code.lowercase()).getDisplayLanguage(Locale.getDefault())
        return if (name.isBlank() || name.equals(code, ignoreCase = true)) unknown
        else name.replaceFirstChar { it.titlecase(Locale.getDefault()) }
    }
}
