package com.hasifofficial.hidayah.features.prayertimes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.prayer.PrayerMoment
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.prayer.PrayerTimeText
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.prayertimes.components.PrayerHeroCard
import com.hasifofficial.hidayah.features.prayertimes.components.PrayerTimeRow
import com.hasifofficial.hidayah.features.prayertimes.setup.PrayerSetupDialog
import com.hasifofficial.hidayah.shared.services.openUrl
import com.hasifofficial.hidayah.shared.ui.components.AppGradientBackground
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.rememberNow
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.forms.AppSecondaryButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import java.time.Instant

/** Today's prayer times: the next prayer and how long is left, then every time of the day with its azan switch. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(onChoosePlace: () -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { PrayerTimesViewModel(container.prayerManager, container.deviceStorage) }
    val colors = AppColors.current
    val now by rememberNow(60_000)

    LifecycleStartEffect(viewModel) {
        viewModel.goToToday()
        viewModel.refresh()
        onStopOrDispose { }
    }

    val topBarBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    AppGradientBackground {
        Scaffold(
            modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.prayer_header_title),
                    onBack = onBack,
                    large = true,
                    scrollBehavior = topBarBehavior,
                    actions = {
                        IconButton(onClick = onOpenSettings) {
                            Icon(SymbolIcon.vector("gearshape"), contentDescription = stringResource(R.string.prayer_settings_title))
                        }
                    },
                )
            },
        ) { padding ->
            PullToRefreshBox(
                isRefreshing = viewModel.isPulling,
                onRefresh = viewModel::pullToRefresh,
                modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            ) {
                ContentWidth(modifier = Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp, bottom = 16.dp)
                            .padding(bottom = padding.calculateBottomPadding()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        when (val content = viewModel.content) {
                            PrayerTimesViewModel.Content.SetUp -> SetUp(viewModel, onChoosePlace)
                            PrayerTimesViewModel.Content.Loading ->
                                CircularProgressIndicator(color = colors.lightGreen, modifier = Modifier.padding(top = 80.dp))
                            PrayerTimesViewModel.Content.Unavailable -> Unavailable(viewModel, onChoosePlace)
                            is PrayerTimesViewModel.Content.Times -> Times(viewModel, content.schedule, now)
                        }
                    }
                }
            }
        }
    }

    // Closes by itself once the last step is passed.
    if (viewModel.needsSetup) PrayerSetupDialog()
}

// region Times

@Composable
private fun Times(viewModel: PrayerTimesViewModel, schedule: PrayerSchedule, now: Instant) {
    val context = LocalContext.current
    val colors = AppColors.current
    val canScheduleExact by rememberCanScheduleExact()

    schedule.next(now)?.let { PrayerHeroCard(schedule, it) }

    viewModel.problemRes?.let { Notice(stringResource(it)) }
    if (viewModel.offersExactAlarms(canScheduleExact)) {
        Notice(stringResource(R.string.prayer_exact_alarm_message)) {
            TextButton(onClick = { PrayerSystemSettings.openExactAlarms(context) }) {
                Text(stringResource(R.string.prayer_exact_alarm_action), color = colors.lightGreen, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = viewModel::dismissExactAlarmNotice) {
                Text(stringResource(R.string.prayer_exact_alarm_dismiss), color = colors.textGray)
            }
        }
    }

    DayPicker(viewModel)

    viewModel.shownDay?.let { day ->
        val current = schedule.current(now)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            schedule.visiblePrayers.forEach { prayer ->
                val time = day.time(prayer)
                PrayerTimeRow(
                    prayer = prayer,
                    time = PrayerTimeText.time(context, time, schedule.zone),
                    isCurrent = current == PrayerMoment(prayer, time),
                    notifies = viewModel.notifies(prayer),
                    onToggleNotification = if (prayer.canNotify) ({ viewModel.toggleNotification(prayer) }) else null,
                )
            }
        }
    }

    viewModel.sourceRes?.let {
        val name = stringResource(it)
        val url = viewModel.sourceUrl
        Text(
            sourceLabel(stringResource(R.string.prayer_source_format, name), name, colors.lightGreen),
            fontSize = 12.sp,
            color = colors.textGray,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clickable(enabled = url != null, onClickLabel = name) { url?.let { openUrl(context, it) } }
                .padding(vertical = 8.dp),
        )
    }
}

/** The footer with the source's [name] green and underlined, as a link. */
private fun sourceLabel(text: String, name: String, color: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    val start = text.lastIndexOf(name)
    if (start >= 0) addStyle(SpanStyle(color = color, textDecoration = TextDecoration.Underline), start, start + name.length)
}

