package com.hasifofficial.hidayah.features.haid.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.features.haid.HaidViewModel
import com.hasifofficial.hidayah.features.haid.components.HaidFilledButton
import com.hasifofficial.hidayah.features.haid.components.HaidFormError
import com.hasifofficial.hidayah.features.haid.components.HaidHistoryRow
import com.hasifofficial.hidayah.features.haid.components.HaidOutlineButton
import com.hasifofficial.hidayah.features.haid.components.HaidPalette
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.AppGradientBackground
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import java.time.LocalDate
import java.util.UUID

/**
 * A month of haid and nifas days, the expected window and Ramadan. Tapping a day starts or ends
 * a period there, logs a past one or edits the period it is in.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaidCalendarScreen(onAdd: (LocalDate) -> Unit, onEdit: (UUID) -> Unit, onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { HaidCalendarViewModel(container.haidManager, container.context.applicationContext) }
    val view = LocalView.current
    var error by remember { mutableStateOf<String?>(null) }

    LifecycleResumeEffect(Unit) {
        container.haidManager.reload()
        onPauseOrDispose { }
    }

    AppGradientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { AppTopBar(title = stringResource(R.string.haid_calendar_title), onBack = onBack) },
        ) { padding ->
            ContentWidth(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    MonthCard(viewModel) { date ->
                        error = null
                        viewModel.selectedDay = date
                    }
                    MonthList(viewModel, onEdit)
                }
            }
        }
    }

    viewModel.selectedDay?.let { date ->
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectedDay = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = AppColors.current.sheetBackground,
        ) {
            DaySheet(viewModel, date, error) { action ->
                when (val result = viewModel.perform(action, date)) {
                    HaidCalendarViewModel.ActionResult.Done -> {
                        AppHaptics.success(view)
                        viewModel.selectedDay = null
                    }
                    is HaidCalendarViewModel.ActionResult.AddPast -> {
                        viewModel.selectedDay = null
                        onAdd(result.startDate)
                    }
                    is HaidCalendarViewModel.ActionResult.EditPeriod -> {
                        viewModel.selectedDay = null
                        onEdit(result.id)
                    }
                    is HaidCalendarViewModel.ActionResult.Failed -> error = result.message
                }
            }
        }
    }
}

@Composable
private fun MonthCard(viewModel: HaidCalendarViewModel, onSelectDay: (LocalDate) -> Unit) {
    val colors = AppColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.backgroundGray)
            .pointerInput(Unit) {
                var total = 0f
                val threshold = 40.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -threshold) viewModel.showNextMonth() else if (total > threshold) viewModel.showPreviousMonth()
                    },
                    onHorizontalDrag = { _, amount -> total += amount },
                )
            }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MonthHeader(viewModel)

        // Weekdays sit 4dp above the first week, as in the iOS grid.
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            viewModel.weekdaySymbols.forEach { symbol ->
                Text(
                    symbol,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textGray,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f).clearAndSetSemantics { },
                )
            }
        }

        AnimatedContent(
            targetState = viewModel.month,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally { if (forward) it / 4 else -it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { if (forward) -it / 4 else it / 4 } + fadeOut())
            },
            label = "haidMonth",
        ) { _ ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                viewModel.days.chunked(7).forEach { week ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { day ->
                            DayCell(day, Modifier.weight(1f)) { if (!day.isFuture) onSelectDay(day.date) }
                        }
                    }
                }
            }
        }
        }

        Legend()
    }
}

@Composable
private fun MonthHeader(viewModel: HaidCalendarViewModel) {
    val colors = AppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = viewModel::showPreviousMonth) {
            Icon(SymbolIcon.vector("chevron.left"), contentDescription = stringResource(R.string.haid_calendar_previous), tint = colors.title)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                viewModel.monthTitle,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
                modifier = Modifier.semantics { heading() },
            )
            Text(viewModel.hijriMonthTitle, fontSize = 12.sp, color = colors.textGray)
        }
        IconButton(onClick = viewModel::showNextMonth, enabled = viewModel.canShowNextMonth) {
            Icon(
                SymbolIcon.vector("chevron.right"),
                contentDescription = stringResource(R.string.haid_calendar_next),
                tint = if (viewModel.canShowNextMonth) colors.title else colors.textGray.copy(alpha = 0.35f),
            )
        }
    }
}

@Composable
private fun DayCell(day: HaidCalendarViewModel.Day, modifier: Modifier, onClick: () -> Unit) {
    val colors = AppColors.current
    val rose = HaidPalette.rose
    val green = colors.lightGreen
    val todayRing = colors.title.copy(alpha = 0.5f)
    val fill = day.kind?.let { HaidPalette.color(it) } ?: Color.Transparent
    val foreground = when {
        day.kind != null -> Color.White
        day.isFuture -> colors.textGray
        else -> colors.title
    }
    val kindName = day.kind?.let { HaidViewModel.kindName(androidx.compose.ui.platform.LocalContext.current, it) }
    val expectedLabel = stringResource(R.string.haid_calendar_expected)
    val ramadanLabel = stringResource(R.string.haid_calendar_ramadan)
    val description = buildList {
        add(day.dayNumber)
        if (kindName != null) add(kindName) else if (day.isExpected) add(expectedLabel)
        if (day.isRamadan) add(ramadanLabel)
    }.joinToString(", ")

    Column(
        modifier
            .height(42.dp)
            .alpha(if (day.isInMonth) 1f else 0.35f)
            .clip(RoundedCornerShape(9.dp))
            .background(fill)
            .drawBehind {
                val radius = CornerRadius(9.dp.toPx())
                val stroke = 1.5.dp.toPx()
                if (day.isExpected && day.kind == null) {
                    drawRoundRect(
                        color = rose,
                        topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                        size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                        cornerRadius = radius,
                        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))),
                    )
                } else if (day.isRamadan) {
                    drawRoundRect(
                        color = green,
                        topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                        size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                        cornerRadius = radius,
                        style = Stroke(width = stroke),
                    )
                }
                if (day.isToday) {
                    val inset = 3.dp.toPx()
                    drawRoundRect(
                        color = todayRing,
                        topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
            .clickable(enabled = !day.isFuture, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(day.dayNumber, fontSize = 14.sp, lineHeight = 16.sp, fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium, color = foreground)
        Text(day.hijriDay, fontSize = 10.sp, lineHeight = 12.sp, color = foreground.copy(alpha = 0.7f))
    }
}

@Composable
private fun Legend() {
    val colors = AppColors.current
    val rose = HaidPalette.rose
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendItem(stringResource(R.string.haid_kind_haid)) { Modifier.background(rose, RoundedCornerShape(3.dp)) }
        LegendItem(stringResource(R.string.haid_kind_nifas)) { Modifier.background(HaidPalette.nifas, RoundedCornerShape(3.dp)) }
        LegendItem(stringResource(R.string.haid_calendar_expected)) {
            Modifier.drawBehind {
                drawRoundRect(
                    color = rose,
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))),
                )
            }
        }
        LegendItem(stringResource(R.string.haid_calendar_ramadan)) {
            Modifier.border(BorderStroke(1.5.dp, colors.lightGreen), RoundedCornerShape(3.dp))
        }
    }
}

@Composable
private fun LegendItem(title: String, swatchSize: Dp = 11.dp, swatch: @Composable () -> Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(swatchSize).then(swatch()))
        Text(title, fontSize = 11.sp, color = AppColors.current.textGray)
    }
}

@Composable
private fun MonthList(viewModel: HaidCalendarViewModel, onEdit: (UUID) -> Unit) {
    val colors = AppColors.current
    val periods = viewModel.monthPeriods
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.backgroundGray)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.haid_calendar_this_month),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            modifier = Modifier.semantics { heading() },
        )
        if (periods.isEmpty()) {
            Text(stringResource(R.string.haid_calendar_month_empty), fontSize = 13.sp, color = colors.textGray)
        }
        periods.forEach { period ->
            HaidHistoryRow(HaidViewModel.HistoryRow(period.id, period.kind, period.title, period.detail, hasNotice = false)) {
                onEdit(period.id)
            }
        }
    }
}

@Composable
private fun DaySheet(
    viewModel: HaidCalendarViewModel,
    date: LocalDate,
    error: String?,
    onAction: (HaidCalendarViewModel.DayAction) -> Unit,
) {
    val colors = AppColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(viewModel.title(date), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.title)
            Text(viewModel.subtitle(date), fontSize = 13.sp, color = colors.textGray)
        }
        viewModel.actions(date).forEach { action ->
            val title = viewModel.actionTitle(action)
            when (action) {
                is HaidCalendarViewModel.DayAction.Start, HaidCalendarViewModel.DayAction.EndHere ->
                    HaidFilledButton(title, { onAction(action) })
                else -> HaidOutlineButton(title, { onAction(action) })
            }
        }
        HaidFormError(error)
    }
}
