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
import com.hasifofficial.hidayah.core.mathurat.MathuratEdition
import com.hasifofficial.hidayah.core.mathurat.MathuratLanguage
import com.hasifofficial.hidayah.core.models.ReadingBook
import com.hasifofficial.hidayah.features.mathurat.rememberMathuratViewModel
import com.hasifofficial.hidayah.features.prayertimes.settings.PrayerSettingsScaffold
import com.hasifofficial.hidayah.shared.ui.components.SettingsActionRow
import com.hasifofficial.hidayah.shared.ui.forms.ItemSelector
import com.hasifofficial.hidayah.shared.ui.forms.ReadingSettingsSheet
import com.hasifofficial.hidayah.shared.ui.forms.SelectionSheet

/**
 * Settings › Reading › Al-Mathurat: the edition, the translation language and the reader's text
 * settings. Uses the app-wide Al-Mathurat model, so a change shows in its screen at once.
 */
@Composable
fun MathuratSettingsScreen(onBack: () -> Unit) {
    val viewModel = rememberMathuratViewModel()
    var showingEditionSelection by rememberSaveable { mutableStateOf(false) }
    var showingLanguageSelection by rememberSaveable { mutableStateOf(false) }
    var showingReadingSettings by rememberSaveable { mutableStateOf(false) }

    PrayerSettingsScaffold(stringResource(R.string.setting_reading_mathurat_title), onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp)) {
            SettingsActionRow(
                icon = "book.closed",
                title = stringResource(R.string.setting_mathurat_edition_title),
                value = stringResource(viewModel.edition.titleRes),
                onClick = { showingEditionSelection = true },
            )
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

    if (showingEditionSelection) {
        SelectionSheet(
            title = stringResource(R.string.mathurat_choose_edition),
            items = MathuratEdition.entries.map { ItemSelector<Unit>(stringResource(it.titleRes), it.rawValue) },
            selectedValue = viewModel.edition.rawValue,
            onSelect = { item -> MathuratEdition.fromRawValue(item.value)?.let(viewModel::selectEdition) },
            onDismiss = { showingEditionSelection = false },
        )
    }

    if (showingLanguageSelection) {
        SelectionSheet(
            title = stringResource(R.string.mathurat_translation_language),
            items = MathuratLanguage.entries.map { ItemSelector<Unit>(it.nativeName, it.code) },
            selectedValue = viewModel.language.code,
            onSelect = { item -> MathuratLanguage.fromCode(item.value)?.let(viewModel::selectLanguage) },
            onDismiss = { showingLanguageSelection = false },
        )
    }

    if (showingReadingSettings) {
        ReadingSettingsSheet(onDismiss = { showingReadingSettings = false }, book = ReadingBook.MATHURAT)
    }
}
