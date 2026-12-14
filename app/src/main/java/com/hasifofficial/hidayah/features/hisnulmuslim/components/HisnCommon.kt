package com.hasifofficial.hidayah.features.hisnulmuslim.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnLanguage
import com.hasifofficial.hidayah.features.hisnulmuslim.HisnulMuslimViewModel
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.ItemSelector
import com.hasifofficial.hidayah.shared.ui.forms.SelectionSheet
import com.hasifofficial.hidayah.shared.ui.reader.ReaderSelectionButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The translation picker in a Hisnul Muslim header card, like the Quran reader's: shows the
 * chosen language and opens a list to change it.
 */
@Composable
fun HisnLanguageButton(viewModel: HisnulMuslimViewModel) {
    var showingPicker by rememberSaveable { mutableStateOf(false) }
    val hint = stringResource(R.string.hisn_translation_language)
    ReaderSelectionButton(
        icon = "globe",
        title = viewModel.language.nativeName,
        onClick = { showingPicker = true },
    )
    if (showingPicker) {
        SelectionSheet(
            title = hint,
            items = HisnLanguage.entries.map { ItemSelector<Unit>(title = it.nativeName, value = it.code) },
            selectedValue = viewModel.language.code,
            onSelect = { item -> HisnLanguage.fromCode(item.value)?.let(viewModel::selectLanguage) },
            onDismiss = { showingPicker = false },
        )
    }
}

/** Shown when the bundled Hisnul Muslim can't be read. */
@Composable
fun HisnErrorState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            SymbolIcon.vector("exclamationmark.triangle"),
            contentDescription = null,
            tint = colors.lightGreen,
            modifier = Modifier.size(30.dp),
        )
        Text(stringResource(R.string.hisn_load_error), fontSize = 15.sp, color = colors.title, textAlign = TextAlign.Center)
        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.hisn_retry), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.lightGreen)
        }
    }
}

/** Grey row shapes shown for the moment before the chapters are read. */
@Composable
fun HisnPlaceholder(modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(6) {
            Box(Modifier.fillMaxWidth().height(72.dp).background(colors.backgroundGray, RoundedCornerShape(16.dp)))
        }
    }
}
