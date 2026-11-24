package com.hasifofficial.hidayah.features.tracker.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.features.tracker.components.TrackerStatTile
import com.hasifofficial.hidayah.features.tracker.components.trackerHeroCard
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.launch

/**
 * The tracker calendar (iOS `TrackerCalendarView`): a month card with active / perfect / task
 * counts, a grid of days shaded by progress, and a month picker. Past days open their detail.
 */
@Composable
fun TrackerCalendarScreen(
    onSelectDay: (dayKey: String) -> Unit, onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { TrackerCalendarViewModel(container.taskManager) }
    val colors = AppColors.current
    var showingMonthPicker by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.appBackground,
        topBar = { AppTopBar(title = stringResource(R.string.tracker_calendar_title), onBack = onBack) },
    ) { padding ->
        ContentWidth(maxWidth = 640.dp, modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MonthCard(viewModel, onOpenPicker = { showingMonthPicker = true }, modifier = Modifier.loadAnimation(offset = 14.dp))
                WeekdayHeader(viewModel.weekdaySymbols, Modifier.loadAnimation(delayMillis = 50))
                DayGrid(viewModel, onSelectDay)
                Legend(Modifier.loadAnimation(delayMillis = 150))
            }
        }
    }

    if (showingMonthPicker) {
        MonthYearPickerSheet(
            viewModel = viewModel,
            onDismiss = { showingMonthPicker = false },
        )
    }
}

