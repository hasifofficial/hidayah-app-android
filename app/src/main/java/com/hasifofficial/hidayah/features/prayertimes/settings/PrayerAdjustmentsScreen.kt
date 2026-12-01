package com.hasifofficial.hidayah.features.prayertimes.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.models.prayer.PrayerSettings
import com.hasifofficial.hidayah.features.prayertimes.PrayerTimesFormatter
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.illustration
import com.hasifofficial.hidayah.shared.ui.components.tabularStyle
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** Minutes added to or taken off each time, to match a local mosque. */
@Composable
fun PrayerAdjustmentsScreen(onBack: () -> Unit) {
    val viewModel = rememberPrayerSettingsViewModel()
    PrayerSettingsScaffold(stringResource(R.string.prayer_setting_adjust_title), onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            PrayerSettingsNote(stringResource(R.string.prayer_setting_adjust_note))
            viewModel.settings.visiblePrayers.forEach { AdjustmentRow(viewModel, it) }
            if (viewModel.settings.adjustments.isNotEmpty()) {
                Text(
                    stringResource(R.string.prayer_setting_adjust_reset),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = viewModel::resetAdjustments)
                        .padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun AdjustmentRow(viewModel: PrayerSettingsViewModel, prayer: Prayer) {
    val colors = AppColors.current
    val context = LocalContext.current
    val minutes = viewModel.settings.adjustment(prayer)
    val name = stringResource(prayer.nameRes)
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IllustrationImage(prayer.illustration, 36.dp)
        Column(Modifier.weight(1f).padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            viewModel.todayTime(prayer)?.let {
                Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.textGray, style = tabularStyle())
            }
        }
        StepButton("minus", stringResource(R.string.prayer_earlier_accessibility, name), minutes > PrayerSettings.ADJUSTMENT_RANGE.first) {
            viewModel.adjust(prayer, -1)
        }
        Text(
            PrayerTimesFormatter.adjustment(context, minutes),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (minutes == 0) colors.textGray else colors.lightGreen,
            textAlign = TextAlign.Center,
            style = tabularStyle(),
            maxLines = 1,
            modifier = Modifier.widthIn(min = 58.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        StepButton("plus", stringResource(R.string.prayer_later_accessibility, name), minutes < PrayerSettings.ADJUSTMENT_RANGE.last) {
            viewModel.adjust(prayer, 1)
        }
    }
}

@Composable
private fun StepButton(icon: String, label: String, isEnabled: Boolean, onClick: () -> Unit) {
    val colors = AppColors.current
    FilledTonalIconButton(
        onClick = onClick,
        enabled = isEnabled,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = colors.lightGreen.copy(alpha = 0.14f),
            contentColor = colors.lightGreen,
        ),
        modifier = Modifier.size(40.dp),
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = label, modifier = Modifier.size(18.dp))
    }
}
