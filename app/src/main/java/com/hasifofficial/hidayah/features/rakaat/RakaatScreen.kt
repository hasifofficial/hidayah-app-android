package com.hasifofficial.hidayah.features.rakaat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import com.hasifofficial.hidayah.core.rakaat.AndroidProximitySensor
import com.hasifofficial.hidayah.core.rakaat.RakaatPrayer
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.AppGradientBackground
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.reader.ReaderHeaderCard
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * Counts rakaat while you pray. Place the phone face up where your forehead touches in sujood;
 * each pair of sujood is one rakaat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RakaatScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { RakaatViewModel(AndroidProximitySensor(container.context), container.storage) }
    val view = LocalView.current
    val colors = AppColors.current
    var showingGuide by rememberSaveable { mutableStateOf(false) }

    // Leaving the screen ends the prayer. While praying, the screen stays on between sujood.
    DisposableEffect(viewModel) {
        onDispose { viewModel.stop() }
    }
    DisposableEffect(viewModel.phase, view) {
        view.keepScreenOn = viewModel.phase == RakaatViewModel.Phase.PRAYING
        onDispose { view.keepScreenOn = false }
    }

    val topBarBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val isSetup = viewModel.phase == RakaatViewModel.Phase.SETUP
    val content: @Composable () -> Unit = {
        Scaffold(
            modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
            // The setup screen is plain like Explore; counting keeps the soft green gradient.
            containerColor = if (isSetup) colors.appBackground else Color.Transparent,
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.rakaat_header_title),
                    onBack = onBack,
                    large = true,
                    scrollBehavior = topBarBehavior,
                )
            },
        ) { padding ->
            AnimatedContent(
                targetState = viewModel.phase,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
                modifier = Modifier.fillMaxSize().padding(padding),
                label = "phase",
            ) { phase ->
                when (phase) {
                    RakaatViewModel.Phase.SETUP -> Setup(
                        viewModel = viewModel,
                        onOpenGuide = { showingGuide = true },
                        onStart = {
                            AppHaptics.selection(view)
                            viewModel.start()
                        },
                    )
                    RakaatViewModel.Phase.PRAYING -> Praying(viewModel)
                    RakaatViewModel.Phase.FINISHED -> Finished(viewModel)
                }
            }
        }
    }
    if (isSetup) content() else AppGradientBackground { content() }

    if (viewModel.showsFocusScreen) RakaatFocusDialog(viewModel)
    if (showingGuide) RakaatGuideDialog(onDismiss = { showingGuide = false })
}

// region Setup

@Composable
private fun Setup(viewModel: RakaatViewModel, onOpenGuide: () -> Unit, onStart: () -> Unit) {
    var customRakaat by rememberSaveable {
        mutableIntStateOf((viewModel.prayer as? RakaatPrayer.Custom)?.rakaatCount ?: 2)
    }
    val setCustom = { value: Int ->
        customRakaat = value.coerceIn(RakaatPrayer.CUSTOM_RANGE)
        viewModel.selectPrayer(RakaatPrayer.Custom(customRakaat))
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier
                .weight(1f)
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HeroCard(viewModel, customRakaat, setCustom)
            PrayerPills(viewModel, customRakaat)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GuideRow(onOpenGuide)
                DarkScreenRow(viewModel)
            }
        }
        StartButton(
            onStart,
            Modifier
                .widthIn(max = 560.dp)
                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        )
    }
}

/**
 * The chosen prayer: its name, how many rakaat it has, and a dot for each rakaat with the
 * tashahhud ones filled. For Custom, − and + change the count here.
 */
@Composable
private fun HeroCard(viewModel: RakaatViewModel, customRakaat: Int, setCustom: (Int) -> Unit) {
    val colors = AppColors.current
    val view = LocalView.current
    val prayer = viewModel.prayer
    var showingTashahhudInfo by rememberSaveable { mutableStateOf(false) }

    ReaderHeaderCard(
        icon = "figure.mind.and.body",
        illustration = Illustration.rakaat,
        label = stringResource(R.string.rakaat_hero_label),
        title = stringResource(prayer.nameRes),
        outerPadding = PaddingValues(0.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimatedContent(
                    targetState = prayer.rakaatCount,
                    transitionSpec = { countTransition(targetState > initialState) },
                    label = "rakaatCount",
                ) { count ->
                    Text(
                        "$count",
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Light,
                        color = colors.title,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                }
                Text(
                    stringResource(R.string.rakaat_unit),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textGray,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }
            if (prayer.isCustom) {
                StepButton("minus", stringResource(R.string.rakaat_custom_fewer), enabled = customRakaat > RakaatPrayer.CUSTOM_RANGE.first) {
                    AppHaptics.selection(view)
                    setCustom(customRakaat - 1)
                }
                StepButton("plus", stringResource(R.string.rakaat_custom_more), enabled = customRakaat < RakaatPrayer.CUSTOM_RANGE.last) {
                    AppHaptics.selection(view)
                    setCustom(customRakaat + 1)
                }
            }
        }

        RakaatDots(prayer)

        Row(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.rakaat_tashahhud_info_hint)) {
                    showingTashahhudInfo = true
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).background(colors.lightGreen, CircleShape))
            Text(tashahhudText(prayer), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textGray)
            Icon(SymbolIcon.vector("info.circle"), contentDescription = null, tint = colors.lightGreen, modifier = Modifier.size(16.dp))
        }
    }

    if (showingTashahhudInfo) {
        AlertDialog(
            onDismissRequest = { showingTashahhudInfo = false },
            title = { Text(stringResource(R.string.rakaat_tashahhud_info_title)) },
            text = { Text(stringResource(R.string.rakaat_tashahhud_info_body)) },
            confirmButton = {
                TextButton(onClick = { showingTashahhudInfo = false }) {
                    Text(stringResource(R.string.rakaat_tashahhud_info_ok), color = colors.lightGreen)
                }
            },
        )
    }
}

