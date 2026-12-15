package com.hasifofficial.hidayah.features.settings.reading

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnLanguage
import com.hasifofficial.hidayah.core.models.ReadingBook
import com.hasifofficial.hidayah.features.hisnulmuslim.rememberHisnulMuslimViewModel
import com.hasifofficial.hidayah.features.prayertimes.settings.PrayerSettingsScaffold
import com.hasifofficial.hidayah.shared.ui.components.SettingsActionRow
import com.hasifofficial.hidayah.shared.ui.forms.ItemSelector
import com.hasifofficial.hidayah.shared.ui.forms.ReadingSettingsSheet
import com.hasifofficial.hidayah.shared.ui.forms.SelectionSheet

/**
 * Settings › Reading › Hisnul Muslim: the translation language and the reader's text settings.
 * Uses the app-wide Hisnul Muslim model, so a new language shows in its screens at once.
 */
@Composable
fun HisnSettingsScreen(onBack: () -> Unit) {
    val viewModel = rememberHisnulMuslimViewModel()
    var showingLanguageSelection by rememberSaveable { mutableStateOf(false) }
    var showingReadingSettings by rememberSaveable { mutableStateOf(false) }

    PrayerSettingsScaffold(stringResource(R.string.setting_reading_hisn_title), onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp)) {
            SettingsActionRow(
                icon = "globe",
                title = stringResource(R.string.setting_quran_translation_title),
                value = viewModel.language.nativeName,
                onClick = { showingLanguageSelection = true },
            )
            SettingsActionRow(
                icon = "textformat.size",
                title = stringResource(R.string.setting_quran_font_size_title),
                onClick = { showingReadingSettings = true },
            )
        }
    }

    if (showingLanguageSelection) {
        SelectionSheet(
            title = stringResource(R.string.hisn_translation_language),
            items = HisnLanguage.entries.map { ItemSelector<Unit>(title = it.nativeName, value = it.code) },
            selectedValue = viewModel.language.code,
            onSelect = { item -> HisnLanguage.fromCode(item.value)?.let(viewModel::selectLanguage) },
            onDismiss = { showingLanguageSelection = false },
        )
    }

    if (showingReadingSettings) {
        ReadingSettingsSheet(onDismiss = { showingReadingSettings = false }, book = ReadingBook.HISN)
    }
}
