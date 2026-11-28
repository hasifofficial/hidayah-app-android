package com.hasifofficial.hidayah.features.qada.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.fasting.QadaYear
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.features.tracker.taskeditor.TrackerFormSheet
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.AppDestructiveButton
import com.hasifofficial.hidayah.shared.ui.forms.AppFormCard
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

/** Adds a Ramadan with the days owed, or changes or removes one. */
sealed interface QadaYearEditorMode {
    /** [years] are the Hijri years that can be added, newest first. */
    data class Add(val years: List<Int>) : QadaYearEditorMode
    data class Edit(val year: QadaYear) : QadaYearEditorMode
}

@Composable
fun QadaYearEditorSheet(
    mode: QadaYearEditorMode,
    yearTitle: (Int) -> String,
    daysText: (Int) -> String,
    onSave: (hijriYear: Int, owedDays: Int) -> Unit,
    onRemove: (hijriYear: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AppColors.current
    val editing = mode as? QadaYearEditorMode.Edit
    var hijriYear by rememberSaveable {
        mutableIntStateOf(editing?.year?.hijriYear ?: (mode as QadaYearEditorMode.Add).years.firstOrNull() ?: 0)
    }
    var owedDays by rememberSaveable { mutableIntStateOf(editing?.year?.owedDays ?: 1) }
    var confirmsRemoval by remember { mutableStateOf(false) }
    // Days already made up can't be owed away.
    val minimumDays = maxOf(editing?.year?.madeUpDays ?: 0, 1)
    var removeRequested by remember { mutableStateOf(false) }

    TrackerFormSheet(
        title = stringResource(if (editing != null) R.string.qada_edit_year else R.string.qada_add_year),
        onDismiss = {
            if (removeRequested) onRemove(hijriYear)
            onDismiss()
        },
    ) { close ->
        QadaFormHeader(
            illustration = if (editing?.year?.isComplete == true) Illustration.qadaMoonFull else Illustration.qadaMoon,
            title = stringResource(if (editing != null) R.string.qada_edit_year_intro_title else R.string.qada_add_year_intro_title),
            subtitle = stringResource(R.string.qada_year_intro_subtitle),
        )

        AppFormCard(title = stringResource(R.string.qada_year_section)) {
            FieldLabel(stringResource(R.string.qada_year_label)) {
                when (mode) {
                    is QadaYearEditorMode.Add -> YearMenu(mode.years, hijriYear, yearTitle) { hijriYear = it }
                    is QadaYearEditorMode.Edit -> FieldBox { Text(yearTitle(hijriYear), fontSize = 15.sp, color = colors.title) }
                }
            }
            FieldLabel(stringResource(R.string.qada_days_owed_label)) {
                FieldBox {
                    AnimatedContent(targetState = owedDays, label = "qadaOwedDays", modifier = Modifier.weight(1f)) { days ->
                        Text(daysText(days), fontSize = 15.sp, color = colors.title)
                    }
                    Stepper(
                        value = owedDays,
                        range = minimumDays..QadaYear.MAX_OWED_DAYS,
                        onValueChange = { owedDays = it },
                    )
                }
                editing?.year?.takeIf { it.madeUpDays > 0 }?.let {
                    Text(
                        stringResource(R.string.qada_already_made_up, it.madeUpDays),
                        fontSize = 12.sp,
                        color = colors.textGray,
                    )
                }
            }
        }

        AppPrimaryButton(
            title = stringResource(R.string.qada_save_year),
            icon = "checkmark",
            isEnabled = hijriYear > 0,
            onClick = {
                onSave(hijriYear, owedDays)
                close()
            },
        )

        if (editing != null) {
            AppDestructiveButton(
                title = stringResource(R.string.qada_remove_year),
                icon = "trash",
                onClick = { confirmsRemoval = true },
            )
        }

        if (confirmsRemoval) {
            AlertDialog(
                onDismissRequest = { confirmsRemoval = false },
                title = { Text(stringResource(R.string.qada_remove_year_title, yearTitle(hijriYear))) },
                text = { Text(stringResource(R.string.qada_remove_year_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmsRemoval = false
                        removeRequested = true
                        close()
                    }) {
                        Text(stringResource(R.string.qada_remove_year), color = TrackerColors.red)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmsRemoval = false }) { Text(stringResource(R.string.qada_cancel)) }
                },
            )
        }
    }
}