private fun countTransition(up: Boolean) =
    (slideInVertically(tween(220)) { if (up) it / 2 else -it / 2 } + fadeIn(tween(220))) togetherWith
        (slideOutVertically(tween(220)) { if (up) -it / 2 else it / 2 } + fadeOut(tween(220)))

@Composable
private fun tashahhudText(prayer: RakaatPrayer): String {
    val positions = prayer.tashahhudRakaat
    return if (positions.size == 2) {
        stringResource(R.string.rakaat_tashahhud_two_format, positions[0], positions[1])
    } else {
        stringResource(R.string.rakaat_tashahhud_one_format, positions.last())
    }
}

/** One dot per rakaat, numbered; the rakaat you sit for tashahhud after are filled. */
@Composable
private fun RakaatDots(prayer: RakaatPrayer) {
    val colors = AppColors.current
    val count = prayer.rakaatCount
    val size = if (count > 8) 22.dp else 28.dp
    Row(
        Modifier.clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(if (count > 8) 4.dp else 8.dp),
    ) {
        for (rakaat in 1..count) {
            val isTashahhud = rakaat in prayer.tashahhudRakaat
            Box(
                Modifier
                    .size(size)
                    .background(if (isTashahhud) colors.lightGreen else colors.appBackground.copy(alpha = 0.8f), CircleShape)
                    .border(1.5.dp, colors.lightGreen.copy(alpha = if (isTashahhud) 0f else 0.4f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$rakaat",
                    fontSize = (size.value * 0.45f).sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isTashahhud) Color.White else colors.lightGreen,
                )
            }
        }
    }
}

@Composable
private fun StepButton(icon: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = AppColors.current
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colors.appBackground.copy(alpha = 0.8f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = null, tint = colors.lightGreen, modifier = Modifier.size(20.dp))
    }
}

/** Every choice visible at once: two rows of three. */
@Composable
private fun PrayerPills(viewModel: RakaatViewModel, customRakaat: Int) {
    val choices = RakaatPrayer.presets + RakaatPrayer.Custom(customRakaat)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { prayer ->
                    val isSelected = if (prayer.isCustom) viewModel.prayer.isCustom else viewModel.prayer == prayer
                    PrayerPill(prayer, isSelected, Modifier.weight(1f)) { viewModel.selectPrayer(prayer) }
                }
            }
        }
    }
}

@Composable
private fun PrayerPill(prayer: RakaatPrayer, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = AppColors.current
    val view = LocalView.current
    val background by animateColorAsState(if (isSelected) colors.lightGreen else colors.backgroundGray, tween(200), label = "pill")
    val name = stringResource(prayer.nameRes)
    val description = "$name, ${stringResource(R.string.rakaat_count_format, prayer.rakaatCount)}"
    Box(
        modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, colors.textGray.copy(alpha = if (isSelected) 0f else 0.1f), CircleShape)
            .clickable(role = Role.Button) {
                AppHaptics.selection(view)
                onClick()
            }
            .clearAndSetSemantics {
                contentDescription = description
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) Color.White else colors.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun GuideRow(onClick: () -> Unit) {
    val colors = AppColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.backgroundGray)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RowIcon("iphone")
        Text(
            stringResource(R.string.rakaat_how_open),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.title,
            modifier = Modifier.weight(1f),
        )
        Icon(SymbolIcon.vector("chevron.right"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun DarkScreenRow(viewModel: RakaatViewModel) {
    val colors = AppColors.current
    val detail = stringResource(R.string.rakaat_focus_toggle_detail)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.backgroundGray)
            .toggleable(value = viewModel.usesFocusScreen, role = Role.Switch, onValueChange = viewModel::updateUsesFocusScreen)
            .semantics { contentDescription = detail }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RowIcon("moon.fill")
        Text(
            stringResource(R.string.rakaat_focus_toggle),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.title,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = viewModel.usesFocusScreen,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.lightGreen,
                checkedThumbColor = Color.White,
                checkedBorderColor = colors.lightGreen,
            ),
        )
    }
}

