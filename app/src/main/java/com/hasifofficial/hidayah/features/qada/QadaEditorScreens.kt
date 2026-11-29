package com.hasifofficial.hidayah.features.qada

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.fasting.QadaYear
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.AppDestructiveButton
import com.hasifofficial.hidayah.shared.ui.forms.AppFormCard
import com.hasifofficial.hidayah.shared.ui.forms.AppFormScreen
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import java.time.LocalDate
import kotlin.math.roundToInt

private const val MILLIS_PER_DAY = 86_400_000L

/**
 * The Ramadan editor, pushed over the Qada screen: adds a Ramadan with the days owed, or, with
 * [hijriYear], changes or removes that one.
 */
@Composable
fun QadaYearEditorScreen(hijriYear: Int?, onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { QadaYearEditorViewModel(container.qadaManager, container.context.applicationContext, hijriYear) }
    val colors = AppColors.current
    val editing = viewModel.editing
    var confirmsRemoval by rememberSaveable { mutableStateOf(false) }

    if (viewModel.isMissing) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    AppFormScreen(
        title = stringResource(if (viewModel.isEditing) R.string.qada_edit_year else R.string.qada_add_year),
        onBack = onBack,
    ) {
        QadaFormHeader(
            illustration = if (editing?.isComplete == true) Illustration.qadaMoonFull else Illustration.qadaMoon,
            title = stringResource(if (viewModel.isEditing) R.string.qada_edit_year_intro_title else R.string.qada_add_year_intro_title),
            subtitle = stringResource(R.string.qada_year_intro_subtitle),
        )

        AppFormCard(title = stringResource(R.string.qada_year_section)) {
            FieldLabel(stringResource(R.string.qada_year_label)) {
                if (viewModel.isEditing) {
                    FieldBox { Text(viewModel.yearTitle(viewModel.hijriYear), fontSize = 15.sp, color = colors.title) }
                } else {
                    YearMenu(viewModel.addableYears, viewModel.hijriYear, viewModel::yearTitle) { viewModel.hijriYear = it }
                }
            }
            FieldLabel(stringResource(R.string.qada_days_owed_label)) {
                FieldBox {
                    AnimatedContent(targetState = viewModel.owedDays, label = "qadaOwedDays", modifier = Modifier.weight(1f)) { days ->
                        Text(viewModel.daysText(days), fontSize = 15.sp, color = colors.title)
                    }
                    Stepper(
                        value = viewModel.owedDays,
                        range = viewModel.minimumDays..QadaYear.MAX_OWED_DAYS,
                        onValueChange = { viewModel.owedDays = it },
                    )
                }
                editing?.takeIf { it.madeUpDays > 0 }?.let {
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
            isEnabled = viewModel.canSave,
            onClick = {
                viewModel.save()
                onBack()
            },
        )

        if (viewModel.isEditing) {
            AppDestructiveButton(
                title = stringResource(R.string.qada_remove_year),
                icon = "trash",
                onClick = { confirmsRemoval = true },
            )
        }
    }

    if (confirmsRemoval) {
        AlertDialog(
            onDismissRequest = { confirmsRemoval = false },
            title = { Text(stringResource(R.string.qada_remove_year_title, viewModel.yearTitle(viewModel.hijriYear))) },
            text = { Text(stringResource(R.string.qada_remove_year_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmsRemoval = false
                    viewModel.remove()
                    onBack()
                }) {
                    Text(stringResource(R.string.qada_remove_year), color = TrackerColors.red)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmsRemoval = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}

/** Log a Fast, pushed over the Qada screen: logs a Qada fast today or on an earlier day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QadaLogFastScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { QadaLogFastViewModel(container.qadaManager, container.context.applicationContext) }
    val colors = AppColors.current
    val today = viewModel.today
    val todayMillis = today.toEpochDay() * MILLIS_PER_DAY
    val state = rememberDatePickerState(
        initialSelectedDateMillis = minOf(viewModel.initialDate, today).toEpochDay() * MILLIS_PER_DAY,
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

    AppFormScreen(title = stringResource(R.string.qada_log_fast_title), onBack = onBack) {
        AppFormCard(title = stringResource(R.string.qada_log_date_section)) {
            DatePicker(
                state = state,
                modifier = Modifier.scaleToFitWidth(DATE_PICKER_WIDTH),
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
                val message = viewModel.logFast(date)
                if (message != null) error = message else onBack()
            },
        )
    }
}

/** Material's date picker is laid out at this fixed width; narrower and its last column is cut off. */
private val DATE_PICKER_WIDTH = 360.dp

/**
 * Lays the content out at [width] and, when there's less room (small phones, larger display size),
 * scales it down to fit instead of clipping it. Touches follow the scaled layer.
 */
private fun Modifier.scaleToFitWidth(width: Dp): Modifier = layout { measurable, constraints ->
    val naturalWidth = width.roundToPx()
    if (!constraints.hasBoundedWidth || constraints.maxWidth >= naturalWidth) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val scale = constraints.maxWidth.toFloat() / naturalWidth
    val placeable = measurable.measure(
        constraints.copy(minWidth = naturalWidth, maxWidth = naturalWidth, minHeight = 0, maxHeight = Constraints.Infinity),
    )
    layout(constraints.maxWidth, (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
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