/**
 * Logs a Qada fast, today or on an earlier day.
 *
 * @param onLog logs the fast and returns an error to show, or null on success.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QadaLogFastSheet(
    today: LocalDate,
    initialDate: LocalDate,
    onLog: (LocalDate) -> String?,
    onDismiss: () -> Unit,
) {
    val colors = AppColors.current
    val todayMillis = today.toEpochDay() * MILLIS_PER_DAY
    val state = rememberDatePickerState(
        initialSelectedDateMillis = minOf(initialDate, today).toEpochDay() * MILLIS_PER_DAY,
        yearRange = (today.year - 30)..today.year,
        selectableDates = remember(todayMillis) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
                override fun isSelectableYear(year: Int) = year <= today.year
            }
        },
    )
    var error by remember { mutableStateOf<String?>(null) }
    val selected = state.selectedDateMillis?.let { LocalDate.ofEpochDay(Math.floorDiv(it, MILLIS_PER_DAY)) }
    LaunchedEffect(selected) { error = null }

    TrackerFormSheet(title = stringResource(R.string.qada_log_fast_title), onDismiss = onDismiss) { close ->
        AppFormCard(title = stringResource(R.string.qada_log_date_section)) {
            DatePicker(
                state = state,
                title = null,
                headline = null,
                showModeToggle = false,
                colors = DatePickerDefaults.colors(
                    containerColor = Color.Transparent,
                    selectedDayContainerColor = colors.lightGreen,
                    todayDateBorderColor = colors.lightGreen,
                    todayContentColor = colors.lightGreen,
                    selectedYearContainerColor = colors.lightGreen,
                ),
            )
            error?.let { message ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        SymbolIcon.vector("exclamationmark.circle.fill"),
                        contentDescription = null,
                        tint = TrackerColors.orange,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(message, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TrackerColors.orange)
                }
            }
        }

        AppPrimaryButton(
            title = stringResource(R.string.qada_log_fast),
            icon = "checkmark",
            isEnabled = selected != null,
            onClick = {
                val date = selected ?: return@AppPrimaryButton
                val message = onLog(date)
                if (message != null) error = message else close()
            },
        )
    }
}

/** The form header with a 3D illustration in place of the icon tile. */
@Composable
private fun QadaFormHeader(illustration: Int, title: String, subtitle: String) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(listOf(colors.lightGreen.copy(alpha = 0.12f), colors.backgroundGray)),
                shape,
            )
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        IllustrationImage(illustration, 46.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.title)
            Text(subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = colors.textGray)
        }
    }
}

@Composable
private fun FieldLabel(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AppColors.current.textGray)
        content()
    }
}

@Composable
private fun FieldBox(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.current.appBackground.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun YearMenu(years: List<Int>, selection: Int, yearTitle: (Int) -> String, onSelect: (Int) -> Unit) {
    val colors = AppColors.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        FieldBox(Modifier.clickable(role = Role.DropdownList) { expanded = true }) {
            Text(yearTitle(selection), fontSize = 15.sp, color = colors.title, modifier = Modifier.weight(1f))
            Icon(
                SymbolIcon.vector("chevron.up.chevron.down"),
                contentDescription = null,
                tint = colors.textGray,
                modifier = Modifier.size(16.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            years.forEach { year ->
                DropdownMenuItem(
                    text = { Text(yearTitle(year)) },
                    trailingIcon = if (year == selection) {
                        { Icon(SymbolIcon.vector("checkmark"), contentDescription = null) }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelect(year)
                    },
                )
            }
        }
    }
}

/** A − / + pair, like a SwiftUI Stepper. */
@Composable
private fun Stepper(value: Int, range: IntRange, onValueChange: (Int) -> Unit) {
    val colors = AppColors.current
    val buttonColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = colors.lightGreen.copy(alpha = 0.14f),
        contentColor = colors.lightGreen,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilledTonalIconButton(
            onClick = { onValueChange(value - 1) },
            enabled = value > range.first,
            colors = buttonColors,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(SymbolIcon.vector("minus"), contentDescription = stringResource(R.string.qada_days_decrease), modifier = Modifier.size(16.dp))
        }
        FilledTonalIconButton(
            onClick = { onValueChange(value + 1) },
            enabled = value < range.last,
            colors = buttonColors,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(SymbolIcon.vector("plus"), contentDescription = stringResource(R.string.qada_days_increase), modifier = Modifier.size(16.dp))
        }
    }
}
