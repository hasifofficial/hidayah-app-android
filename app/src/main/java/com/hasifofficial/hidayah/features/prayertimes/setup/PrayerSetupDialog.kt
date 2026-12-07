package com.hasifofficial.hidayah.features.prayertimes.setup

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.AzanSound
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.models.prayer.PrayerMessageTone
import com.hasifofficial.hidayah.features.prayertimes.PrayerSystemSettings
import com.hasifofficial.hidayah.features.prayertimes.components.PrayerMessagePreview
import com.hasifofficial.hidayah.features.prayertimes.components.icon
import com.hasifofficial.hidayah.features.prayertimes.settings.rememberPrayerSettingsViewModel
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.PrayerSceneArt
import com.hasifofficial.hidayah.shared.ui.components.PrayerSceneStyle
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.illustration
import com.hasifofficial.hidayah.shared.ui.components.scenePhase
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.forms.AppSecondaryButton
import com.hasifofficial.hidayah.shared.ui.modifiers.rememberReduceMotion
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The prayer times setup, one question at a time, over the Prayer Times screen. The prayer card's
 * mosque scene sits on top and its sky moves on with each step, from night to Dhuha, while the
 * question slides in the way the user is going.
 *
 * It closes by itself once the last step is passed. It can't be dismissed: Back goes back a step.
 */
@Composable
fun PrayerSetupDialog() {
    val settings = rememberPrayerSettingsViewModel()
    val viewModel = viewModel { PrayerSetupViewModel(settings) }
    Dialog(
        onDismissRequest = viewModel::goBack,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        SetupContent(viewModel)
    }
}

@Composable
private fun SetupContent(viewModel: PrayerSetupViewModel) {
    val reduceMotion = rememberReduceMotion()
    val phase by animateFloatAsState(
        scenePhase(viewModel.step),
        if (reduceMotion) tween(0) else tween(1_200),
        label = "setupScene",
    )
    DisposableEffect(viewModel) { onDispose { viewModel.settings.stopPreview() } }

    Box(Modifier.fillMaxSize()) {
        SetupBackdrop(phase, Modifier.matchParentSize())
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar(viewModel, Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp))

            PrayerSceneArt(
                phase,
                Modifier
                    .padding(top = 12.dp)
                    .size(150.dp)
                    .align(Alignment.CenterHorizontally)
                    .clearAndSetSemantics { },
            )

            AnimatedContent(
                targetState = viewModel.step,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                    } else {
                        val direction = if (viewModel.isMovingForward) 1 else -1
                        val slide = spring<IntOffset>(dampingRatio = 0.8f, stiffness = 300f)
                        (slideInHorizontally(slide) { it * direction } + fadeIn()) togetherWith
                            (slideOutHorizontally(slide) { -it * direction } + fadeOut())
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
                label = "setupStep",
            ) { step ->
                StepContent(viewModel, step)
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Buttons(viewModel)
            }
        }
    }
}

/**
 * The night turning to day across the steps: the moon at Isha, the first light at Fajr (the
 * azan), sunrise, then the Dhuha sun. Phases keep counting past Isha so the sky always runs
 * forward, and back again on Back.
 */
private fun scenePhase(step: PrayerSetupViewModel.Step): Float {
    val day = Prayer.entries.size.toFloat()
    return when (step) {
        PrayerSetupViewModel.Step.NOTIFICATIONS -> Prayer.ISHA.scenePhase
        PrayerSetupViewModel.Step.AZAN -> day + Prayer.FAJR.scenePhase
        PrayerSetupViewModel.Step.TONE -> day + Prayer.SUNRISE.scenePhase
        PrayerSetupViewModel.Step.SHOWN_TIMES -> day + Prayer.DHUHA.scenePhase
    }
}

// region Top bar

@Composable
private fun TopBar(viewModel: PrayerSetupViewModel, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = viewModel::goBack,
            enabled = viewModel.canGoBack,
            modifier = Modifier.size(36.dp).alpha(if (viewModel.canGoBack) 1f else 0f).clip(CircleShape).background(colors.backgroundGray),
        ) {
            Icon(
                SymbolIcon.vector("chevron.left"),
                contentDescription = stringResource(R.string.prayer_onboarding_back),
                tint = colors.title,
            )
        }

        val progress = stringResource(R.string.prayer_onboarding_progress, viewModel.stepIndex + 1, viewModel.steps.size)
        Row(
            Modifier.weight(1f).clearAndSetSemantics { contentDescription = progress },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            viewModel.steps.indices.forEach { index ->
                val color by animateColorAsState(
                    if (index <= viewModel.stepIndex) colors.lightGreen else colors.backgroundGray,
                    label = "setupProgress",
                )
                Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(color))
            }
        }

        // Balances the back button so the bar stays centred.
        Box(Modifier.size(36.dp))
    }
}

