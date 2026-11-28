package com.hasifofficial.hidayah.features.qada

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.fasting.QadaFast
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.qada.components.QadaLogFastSheet
import com.hasifofficial.hidayah.features.qada.components.QadaMoonHero
import com.hasifofficial.hidayah.features.qada.components.QadaPalette
import com.hasifofficial.hidayah.features.qada.components.QadaYearCard
import com.hasifofficial.hidayah.features.qada.components.QadaYearEditorMode
import com.hasifofficial.hidayah.features.qada.components.QadaYearEditorSheet
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.AppGradientBackground
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.delay

/**
 * Tracks Ramadan days owed per Hijri year and the Qada fasts kept to make them up. The hero's
 * moon waxes toward full as the days are made up.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QadaFastingScreen(onOpenSettings: () -> Unit, onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { QadaFastingViewModel(container.qadaManager, container.context.applicationContext) }
    val colors = AppColors.current
    val view = LocalView.current

    LifecycleResumeEffect(Unit) {
        viewModel.onAppear()
        onPauseOrDispose { }
    }
    LaunchedEffect(viewModel.celebration) {
        if (viewModel.celebration == 0) return@LaunchedEffect
        AppHaptics.success(view)
        delay(2_600)
        viewModel.toast = null
    }

    val topBarBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    AppGradientBackground {
        Scaffold(
            modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.qada_header_title),
                    onBack = onBack,
                    large = true,
                    scrollBehavior = topBarBehavior,
                    actions = { SettingsButton(onOpenSettings) },
                )
            },
            floatingActionButton = {
                AnimatedVisibility(viewModel.showsAddMenu, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                    AddMenuButton(
                        canLogFast = viewModel.canLogFast,
                        canAddYear = viewModel.canAddYear,
                        onLogFast = { viewModel.sheet = QadaFastingViewModel.Sheet.LogFast },
                        onAddYear = { viewModel.sheet = QadaFastingViewModel.Sheet.AddYear },
                    )
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
                ContentWidth(modifier = Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp, bottom = if (viewModel.showsAddMenu) 100.dp else 16.dp)
                            .padding(bottom = padding.calculateBottomPadding())
                            .animateContentSize(spring(dampingRatio = 0.85f)),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        if (viewModel.isEmpty) {
                            EmptyState(onAddYear = { viewModel.sheet = QadaFastingViewModel.Sheet.AddYear })
                        } else {
                            QadaMoonHero(
                                phase = viewModel.moonPhase,
                                remaining = viewModel.remainingCount,
                                remainingLabel = viewModel.remainingLabel,
                                summary = viewModel.heroSummary,
                                deadline = viewModel.deadline,
                                isComplete = viewModel.isAllMadeUp,
                                celebration = viewModel.celebration,
                            )
                            YearsSection(viewModel)
                            if (viewModel.ledger.fasts.isNotEmpty()) FastsSection(viewModel)
                        }
                    }
                }

                Toast(
                    message = viewModel.toast,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp, start = 16.dp, end = 16.dp),
                )
            }
        }
    }

    Sheets(viewModel)

    viewModel.fastPendingRemoval?.let { fast ->
        AlertDialog(
            onDismissRequest = { viewModel.fastPendingRemoval = null },
            title = { Text(stringResource(R.string.qada_remove_fast_title)) },
            text = { Text(viewModel.dateText(fast.date)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmFastRemoval) {
                    Text(stringResource(R.string.qada_remove_fast_action), color = TrackerColors.red)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.fastPendingRemoval = null }) { Text(stringResource(R.string.qada_cancel)) }
            },
        )
    }
}

@Composable
private fun Sheets(viewModel: QadaFastingViewModel) {
    val context = LocalContext.current
    val dismiss = { viewModel.sheet = null }
    when (val sheet = viewModel.sheet) {
        QadaFastingViewModel.Sheet.AddYear -> QadaYearEditorSheet(
            mode = QadaYearEditorMode.Add(viewModel.addableYears),
            yearTitle = viewModel::yearTitle,
            daysText = { QadaFastingViewModel.daysText(context, it) },
            onSave = viewModel::saveYear,
            onRemove = {},
            onDismiss = dismiss,
        )
        is QadaFastingViewModel.Sheet.EditYear -> {
            val year = viewModel.ledger.year(sheet.hijriYear)
            if (year == null) {
                LaunchedEffect(sheet) { dismiss() }
            } else {
                QadaYearEditorSheet(
                    mode = QadaYearEditorMode.Edit(year),
                    yearTitle = viewModel::yearTitle,
                    daysText = { QadaFastingViewModel.daysText(context, it) },
                    onSave = viewModel::saveYear,
                    onRemove = viewModel::removeYear,
                    onDismiss = dismiss,
                )
            }
        }
        QadaFastingViewModel.Sheet.LogFast -> QadaLogFastSheet(
            today = viewModel.today,
            initialDate = viewModel.suggestedLogDate,
            onLog = viewModel::logFast,
            onDismiss = dismiss,
        )
        null -> Unit
    }
}

@Composable
private fun EmptyState(onAddYear: () -> Unit) {
    val colors = AppColors.current
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.height(220.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            // A soft glowing disc behind the illustration.
            Box(
                Modifier.size(260.dp).background(
                    Brush.radialGradient(listOf(QadaPalette.moonLight.copy(alpha = 0.25f), Color.Transparent)),
                    CircleShape,
                ),
            )
            Box(Modifier.size(180.dp).background(colors.lightGreen.copy(alpha = 0.10f), CircleShape))
            IllustrationImage(AppFeature.QADA.illustration, 150.dp)
        }
        Column(
            Modifier.padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.qada_empty_title),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.qada_empty_message),
                fontSize = 14.sp,
                color = colors.textGray,
                textAlign = TextAlign.Center,
            )
        }
        AppPrimaryButton(
            title = stringResource(R.string.qada_add_year),
            icon = "plus",
            isEnabled = true,
            onClick = onAddYear,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** The floating + button, matching the tracker's: log a fast or add another Ramadan. */