@Composable
private fun RowIcon(icon: String) {
    val colors = AppColors.current
    Box(
        Modifier
            .size(32.dp)
            .background(colors.lightGreen.copy(alpha = 0.14f), RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = null, tint = colors.lightGreen, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun StartButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.lightGreen)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.rakaat_start), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

// endregion

// region Praying

private val RingWidth = 16.dp

@Composable
private fun Praying(viewModel: RakaatViewModel) {
    val colors = AppColors.current
    val progress by animateFloatAsState(viewModel.progress, tween(300), label = "progress")
    val progressText = stringResource(R.string.rakaat_accessibility_progress_format, viewModel.completedRakaat, viewModel.rakaatCount)

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(viewModel.prayer.nameRes),
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.lightGreen,
            modifier = Modifier.padding(top = 8.dp),
        )

        Spacer(Modifier.weight(1f).heightIn(min = 12.dp))

        Box(
            Modifier
                .widthIn(max = 280.dp)
                .fillMaxWidth()
                .padding(horizontal = 40.dp)
                .aspectRatio(1f)
                .clearAndSetSemantics { contentDescription = progressText },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = RingWidth.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(colors.lightGreen.copy(alpha = 0.18f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                drawArc(colors.lightGreen, -90f, 360f * progress, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AnimatedContent(
                    targetState = viewModel.completedRakaat,
                    transitionSpec = { countTransition(targetState > initialState) },
                    label = "completed",
                ) { completed ->
                    Text(
                        "$completed",
                        fontSize = 96.sp,
                        fontWeight = FontWeight.Light,
                        color = colors.title,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                }
                Text(
                    stringResource(R.string.rakaat_count_of_format, viewModel.rakaatCount),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textGray,
                )
                SujoodDots(viewModel.sujoodInCurrentRakaat, Modifier.padding(top = 8.dp))
            }
        }

        StatusText(viewModel, Modifier.padding(top = 24.dp, start = 24.dp, end = 24.dp))

        Spacer(Modifier.weight(1f).heightIn(min = 12.dp))

        Row(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PillButton(
                "−1",
                stringResource(R.string.rakaat_decrement),
                enabled = viewModel.completedRakaat > 0 || viewModel.sujoodInCurrentRakaat > 0,
                onClick = viewModel::decrement,
            )
            Spacer(Modifier.weight(1f))
            PillButton(stringResource(R.string.rakaat_end), onClick = viewModel::stop)
            PillButton("+1", stringResource(R.string.rakaat_increment), onClick = viewModel::increment)
        }
    }
}

@Composable
private fun SujoodDots(count: Int, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(2) { index ->
            val color by animateColorAsState(
                if (index < count) colors.lightGreen else colors.textGray.copy(alpha = 0.25f),
                tween(200),
                label = "sujood",
            )
            Box(Modifier.size(10.dp).background(color, CircleShape))
        }
    }
}

@Composable
private fun StatusText(viewModel: RakaatViewModel, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AnimatedContent(viewModel.isTashahhudPrompt, label = "status") { isTashahhud ->
            if (isTashahhud) {
                Text(stringResource(R.string.rakaat_tashahhud_prompt), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.lightGreen)
            } else {
                Text(
                    stringResource(R.string.rakaat_current_format, viewModel.currentRakaat),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.title,
                )
            }
        }
        Text(
            stringResource(if (viewModel.isSensorAvailable) R.string.rakaat_listening else R.string.rakaat_sensor_unavailable),
            fontSize = 13.sp,
            color = colors.textGray,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PillButton(title: String, label: String? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = AppColors.current
    Box(
        Modifier
            .height(46.dp)
            .widthIn(min = 58.dp)
            .clip(CircleShape)
            .background(colors.backgroundGray)
            .border(1.dp, colors.textGray.copy(alpha = 0.12f), CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) colors.title else colors.textGray.copy(alpha = 0.45f),
            maxLines = 1,
        )
    }
}

// endregion

// region Finished

@Composable
private fun Finished(viewModel: RakaatViewModel) {
    val colors = AppColors.current
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.weight(1f))
        Icon(SymbolIcon.vector("checkmark.seal.fill"), contentDescription = null, tint = colors.lightGreen, modifier = Modifier.size(64.dp))
        Text(stringResource(R.string.rakaat_complete_title), fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = colors.title)
        Text(
            stringResource(R.string.rakaat_complete_message_format, viewModel.rakaatCount, stringResource(viewModel.prayer.nameRes)),
            fontSize = 15.sp,
            color = colors.textGray,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1f))
        Row(Modifier.padding(bottom = 32.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton(stringResource(R.string.rakaat_done), onClick = viewModel::done)
            PillButton(stringResource(R.string.rakaat_pray_again), onClick = viewModel::start)
        }
    }
}

// endregion
