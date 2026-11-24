package com.hasifofficial.hidayah.features.tracker.settings

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.shared.ui.components.SettingsActionRow
import com.hasifofficial.hidayah.shared.ui.components.SettingsSectionHeader
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.ItemSelector
import com.hasifofficial.hidayah.shared.ui.forms.SelectionSheet
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * Tracker Settings (iOS `TrackerSettingsView`), inside the full-screen Settings dialog: the
 * daily reset time, Manage Categories, and the two reset actions behind confirmations.
 */
@Composable
fun TrackerSettingsScreen(
    onManageCategories: () -> Unit, onResetDailyProgress: () -> Unit, onResetAll: () -> Unit, onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { TrackerSettingsViewModel(container.taskManager) }
    val context = LocalContext.current
    val is24Hour = DateFormat.is24HourFormat(context)
    val colors = AppColors.current
    var showingDayStartPicker by rememberSaveable { mutableStateOf(false) }
    var activeAlert by rememberSaveable { mutableStateOf<ResetAlert?>(null) }

    TrackerSettingsScaffold(title = stringResource(R.string.setting_tracker_header_title), onBack = onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            SettingsSectionHeader(stringResource(R.string.setting_tracker_day_section_title), topPadding = 16.dp)
            SettingsActionRow(
                icon = "clock.arrow.circlepath",
                title = stringResource(R.string.setting_tracker_day_start_title),
                value = viewModel.timeLabel(viewModel.dayStartMinutes, is24Hour),
                onClick = { showingDayStartPicker = true },
            )
            Text(
                stringResource(R.string.setting_tracker_day_start_note),
                fontSize = 12.sp,
                color = colors.textGray,
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 4.dp),
            )

            SettingsSectionHeader(stringResource(R.string.setting_tracker_category_title))
            SettingsActionRow(
                icon = "square.grid.2x2",
                title = stringResource(R.string.setting_tracker_manage_category_title),
                onClick = onManageCategories,
            )
            ResetRow(stringResource(R.string.setting_tracker_reset_daily_progress_title)) { activeAlert = ResetAlert.DAILY }
            ResetRow(stringResource(R.string.setting_tracker_reset_all_title)) { activeAlert = ResetAlert.ALL }
        }
    }

    if (showingDayStartPicker) {
        SelectionSheet(
            title = stringResource(R.string.setting_tracker_day_start_title),
            items = viewModel.dayStartChoices.map { ItemSelector(viewModel.timeLabel(it, is24Hour), it.toString(), it) },
            selectedValue = viewModel.dayStartMinutes.toString(),
            onSelect = { item -> item.item?.let(viewModel::changeDayStart) },
            onDismiss = { showingDayStartPicker = false },
        )
    }

    activeAlert?.let { alert ->
        AlertDialog(
            onDismissRequest = { activeAlert = null },
            title = { Text(stringResource(alert.titleRes)) },
            text = { Text(stringResource(alert.messageRes)) },
            confirmButton = {
                TextButton(onClick = {
                    activeAlert = null
                    when (alert) {
                        ResetAlert.DAILY -> onResetDailyProgress()
                        ResetAlert.ALL -> onResetAll()
                    }
                }) {
                    Text(stringResource(alert.resetButtonRes), color = TrackerColors.red)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeAlert = null }) {
                    Text(stringResource(R.string.setting_tracker_reset_daily_progress_alert_cancel_button))
                }
            },
        )
    }
}

private enum class ResetAlert(val titleRes: Int, val messageRes: Int, val resetButtonRes: Int) {
    DAILY(
        R.string.setting_tracker_reset_daily_progress_alert_title,
        R.string.setting_tracker_reset_daily_progress_alert_description,
        R.string.setting_tracker_reset_daily_progress_alert_reset_button,
    ),
    ALL(
        R.string.setting_tracker_reset_all_alert_title,
        R.string.setting_tracker_reset_all_alert_description,
        R.string.setting_tracker_reset_all_alert_reset_button,
    ),
}

@Composable
private fun ResetRow(title: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 14.sp, color = TrackerColors.red, modifier = Modifier.weight(1f))
        Icon(SymbolIcon.vector("xmark"), contentDescription = null, tint = TrackerColors.red, modifier = Modifier.size(18.dp))
    }
}

/**
 * The opaque sheet-coloured screen used inside the Settings dialog: a back arrow and title,
 * content kept to a readable width and clear of the system bars and cutouts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrackerSettingsScaffold(title: String, onBack: () -> Unit, content: @Composable BoxScope.() -> Unit) {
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
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = 760.dp).fillMaxSize(), content = content)
        }
    }
}
