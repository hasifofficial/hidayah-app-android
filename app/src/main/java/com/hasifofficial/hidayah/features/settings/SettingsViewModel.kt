package com.hasifofficial.hidayah.features.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.quran.EditionResponse
import com.hasifofficial.hidayah.core.networking.SurahServiceable
import com.hasifofficial.hidayah.core.networking.requestErrorMessageRes
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.shared.services.QuranEditions
import com.hasifofficial.hidayah.shared.ui.forms.ItemSelector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** The two pickers Settings opens. */
enum class SettingsSelection(@StringRes val titleRes: Int) {
    RECITATION(R.string.surah_recitation_drawer_title),
    TRANSLATION(R.string.surah_translation_drawer_title),
}

/**
 * Settings state and actions.
 *
 * @param languageName maps an ISO language code to a display name (see `QuranEditions.languageName`).
 * @param scheduleKahfReminder reschedules (or cancels) the Friday Al-Kahf reminder from storage.
 * @param syncDailyCheer reschedules (or cancels) the tracker cheer from storage.
 * @param onError shows a message, given as a string resource.
 */
class SettingsViewModel(
    private val surahService: SurahServiceable,
    private val storage: Storage,
    private val languageName: (String) -> String,
    private val scheduleKahfReminder: () -> Unit,
    private val syncDailyCheer: () -> Unit,
    private val onError: (Int) -> Unit,
    val versionName: String,
    val versionCode: Int,
) : ViewModel() {
    var recitationItems by mutableStateOf<List<ItemSelector<EditionResponse>>>(emptyList())
        private set
    var translationItems by mutableStateOf<List<ItemSelector<EditionResponse>>>(emptyList())
        private set
    var selectedRecitationName by mutableStateOf("")
        private set
    var selectedTranslationName by mutableStateOf("")
        private set
    var selectedRecitationValue by mutableStateOf<String?>(null)
        private set
    var selectedTranslationValue by mutableStateOf<String?>(null)
        private set
    var allowKahfReminder by mutableStateOf(storage.getBoolean(Storage.Key.allowKahfReminder, true))
        private set
    var allowTrackerCheerleader by mutableStateOf(storage.getBoolean(Storage.Key.allowTrackerCheerleader, true))
        private set
    /** The Rakaat counter's focus mode, the same setting as its own toggle. */
    var rakaatFocusMode by mutableStateOf(storage.getBoolean(Storage.Key.rakaatFocusScreen, true))
        private set

    private var hasLoadedEditions = false

    init {
        val recitation = QuranEditions.selectedRecitation(storage)
        selectedRecitationName = recitation?.englishName ?: QuranEditions.DEFAULT_RECITATION_NAME
        selectedRecitationValue = recitation?.identifier

        val translation = QuranEditions.selectedTranslation(storage)
        selectedTranslationName =
            if (translation == null) QuranEditions.DEFAULT_TRANSLATION_LANGUAGE
            else languageName(translation.language.orEmpty())
        selectedTranslationValue = translation?.identifier
    }

    fun loadEditionsIfNeeded() {
        if (hasLoadedEditions) return
        hasLoadedEditions = true
        loadEditions()
    }

    fun loadEditions() {
        viewModelScope.launch {
            try {
                val editions = surahService.getSurahEdition().data ?: return@launch
                handleEditions(editions)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                hasLoadedEditions = false
                onError(e.requestErrorMessageRes())
            }
        }
    }

    fun items(selection: SettingsSelection): List<ItemSelector<EditionResponse>> = when (selection) {
        SettingsSelection.RECITATION -> recitationItems
        SettingsSelection.TRANSLATION -> translationItems
    }

    fun selectedValue(selection: SettingsSelection): String? = when (selection) {
        SettingsSelection.RECITATION -> selectedRecitationValue
        SettingsSelection.TRANSLATION -> selectedTranslationValue
    }

    fun select(item: ItemSelector<EditionResponse>, selection: SettingsSelection) {
        val edition = item.item ?: return
        when (selection) {
            SettingsSelection.RECITATION -> {
                val qariName = edition.englishName ?: return
                QuranEditions.saveRecitation(storage, edition)
                selectedRecitationName = qariName
                selectedRecitationValue = edition.identifier
            }
            SettingsSelection.TRANSLATION -> {
                val language = edition.language ?: return
                QuranEditions.saveTranslation(storage, edition)
                selectedTranslationName = languageName(language)
                selectedTranslationValue = edition.identifier
            }
        }
    }

    fun setKahfReminder(value: Boolean) {
        allowKahfReminder = value
        storage.putBoolean(Storage.Key.allowKahfReminder, value)
        scheduleKahfReminder()
    }

    fun setTrackerCheerleader(value: Boolean) {
        allowTrackerCheerleader = value
        storage.putBoolean(Storage.Key.allowTrackerCheerleader, value)
        syncDailyCheer()
    }

    fun updateRakaatFocusMode(value: Boolean) {
        rakaatFocusMode = value
        storage.putBoolean(Storage.Key.rakaatFocusScreen, value)
    }

    private fun handleEditions(editions: List<EditionResponse>) {
        recitationItems = QuranEditions.recitationItems(editions)
        if (selectedRecitationValue == null) {
            selectedRecitationValue = recitationItems.firstOrNull { it.title == selectedRecitationName }?.value
        }
        translationItems = QuranEditions.translationItems(editions, languageName)
        if (selectedTranslationValue == null) {
            selectedTranslationValue = translationItems
                .firstOrNull { it.value == QuranEditions.DEFAULT_TRANSLATION_ID }?.value
        }
    }
}