@Composable
private fun DayPicker(viewModel: PrayerTimesViewModel) {
    val colors = AppColors.current
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DayButton("chevron.left", stringResource(R.string.prayer_previous_day), viewModel.canGoBack, viewModel::goBack)
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !viewModel.isToday, onClick = viewModel::goToToday),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                viewModel.dayTitleRes?.let { stringResource(it) } ?: viewModel.gregorianText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.home_hijri_date_format, viewModel.hijriText),
                fontSize = 12.sp,
                color = colors.textGray,
                textAlign = TextAlign.Center,
            )
        }
        DayButton("chevron.right", stringResource(R.string.prayer_next_day), viewModel.canGoForward, viewModel::goForward)
    }
}

@Composable
private fun DayButton(icon: String, label: String, isEnabled: Boolean, onClick: () -> Unit) {
    val colors = AppColors.current
    Box(Modifier.size(48.dp).clip(CircleShape).background(colors.backgroundGray), contentAlignment = Alignment.Center) {
        IconButton(onClick = onClick, enabled = isEnabled) {
            Icon(
                SymbolIcon.vector(icon),
                contentDescription = label,
                tint = if (isEnabled) colors.title else colors.textGray.copy(alpha = 0.4f),
            )
        }
    }
}

/** A warning, with buttons under it when there is something to do about it. */
@Composable
private fun Notice(text: String, actions: (@Composable () -> Unit)? = null) {
    val orange = Color(0xFFFF9500)
    Column(
        Modifier
            .fillMaxWidth()
            .background(orange.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = if (actions == null) 14.dp else 4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(SymbolIcon.vector("exclamationmark.triangle"), contentDescription = null, tint = orange, modifier = Modifier.size(20.dp))
            Text(text, fontSize = 13.sp, lineHeight = 18.sp, color = AppColors.current.title)
        }
        if (actions != null) Row(Modifier.padding(start = 18.dp)) { actions() }
    }
}

// endregion

// region No times

@Composable
private fun SetUp(viewModel: PrayerTimesViewModel, onChoosePlace: () -> Unit) {
    val useLocation = rememberLocationRequest(onGranted = viewModel::useCurrentLocation, onDenied = viewModel.manager::locationDenied)
    Message(stringResource(R.string.prayer_setup_title), stringResource(R.string.prayer_setup_message)) {
        viewModel.problemRes?.let { Notice(stringResource(it)) }
        AppPrimaryButton(
            title = stringResource(if (viewModel.isLocating) R.string.prayer_setup_locating else R.string.prayer_setup_use_location),
            icon = "location.fill",
            isEnabled = !viewModel.isLocating,
            onClick = useLocation,
        )
        AppSecondaryButton(stringResource(R.string.prayer_setup_choose_city), icon = "magnifyingglass", onClick = onChoosePlace)
        LocationSettingsButton(viewModel.manager.problem)
        Text(
            stringResource(R.string.prayer_setup_privacy),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = AppColors.current.textGray,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Unavailable(viewModel: PrayerTimesViewModel, onChoosePlace: () -> Unit) {
    Message(
        stringResource(R.string.prayer_unavailable_title),
        stringResource(viewModel.problemRes ?: R.string.prayer_problem_download),
    ) {
        AppPrimaryButton(
            title = stringResource(R.string.prayer_try_again),
            icon = "arrow.clockwise",
            isEnabled = true,
            onClick = viewModel::refresh,
        )
        AppSecondaryButton(stringResource(R.string.prayer_setup_choose_city), icon = "magnifyingglass", onClick = onChoosePlace)
    }
}

@Composable
private fun Message(title: String, text: String, actions: @Composable ColumnScope.() -> Unit) {
    val colors = AppColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.padding(vertical = 20.dp)) { IllustrationImage(AppFeature.PRAYER.illustration, 150.dp) }
        Column(
            Modifier.padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.title, textAlign = TextAlign.Center)
            Text(text, fontSize = 14.sp, color = colors.textGray, textAlign = TextAlign.Center)
        }
        actions()
    }
}

// endregion