@Composable
private fun MonthCard(viewModel: TrackerCalendarViewModel, onOpenPicker: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val chooseMonth = stringResource(R.string.tracker_calendar_choose_month_title)
    Column(
        modifier
            .fillMaxWidth()
            .trackerHeroCard()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleChevron("chevron.left", stringResource(R.string.tracker_calendar_previous_month)) { viewModel.moveMonth(-1) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClickLabel = chooseMonth, onClick = onOpenPicker),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        viewModel.monthTitle,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                    )
                    Icon(SymbolIcon.vector("chevron.down"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(14.dp))
                }
                Text(
                    stringResource(R.string.tracker_calendar_active_summary, viewModel.activeDayCount),
                    fontSize = 12.sp,
                    color = colors.textGray,
                )
            }
            Text(
                stringResource(R.string.tracker_calendar_today),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.lightGreen,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.lightGreen.copy(alpha = 0.12f))
                    .clickable(role = Role.Button) { viewModel.goToToday() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
            CircleChevron("chevron.right", stringResource(R.string.tracker_calendar_next_month)) { viewModel.moveMonth(1) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrackerStatTile(
                icon = "checkmark.circle.fill",
                value = "${viewModel.activeDayCount}",
                label = stringResource(R.string.tracker_calendar_active_days),
                color = colors.lightGreen,
                modifier = Modifier.weight(1f),
            )
            TrackerStatTile(
                icon = "star.circle.fill",
                value = "${viewModel.perfectDayCount}",
                label = stringResource(R.string.tracker_calendar_perfect_days),
                color = TrackerColors.yellow,
                modifier = Modifier.weight(1f),
            )
            TrackerStatTile(
                icon = "bolt.fill",
                value = "${viewModel.completedTaskCount}",
                label = stringResource(R.string.tracker_calendar_tasks_completed),
                color = TrackerColors.yellow,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CircleChevron(icon: String, description: String, onClick: () -> Unit) {
    val colors = AppColors.current
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.appBackground.copy(alpha = 0.55f))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = null, tint = colors.title, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun WeekdayHeader(symbols: List<String>, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        symbols.forEach {
            Text(
                it,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textGray,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DayGrid(viewModel: TrackerCalendarViewModel, onSelectDay: (String) -> Unit) {
    val days = viewModel.monthDays
    val todayKey = viewModel.todayKey
    val monthTitle = viewModel.monthTitle
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        days.chunked(7).forEachIndexed { rowIndex, week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEachIndexed { columnIndex, day ->
                    val index = rowIndex * 7 + columnIndex
                    if (day == null) {
                        Spacer(Modifier.weight(1f).height(52.dp))
                    } else {
                        DayCell(
                            day = day,
                            isToday = day.dayKey == todayKey,
                            isFuture = viewModel.isFuture(day),
                            isBeforeStart = viewModel.isBeforeStart(day),
                            monthTitle = monthTitle,
                            onClick = { onSelectDay(day.dayKey) },
                            modifier = Modifier
                                .weight(1f)
                                .loadAnimation(delayMillis = minOf(index * 8, 250), offset = 8.dp),
                        )
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: TrackerCalendarDay,
    isToday: Boolean,
    isFuture: Boolean,
    isBeforeStart: Boolean,
    monthTitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val progress = day.record?.progress ?: 0.0
    val isComplete = progress >= 1
    val shape = RoundedCornerShape(12.dp)
    val background = when {
        isBeforeStart -> Color.Gray.copy(alpha = 0.04f)
        progress >= 1 -> colors.lightGreen.copy(alpha = 0.14f)
        progress > 0 -> colors.lightGreen.copy(alpha = 0.08f)
        else -> Color.Gray.copy(alpha = 0.06f)
    }
    val description = stringResource(R.string.tracker_calendar_day_accessibility, day.dayNumber, monthTitle, (progress * 100).toInt())
    Column(
        modifier
            .height(52.dp)
            .alpha(if (isFuture) 0.3f else 1f)
            .clip(shape)
            .background(background)
            .border(1.5.dp, if (isToday) colors.lightGreen else Color.Transparent, shape)
            .clickable(enabled = !isFuture, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (isToday) selected = true
                if (isFuture) disabled() else onClick { onClick(); true }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
    ) {
        Text(
            "${day.dayNumber}",
            fontSize = 14.sp,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            color = if (isComplete) colors.lightGreen else colors.title,
        )
        Box(Modifier.width(24.dp).height(3.dp).clip(CircleShape).background(colors.textGray.copy(alpha = 0.12f))) {
            if (progress > 0) {
                Box(
                    Modifier
                        .width((24 * progress.coerceAtMost(1.0)).dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(colors.lightGreen),
                )
            }
        }
    }
}

@Composable
private fun Legend(modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Row(
        modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LegendItem(colors.lightGreen, stringResource(R.string.tracker_calendar_complete))
        LegendItem(colors.lightGreen.copy(alpha = 0.18f), stringResource(R.string.tracker_calendar_partial))
        LegendItem(Color.Gray.copy(alpha = 0.12f), stringResource(R.string.tracker_calendar_missed))
    }
}

@Composable
private fun LegendItem(color: Color, title: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(title, fontSize = 11.sp, color = AppColors.current.textGray)
    }
}

/**
 * Choose Month sheet (iOS wheel pickers): step through years and tap a month, then Go.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthYearPickerSheet(viewModel: TrackerCalendarViewModel, onDismiss: () -> Unit) {
    val colors = AppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    var month by rememberSaveable { mutableIntStateOf(viewModel.displayedMonth.monthValue) }
    var year by rememberSaveable { mutableIntStateOf(viewModel.displayedMonth.year) }
    val years = viewModel.yearRange

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = colors.sheetBackground) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = close) {
                    Text(stringResource(R.string.tracker_calendar_cancel), color = MaterialTheme.colorScheme.onSurface)
                }
                Text(
                    stringResource(R.string.tracker_calendar_choose_month_title),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                TextButton(onClick = {
                    viewModel.goTo(year, month)
                    close()
                }) {
                    Text(stringResource(R.string.tracker_calendar_go), color = colors.lightGreen, fontWeight = FontWeight.SemiBold)
                }
            }

            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (year > years.first) year-- }, enabled = year > years.first) {
                        Icon(SymbolIcon.vector("chevron.left"), contentDescription = stringResource(R.string.tracker_calendar_year_title))
                    }
                    Text(
                        "$year",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.title,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { if (year < years.last) year++ }, enabled = year < years.last) {
                        Icon(SymbolIcon.vector("chevron.right"), contentDescription = stringResource(R.string.tracker_calendar_year_title))
                    }
                }
                viewModel.monthNames.chunked(3).forEachIndexed { rowIndex, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEachIndexed { columnIndex, name ->
                            val value = rowIndex * 3 + columnIndex + 1
                            val isSelected = value == month
                            Text(
                                name,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) Color.White else colors.title,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) colors.lightGreen else colors.backgroundGray)
                                    .clickable(role = Role.RadioButton) { month = value }
                                    .semantics { selected = isSelected }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