// endregion

// region Steps

@Composable
private fun StepContent(viewModel: PrayerSetupViewModel, step: PrayerSetupViewModel.Step) {
    when (step) {
        PrayerSetupViewModel.Step.NOTIFICATIONS -> Page(
            stringResource(R.string.prayer_onboarding_notifications_title),
            stringResource(R.string.prayer_onboarding_notifications_message),
        ) {
            if (viewModel.isNotificationDenied) DeniedNotice()
        }

        PrayerSetupViewModel.Step.AZAN -> Page(
            stringResource(R.string.prayer_onboarding_azan_title),
            stringResource(R.string.prayer_onboarding_azan_message),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AzanSound.entries.forEach { sound ->
                    OptionRow(
                        icon = sound.icon,
                        title = stringResource(sound.titleRes),
                        isSelected = viewModel.settings.settings.azanSound == sound,
                        unavailableText = if (sound.isAvailable) null else stringResource(R.string.prayer_azan_coming_soon),
                        onClick = { viewModel.settings.selectAzan(sound) },
                    )
                }
            }
            Note(stringResource(R.string.prayer_setting_azan_note))
        }

        PrayerSetupViewModel.Step.TONE -> Page(
            stringResource(R.string.prayer_onboarding_tone_title),
            stringResource(R.string.prayer_onboarding_tone_message),
        ) {
            val (title, body) = viewModel.settings.messagePreview()
            PrayerMessagePreview(title, body)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrayerMessageTone.entries.forEach { tone ->
                    OptionRow(
                        icon = "text.bubble",
                        title = stringResource(tone.titleRes),
                        isSelected = viewModel.tone == tone,
                        onClick = { viewModel.selectTone(tone) },
                    )
                }
            }
        }

        PrayerSetupViewModel.Step.SHOWN_TIMES -> Page(
            stringResource(R.string.prayer_onboarding_sunnah_title),
            stringResource(R.string.prayer_onboarding_sunnah_message),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Prayer.sunnah.forEach { SunnahCard(viewModel, it) }
            }
            Note(stringResource(R.string.prayer_onboarding_sunnah_note))
        }
    }
}

@Composable
private fun Page(title: String, text: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = AppColors.current
    // Centred on wide screens; scrolls at large text sizes or in landscape.
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = colors.textGray, textAlign = TextAlign.Center)
            }
            content()
        }
    }
}

@Composable
private fun SunnahCard(viewModel: PrayerSetupViewModel, prayer: Prayer) {
    val colors = AppColors.current
    val isShown = viewModel.isShown(prayer)
    val name = stringResource(prayer.nameRes)
    val showLabel = stringResource(R.string.prayer_onboarding_show_format, name)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.backgroundGray)
            .padding(14.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = isShown, role = Role.Switch, onValueChange = { viewModel.setShown(prayer, it) })
                .semantics { contentDescription = showLabel },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IllustrationImage(prayer.illustration, 32.dp)
            Text(name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.title, modifier = Modifier.weight(1f))
            SetupSwitch(isShown)
        }

        if (isShown && viewModel.notificationsEnabled) {
            HorizontalDivider(Modifier.padding(vertical = 10.dp), color = colors.textGray.copy(alpha = 0.2f))
            val notifies = viewModel.notifies(prayer)
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = notifies, role = Role.Switch, onValueChange = { viewModel.setNotifies(prayer, it) }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.prayer_onboarding_sunnah_notify),
                    fontSize = 13.sp,
                    color = colors.textGray,
                    modifier = Modifier.weight(1f),
                )
                SetupSwitch(notifies)
            }
        }
    }
}

/** A switch drawn inside a row that does the toggling, so the whole row is one target. */
@Composable
private fun SetupSwitch(checked: Boolean) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        colors = SwitchDefaults.colors(checkedTrackColor = AppColors.current.lightGreen, checkedThumbColor = Color.White),
    )
}

// endregion

// region Buttons

