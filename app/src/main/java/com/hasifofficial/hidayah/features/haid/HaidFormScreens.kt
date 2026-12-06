package com.hasifofficial.hidayah.features.haid

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.core.models.haid.HaidPeriod
import com.hasifofficial.hidayah.features.haid.components.HaidFormError
import com.hasifofficial.hidayah.features.haid.components.HaidFormSection
import com.hasifofficial.hidayah.features.haid.components.HaidNoteCard
import com.hasifofficial.hidayah.features.haid.components.HaidPalette
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.AppFormScreen
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.forms.SegmentedPicker
import com.hasifofficial.hidayah.shared.ui.modifiers.DATE_PICKER_WIDTH
import com.hasifofficial.hidayah.shared.ui.modifiers.scaleToFitWidth
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

private const val MILLIS_PER_DAY = 86_400_000L

/** The editor's dates show the year, like the iOS compact date picker. */
private val fieldDateFormatter: DateTimeFormatter get() = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** A usual haid length, for the end day a new past period starts with. */
private const val USUAL_LENGTH_DAYS = 7L

@Composable
private fun rememberHaidViewModel(): HaidViewModel {
    val container = LocalAppContainer.current
    return viewModel { HaidViewModel(container.haidManager, container.context.applicationContext) }
}

/** Start a period: haid or nifas, and its first day (the day of birth for nifas). */
@Composable
fun HaidStartScreen(initialKind: BleedingKind, onBack: () -> Unit) {
    val viewModel = rememberHaidViewModel()
    val view = LocalView.current
    val colors = AppColors.current
    val today = viewModel.today
    var kind by rememberSaveable { mutableStateOf(initialKind) }
    var date by rememberSaveable { mutableStateOf(today) }
    var error by remember { mutableStateOf<String?>(null) }

    AppFormScreen(title = stringResource(R.string.haid_start_title), onBack = onBack) {
        HaidFormSection(title = stringResource(R.string.haid_kind_section)) {
            KindPicker(kind) { kind = it }
            if (kind == BleedingKind.NIFAS) {
                Text(stringResource(R.string.haid_nifas_miscarriage_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.textGray)
            }
        }

        HaidFormSection(
            title = stringResource(if (kind == BleedingKind.NIFAS) R.string.haid_start_birth_section else R.string.haid_start_date_section),
        ) {
            InlineDatePicker(selected = date, min = null, max = today) {
                date = it
                error = null
            }
            HaidFormError(error)
        }

        AppPrimaryButton(
            title = stringResource(R.string.haid_action_start_confirm),
            icon = "checkmark",
            isEnabled = true,
            onClick = {
                val message = viewModel.start(kind, date)
                if (message != null) {
                    error = message
                } else {
                    AppHaptics.success(view)
                    onBack()
                }
            },
        )
    }
}

/** End the ongoing period: its last day of bleeding. */
@Composable
fun HaidEndScreen(onBack: () -> Unit) {
    val viewModel = rememberHaidViewModel()
    val view = LocalView.current
    val today = viewModel.today
    val start = viewModel.ongoingPeriod?.startDate ?: today
    var date by rememberSaveable { mutableStateOf(today) }
    var error by remember { mutableStateOf<String?>(null) }

    AppFormScreen(title = stringResource(R.string.haid_end_title), onBack = onBack) {
        HaidFormSection(title = stringResource(R.string.haid_end_date_section)) {
            InlineDatePicker(selected = date, min = start, max = today) {
                date = it
                error = null
            }
            HaidFormError(error)
        }

        AppPrimaryButton(
            title = stringResource(R.string.haid_action_end),
            icon = "checkmark",
            isEnabled = true,
            onClick = {
                val message = viewModel.end(date)
                if (message != null) {
                    error = message
                } else {
                    AppHaptics.success(view)
                    onBack()
                }
            },
        )
    }
}

/**
 * Log a whole past period from [startDate], or, with [periodId], edit or delete that one.
 */
@Composable
fun HaidEditorScreen(periodId: String?, startDate: LocalDate?, onBack: () -> Unit) {
    val viewModel = rememberHaidViewModel()
    val colors = AppColors.current
    val today = viewModel.today
    val original = remember(periodId) {
        periodId?.let { id -> runCatching { UUID.fromString(id) }.getOrNull()?.let(viewModel::period) }
    }

    if (periodId != null && original == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val addStart = startDate ?: today
    var kind by rememberSaveable { mutableStateOf(original?.kind ?: BleedingKind.HAID) }
    var start by rememberSaveable { mutableStateOf(original?.startDate ?: addStart) }
    var end by rememberSaveable {
        mutableStateOf(original?.endDate ?: if (original != null) today else minOf(addStart.plusDays(USUAL_LENGTH_DAYS - 1), today))
    }
    var isOngoing by rememberSaveable { mutableStateOf(original?.isOngoing ?: false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmsDelete by rememberSaveable { mutableStateOf(false) }

    val canBeOngoing = viewModel.canBeOngoing(original?.id, start)
    val leavesOngoing = isOngoing && canBeOngoing

    AppFormScreen(
        title = stringResource(if (original == null) R.string.haid_editor_add_title else R.string.haid_editor_edit_title),
        onBack = onBack,
    ) {
        HaidFormSection(title = stringResource(R.string.haid_kind_section)) {
            KindPicker(kind) {
                kind = it
                error = null
            }
        }

        HaidFormSection(title = stringResource(R.string.haid_editor_dates_section)) {
            DateField(
                label = stringResource(R.string.haid_editor_start),
                date = start,
                text = start.format(fieldDateFormatter),
                min = null,
                max = today,
            ) {
                start = it
                error = null
            }
            if (canBeOngoing) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.haid_editor_ongoing), fontSize = 15.sp, color = colors.title, modifier = Modifier.weight(1f))
                    Switch(
                        checked = isOngoing,
                        onCheckedChange = { isOngoing = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = HaidPalette.rose, checkedThumbColor = Color.White),
                    )
                }
            }
            if (!leavesOngoing) {
                DateField(
                    label = stringResource(R.string.haid_editor_end),
                    date = end,
                    text = end.format(fieldDateFormatter),
                    min = start,
                    max = maxOf(start, today),
                ) {
                    end = it
                    error = null
                }
            }
            HaidFormError(error)
        }

        original?.let { period ->
            viewModel.manager.notices(period).map(viewModel::noticeText).forEach { notice ->
                HaidNoteCard(icon = "exclamationmark.circle", text = notice, tint = TrackerColors.orange)
            }
        }

        AppPrimaryButton(
            title = stringResource(R.string.haid_editor_save),
            icon = "checkmark",
            isEnabled = true,
            onClick = {
                val endDate = if (leavesOngoing) null else end
                val period = original?.copy(kind = kind, startDate = start, endDate = endDate)
                    // A past period logged late needs no ghusl reminder.
                    ?: HaidPeriod(kind = kind, startDate = start, endDate = endDate, isGhuslAcknowledged = true)
                val message = viewModel.save(period, isNew = original == null)
                if (message != null) error = message else onBack()
            },
        )

        if (original != null) {
            // A plain destructive text button, as on iOS; not the tinted AppDestructiveButton.
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { confirmsDelete = true }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(SymbolIcon.vector("trash"), contentDescription = null, tint = TrackerColors.red, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.haid_editor_delete), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TrackerColors.red)
            }
        }
    }

    if (confirmsDelete && original != null) {
        AlertDialog(
            onDismissRequest = { confirmsDelete = false },
            title = { Text(stringResource(R.string.haid_delete_title)) },
            text = { Text(stringResource(R.string.haid_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmsDelete = false
                    viewModel.periodPendingDeletion = original
                    viewModel.confirmDeletion()
                    onBack()
                }) {
                    Text(stringResource(R.string.haid_editor_delete), color = TrackerColors.red)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmsDelete = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}

@Composable
private fun KindPicker(kind: BleedingKind, onSelect: (BleedingKind) -> Unit) {
    val context = LocalContext.current
    SegmentedPicker(
        options = BleedingKind.entries.map { HaidViewModel.kindName(context, it) },
        selectedIndex = BleedingKind.entries.indexOf(kind),
        onSelect = { onSelect(BleedingKind.entries[it]) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
private fun selectableDates(min: LocalDate?, max: LocalDate): SelectableDates {
    val minMillis = min?.toEpochDay()?.times(MILLIS_PER_DAY)
    val maxMillis = max.toEpochDay() * MILLIS_PER_DAY
    return object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long) =
            utcTimeMillis <= maxMillis && (minMillis == null || utcTimeMillis >= minMillis)

        override fun isSelectableYear(year: Int) = year <= max.year && (min == null || year >= min.year)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun haidDatePickerColors() = DatePickerDefaults.colors(
    containerColor = Color.Transparent,
    selectedDayContainerColor = HaidPalette.rose,
    todayDateBorderColor = HaidPalette.rose,
    todayContentColor = HaidPalette.rose,
    selectedYearContainerColor = HaidPalette.rose,
)

/** A month calendar for picking one day between [min] and [max]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InlineDatePicker(selected: LocalDate, min: LocalDate?, max: LocalDate, onSelect: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selected.coerceIn(min, max).toEpochDay() * MILLIS_PER_DAY,
        yearRange = (min?.year ?: (max.year - 30))..max.year,
        selectableDates = remember(min, max) { selectableDates(min, max) },
    )
    val picked = state.selectedDateMillis?.let { LocalDate.ofEpochDay(Math.floorDiv(it, MILLIS_PER_DAY)) }
    LaunchedEffect(picked) { picked?.let { if (it != selected) onSelect(it) } }

    DatePicker(
        state = state,
        modifier = Modifier.scaleToFitWidth(DATE_PICKER_WIDTH),
        title = null,
        headline = null,
        showModeToggle = false,
        colors = haidDatePickerColors(),
    )
}

/** A labelled date that opens a picker dialog, for forms with more than one date. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(label: String, date: LocalDate, text: String, min: LocalDate?, max: LocalDate, onSelect: (LocalDate) -> Unit) {
    val colors = AppColors.current
    var showsPicker by rememberSaveable { mutableStateOf(false) }

    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button) { showsPicker = true }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, color = colors.title, modifier = Modifier.weight(1f))
        Row(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(HaidPalette.rose.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = HaidPalette.roseText)
            Icon(SymbolIcon.vector("calendar"), contentDescription = null, tint = HaidPalette.roseText, modifier = Modifier.size(15.dp))
        }
    }

    if (showsPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.coerceIn(min, max).toEpochDay() * MILLIS_PER_DAY,
            yearRange = (min?.year ?: (max.year - 30))..max.year,
            selectableDates = remember(min, max) { selectableDates(min, max) },
        )
        DatePickerDialog(
            onDismissRequest = { showsPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onSelect(LocalDate.ofEpochDay(Math.floorDiv(it, MILLIS_PER_DAY))) }
                    showsPicker = false
                }) { Text(stringResource(R.string.common_ok), color = HaidPalette.rose) }
            },
            dismissButton = {
                TextButton(onClick = { showsPicker = false }) { Text(stringResource(R.string.common_cancel), color = HaidPalette.rose) }
            },
        ) {
            DatePicker(state = state, showModeToggle = false, colors = haidDatePickerColors())
        }
    }
}

private fun LocalDate.coerceIn(min: LocalDate?, max: LocalDate): LocalDate = when {
    isAfter(max) -> max
    min != null && isBefore(min) -> min
    else -> this
}
