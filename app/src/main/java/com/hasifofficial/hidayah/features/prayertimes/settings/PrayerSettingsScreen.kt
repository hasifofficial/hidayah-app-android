package com.hasifofficial.hidayah.features.prayertimes.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SettingsActionRow
import com.hasifofficial.hidayah.shared.ui.components.SettingsSectionHeader
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.illustration
import com.hasifofficial.hidayah.shared.ui.forms.SelectionSheet
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** Each prayer settings screen has its own view model; the settings themselves live in the manager. */
@Composable
internal fun rememberPrayerSettingsViewModel(): PrayerSettingsViewModel {
    val container = LocalAppContainer.current
    return viewModel { PrayerSettingsViewModel(container.prayerManager, container.context.applicationContext) }
}

/** Prayer times in Settings: the place, how times are worked out, and the azan. */
@Composable
fun PrayerSettingsScreen(
    onOpenPlace: () -> Unit, onOpenNotifications: () -> Unit, onOpenAdjustments: () -> Unit, onBack: () -> Unit,
) {
    val viewModel = rememberPrayerSettingsViewModel()
    var selection by rememberSaveable { mutableStateOf<PrayerSelection?>(null) }

    PrayerSettingsScaffold(stringResource(R.string.prayer_settings_title), onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            SettingsSectionHeader(stringResource(R.string.prayer_setting_place_section), topPadding = 16.dp)
            SettingsActionRow(
                icon = "location",
                title = stringResource(R.string.prayer_setting_place_title),
                value = viewModel.placeValue,
                onClick = onOpenPlace,
            )

            SettingsSectionHeader(stringResource(R.string.prayer_setting_notification_section))
            SettingsActionRow(
                icon = "bell",
                title = stringResource(R.string.prayer_setting_notification_title),
                value = viewModel.notificationsValue,
                onClick = onOpenNotifications,
            )

            SettingsSectionHeader(stringResource(R.string.prayer_setting_shown_section))
            Prayer.optional.forEach { prayer ->
                PrayerToggleRow(prayer, checked = viewModel.isShown(prayer), onCheckedChange = { viewModel.setShown(prayer, it) })
            }
            PrayerSettingsNote(stringResource(R.string.prayer_setting_shown_note))

            SettingsSectionHeader(stringResource(R.string.prayer_setting_calculation_section))
            SettingsActionRow(
                icon = "function",
                title = stringResource(R.string.prayer_setting_method_title),
                value = viewModel.methodValue,
                onClick = { selection = PrayerSelection.METHOD },
            )
            viewModel.zoneValue?.let { zone ->
                SettingsActionRow(
                    icon = "map",
                    title = stringResource(R.string.prayer_setting_zone_title),
                    value = zone,
                    onClick = { selection = PrayerSelection.ZONE },
                )
            }
            viewModel.cityValue?.let { city ->
                SettingsActionRow(
                    icon = "map",
                    title = stringResource(R.string.prayer_setting_city_title),
                    value = city,
                    onClick = { selection = PrayerSelection.CITY },
                )
            }
            SettingsActionRow(
                icon = "sun.max",
                title = stringResource(R.string.prayer_setting_asr_title),
                value = stringResource(viewModel.settings.asrMethod.titleRes),
                onClick = { selection = PrayerSelection.ASR },
            )
            SettingsActionRow(
                icon = "globe.europe.africa",
                title = stringResource(R.string.prayer_setting_high_latitude_title),
                value = stringResource(viewModel.settings.highLatitudeRule.titleRes),
                onClick = { selection = PrayerSelection.HIGH_LATITUDE },
            )
            SettingsActionRow(
                icon = "plus.forwardslash.minus",
                title = stringResource(R.string.prayer_setting_adjust_title),
                onClick = onOpenAdjustments,
            )
            PrayerSettingsNote(stringResource(R.string.prayer_setting_calculation_note))
        }
    }

    selection?.let { PrayerSelectionSheet(viewModel, it, onDismiss = { selection = null }) }
}

/** One setting's choices. */
@Composable
internal fun PrayerSelectionSheet(viewModel: PrayerSettingsViewModel, selection: PrayerSelection, onDismiss: () -> Unit) {
    SelectionSheet(
        title = stringResource(selection.titleRes),
        items = viewModel.items(selection),
        selectedValue = viewModel.selectedValue(selection),
        onSelect = { viewModel.select(it.value, selection) },
        onDismiss = onDismiss,
        searchPrompt = selection.searchPromptRes?.let { stringResource(it) },
    )
}

/** A switch for one time of day, with its illustration. */
@Composable
internal fun PrayerToggleRow(prayer: Prayer, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = AppColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IllustrationImage(prayer.illustration, 32.dp)
        Text(stringResource(prayer.nameRes), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.lightGreen,
                checkedThumbColor = Color.White,
                checkedBorderColor = colors.lightGreen,
            ),
        )
    }
}

/** Small print under a group of settings. */
@Composable
internal fun PrayerSettingsNote(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = AppColors.current.textGray,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
    )
}

/**
 * The opaque sheet-coloured screen used inside the Settings dialog: a back arrow and title, content
 * kept to a readable width and clear of the system bars, cutouts and keyboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PrayerSettingsScaffold(title: String, onBack: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val colors = AppColors.current
    Scaffold(
        containerColor = colors.sheetBackground,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SymbolIcon.vector("chevron.backward"), contentDescription = stringResource(R.string.common_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.sheetBackground,
                    scrolledContainerColor = colors.sheetBackground,
                ),
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = 720.dp).fillMaxSize(), content = content)
        }
    }
}