@Composable
private fun AddMenuButton(canLogFast: Boolean, canAddYear: Boolean, onLogFast: () -> Unit, onAddYear: () -> Unit) {
    val colors = AppColors.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        FloatingActionButton(
            onClick = { expanded = true },
            shape = CircleShape,
            containerColor = colors.lightGreen,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
            modifier = Modifier
                .padding(end = 4.dp, bottom = 8.dp)
                .size(58.dp)
                .shadow(12.dp, CircleShape, ambientColor = colors.lightGreen, spotColor = colors.lightGreen),
        ) {
            Icon(SymbolIcon.vector("plus"), contentDescription = stringResource(R.string.qada_add_menu), modifier = Modifier.size(26.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (canLogFast) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.qada_log_fast_menu)) },
                    leadingIcon = { Icon(SymbolIcon.vector("calendar.badge.plus"), contentDescription = null) },
                    onClick = {
                        expanded = false
                        onLogFast()
                    },
                )
            }
            if (canAddYear) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.qada_add_year)) },
                    leadingIcon = { Icon(SymbolIcon.vector("moon.stars"), contentDescription = null) },
                    onClick = {
                        expanded = false
                        onAddYear()
                    },
                )
            }
        }
    }
}

@Composable
private fun YearsSection(viewModel: QadaFastingViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(stringResource(R.string.qada_years_section))
        val nextYear = viewModel.nextYear
        viewModel.ledger.years.forEach { year ->
            QadaYearCard(
                year = year,
                title = viewModel.yearTitle(year.hijriYear),
                detail = viewModel.yearDetail(year),
                isNext = year.hijriYear == nextYear,
                nextLabel = stringResource(R.string.qada_next_badge),
                onClick = { viewModel.sheet = QadaFastingViewModel.Sheet.EditYear(year.hijriYear) },
            )
        }
    }
}

@Composable
private fun FastsSection(viewModel: QadaFastingViewModel) {
    val colors = AppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(stringResource(R.string.qada_fasts_section))
        viewModel.fastSections.forEach { section ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.backgroundGray)
                    .padding(16.dp),
            ) {
                Text(
                    section.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.title,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                section.fasts.forEachIndexed { index, fast ->
                    FastRow(viewModel, fast, isLast = index == section.fasts.lastIndex)
                }
            }
        }
    }
}

@Composable
private fun FastRow(viewModel: QadaFastingViewModel, fast: QadaFast, isLast: Boolean) {
    val colors = AppColors.current
    val badge = viewModel.dayBadge(fast)
    var menuOpen by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        // A calendar-page badge on a timeline line.
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val shape = RoundedCornerShape(10.dp)
            Column(
                Modifier
                    .size(width = 42.dp, height = 44.dp)
                    .clip(shape)
                    .background(colors.appBackground)
                    .border(1.dp, colors.lightGreen.copy(alpha = 0.3f), shape),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    badge.weekday.uppercase(),
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().background(colors.lightGreen).padding(vertical = 2.dp),
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(badge.day, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.title)
                }
            }
            if (!isLast) {
                Box(Modifier.width(2.dp).height(14.dp).background(colors.lightGreen.copy(alpha = 0.25f)))
            }
        }

        Column(Modifier.weight(1f).padding(top = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(viewModel.fastDetail(fast), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.title)
            Text(viewModel.dateText(fast.date), fontSize = 12.sp, color = colors.textGray)
        }

        Box(Modifier.padding(top = 2.dp)) {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(36.dp)) {
                Icon(
                    SymbolIcon.vector("ellipsis"),
                    contentDescription = stringResource(R.string.qada_remove_fast_action),
                    tint = colors.textGray,
                    modifier = Modifier.size(16.dp),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.qada_remove_fast_action), color = TrackerColors.red) },
                    leadingIcon = { Icon(SymbolIcon.vector("trash"), contentDescription = null, tint = TrackerColors.red) },
                    onClick = {
                        menuOpen = false
                        viewModel.fastPendingRemoval = fast
                    },
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = AppColors.current.textGray,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}

/** A short dua shown after logging a fast. */
@Composable
private fun Toast(message: String?, modifier: Modifier = Modifier) {
    // Keep the last message while it slides away.
    var shown by remember { mutableStateOf(message) }
    if (message != null) shown = message
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier,
    ) {
        Row(
            Modifier
                .shadow(12.dp, CircleShape)
                .background(QadaPalette.nightTop.copy(alpha = 0.95f), CircleShape)
                .padding(horizontal = 16.dp, vertical = 11.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(SymbolIcon.vector("sparkles"), contentDescription = null, tint = QadaPalette.moonLight, modifier = Modifier.size(16.dp))
            Text(shown.orEmpty(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }
}
