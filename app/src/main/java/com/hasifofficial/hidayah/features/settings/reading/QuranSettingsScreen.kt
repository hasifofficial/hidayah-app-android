package com.hasifofficial.hidayah.features.settings.reading

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.ReadingBook
import com.hasifofficial.hidayah.features.prayertimes.settings.PrayerSettingsScaffold
import com.hasifofficial.hidayah.features.settings.SettingsSelection
import com.hasifofficial.hidayah.features.settings.rememberSettingsViewModel
import com.hasifofficial.hidayah.shared.ui.components.SettingsActionRow
import com.hasifofficial.hidayah.shared.ui.forms.ReadingSettingsSheet
import com.hasifofficial.hidayah.shared.ui.forms.SelectionSheet

/** Settings › Reading › Quran: the recitation, the translation and the reader's text settings. */
@Composable
fun QuranSettingsScreen(onBack: () -> Unit) {
    val viewModel = rememberSettingsViewModel()
    var activeSelection by rememberSaveable { mutableStateOf<SettingsSelection?>(null) }
    var showingReadingSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadEditionsIfNeeded() }

    PrayerSettingsScaffold(stringResource(R.string.setting_reading_quran_title), onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp)) {
            SettingsActionRow(
                icon = "speaker.wave.2.bubble",
                title = stringResource(R.string.setting_quran_recitation_title),
                value = viewModel.selectedRecitationName,
                onClick = {
                    if (viewModel.recitationItems.isNotEmpty()) activeSelection = SettingsSelection.RECITATION
                    else viewModel.loadEditionsIfNeeded()
                },
            )
            SettingsActionRow(
                icon = "globe",
                title = stringResource(R.string.setting_quran_translation_title),
                value = viewModel.selectedTranslationName,
                onClick = {
                    if (viewModel.translationItems.isNotEmpty()) activeSelection = SettingsSelection.TRANSLATION
                    else viewModel.loadEditionsIfNeeded()
                },
            )
            SettingsActionRow(
                icon = "textformat.size",
                title = stringResource(R.string.setting_quran_font_size_title),
                onClick = { showingReadingSettings = true },
            )
        }
    }

    activeSelection?.let { selection ->
        SelectionSheet(
            title = stringResource(selection.titleRes),
            items = viewModel.items(selection),
            selectedValue = viewModel.selectedValue(selection),
            onSelect = { viewModel.select(it, selection) },
            onDismiss = { activeSelection = null },
        )
    }

    if (showingReadingSettings) {
        ReadingSettingsSheet(onDismiss = { showingReadingSettings = false }, book = ReadingBook.QURAN)
    }
}