@Composable
private fun Buttons(viewModel: PrayerSetupViewModel) {
    val modifier = Modifier.widthIn(max = 420.dp)
    if (viewModel.step == PrayerSetupViewModel.Step.NOTIFICATIONS) {
        if (viewModel.isNotificationDenied) {
            AppPrimaryButton(
                title = stringResource(R.string.prayer_onboarding_continue),
                icon = "arrow.right",
                isEnabled = true,
                onClick = viewModel::continueWithoutAccess,
                modifier = modifier,
            )
        } else {
            val askForNotifications = rememberNotificationRequest(viewModel::notificationsAnswered)
            AppPrimaryButton(
                title = stringResource(R.string.prayer_onboarding_notifications_on),
                icon = "bell.fill",
                isEnabled = !viewModel.isAskingForNotifications,
                onClick = { if (viewModel.startAskingForNotifications()) askForNotifications() },
                modifier = modifier,
            )
        }
        AppSecondaryButton(
            stringResource(R.string.prayer_onboarding_notifications_off),
            icon = "bell.slash",
            onClick = viewModel::skipNotifications,
            modifier = modifier,
        )
    } else {
        val title = when {
            !viewModel.isLastStep -> R.string.prayer_onboarding_continue
            viewModel.hasPlace -> R.string.prayer_onboarding_finish
            else -> R.string.prayer_onboarding_done
        }
        AppPrimaryButton(
            title = stringResource(title),
            icon = if (viewModel.isLastStep) "checkmark" else "arrow.right",
            isEnabled = true,
            onClick = viewModel::next,
            modifier = modifier,
        )
    }
}

/**
 * Asks Android to allow notifications (from Android 13 they need the user's permission), then
 * calls [onAnswer] with whether the app may show them. Android stops asking after two refusals,
 * so the answer is read back from the system rather than from the permission alone.
 */
@Composable
private fun rememberNotificationRequest(onAnswer: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val allowed = { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onAnswer(granted && allowed())
    }
    return remember(context, launcher) {
        {
            val needsPermission = Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            if (needsPermission) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else onAnswer(allowed())
        }
    }
}

// endregion

// region Pieces

@Composable
private fun DeniedNotice() {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFFF9500).copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 4.dp),
    ) {
        Text(stringResource(R.string.prayer_notifications_denied), fontSize = 13.sp, lineHeight = 18.sp, color = AppColors.current.title)
        TextButton(onClick = { PrayerSystemSettings.openNotifications(context) }, contentPadding = PaddingValues(0.dp)) {
            Text(
                stringResource(R.string.prayer_open_system_settings),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.current.lightGreen,
            )
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = AppColors.current.textGray,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** One choice in a setup step, with a radio mark. */
@Composable
private fun OptionRow(icon: String, title: String, isSelected: Boolean, onClick: () -> Unit, unavailableText: String? = null) {
    val colors = AppColors.current
    val isAvailable = unavailableText == null
    val tint = if (isAvailable) colors.title else colors.textGray
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.backgroundGray)
            .border(1.5.dp, if (isSelected) colors.lightGreen else Color.Transparent, shape)
            .selectable(selected = isSelected, enabled = isAvailable, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            Icon(SymbolIcon.vector(icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Text(title, fontSize = 15.sp, color = tint, modifier = Modifier.weight(1f))
        if (unavailableText != null) {
            Text(unavailableText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textGray)
        } else {
            Icon(
                SymbolIcon.vector(if (isSelected) "checkmark.circle.fill" else "circle"),
                contentDescription = null,
                tint = if (isSelected) colors.lightGreen else colors.textGray,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * The step's scene, blurred into its sky behind the top of the screen and fading to the sheet's
 * own colour, so the sky changes with the scene while the questions and choices stay on a plain
 * background. Blurring needs Android 12; before it the sky shows alone.
 */
@Composable
private fun SetupBackdrop(phase: Float, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val card = PrayerSceneStyle.at(phase).card
    Box(modifier.background(colors.sheetBackground).clearAndSetSemantics { }) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; alpha = 0.75f }
                .drawWithContent {
                    drawContent()
                    // Gone by the question, so its text stays on the sheet's own colour whatever the sky.
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Black,
                            0.2f to Color.Black.copy(alpha = 0.7f),
                            0.38f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
                .clipToBounds()
                .background(Brush.linearGradient(card)),
        ) {
            if (Build.VERSION.SDK_INT >= 31) {
                PrayerSceneArt(
                    phase,
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .align(Alignment.TopCenter)
                        .scale(1.6f)
                        .blur(16.dp)
                        .alpha(0.8f),
                    fill = true,
                )
            }
        }
    }
}

// endregion
