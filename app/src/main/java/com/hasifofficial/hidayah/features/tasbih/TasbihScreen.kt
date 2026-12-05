package com.hasifofficial.hidayah.features.tasbih

import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.features.tasbih.components.TasbihBeadProgressView
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.AppGradientBackground
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts
import kotlinx.coroutines.delay

/** Below this content height the counter is laid out side by side (phones in landscape). */
private val CompactHeight = 480.dp

/** The digital tasbih. */
@Composable
fun TasbihScreen(
    onOpenSettings: () -> Unit, onBack: () -> Unit,
) {
    val viewModel = rememberTasbihViewModel()
    val view = LocalView.current
    var pulse by remember { mutableStateOf(false) }
    var pulseTick by remember { mutableStateOf(0) }

    LaunchedEffect(pulseTick) {
        if (pulseTick == 0) return@LaunchedEffect
        delay(120)
        pulse = false
    }

    val increment: () -> Unit = {
        if (!viewModel.isCompleting) {
            pulse = true
            pulseTick++
            play(view, viewModel.increment())
        }
    }

    AppGradientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.tasbih_tab_title),
                    onBack = onBack,
                    // Large title like the other feature screens, except on short screens (phones in
                    // landscape, or a large display size): Tasbih doesn't scroll, so a large title would squeeze the counter.
                    large = LocalConfiguration.current.screenHeightDp >= 720,
                    actions = { SettingsButton(onOpenSettings) },
                )
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                    CountingContent(
                        viewModel = viewModel,
                        pulse = pulse,
                        onIncrement = increment,
                        onSelectPhrase = { play(view, viewModel.selectPhrase(it)) },
                        modifier = Modifier.weight(1f).loadAnimation(delayMillis = 40, offset = 14.dp),
                    )
                    Controls(
                        viewModel = viewModel,
                        view = view,
                        modifier = Modifier
                            .padding(top = 16.dp, bottom = 24.dp)
                            .loadAnimation(delayMillis = 140, offset = 14.dp),
                    )
                }
            }
        }
    }

    if (viewModel.showCompletion) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.tasbih_completion_title)) },
            text = { Text(stringResource(R.string.tasbih_completion_message)) },
            confirmButton = {
                TextButton(onClick = { play(view, viewModel.startAgain()) }) {
                    Text(stringResource(R.string.tasbih_start_again))
                }
            },
        )
    }
}

private fun play(view: View, haptic: TasbihHaptic?) {
    when (haptic) {
        TasbihHaptic.TAP -> AppHaptics.tap(view)
        TasbihHaptic.SELECTION -> AppHaptics.selection(view)
        TasbihHaptic.SUCCESS -> AppHaptics.success(view)
        TasbihHaptic.MILESTONE -> AppHaptics.milestone(view)
        null -> Unit
    }
}

@Composable
private fun CountingContent(
    viewModel: TasbihViewModel,
    pulse: Boolean,
    onIncrement: () -> Unit,
    onSelectPhrase: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onIncrement),
        contentAlignment = Alignment.Center,
    ) {
        // Short space: smaller count and beads. Side by side only when the space is also wider
        // than tall (a phone in landscape). A short portrait space, e.g. a phone with a large
        // display size or font size setting, keeps the stacked layout.
        val compact = maxHeight < CompactHeight
        val sideBySide = compact && maxWidth > maxHeight
        if (viewModel.isFreeCount) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                CountView(viewModel, pulse, onIncrement, compact)
                VibrateMenu(viewModel, Modifier.padding(top = 16.dp))
                Spacer(Modifier.weight(1f))
                TapInstruction()
                Spacer(Modifier.height(12.dp))
            }
        } else if (sideBySide) {
            // Phones in landscape: phrase on the left, count and beads on the right.
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Dhikr(viewModel, Modifier.padding(horizontal = 16.dp))
                    PhrasePicker(viewModel, onSelectPhrase, Modifier.padding(top = 10.dp))
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CountView(viewModel, pulse, onIncrement, compact = true)
                    Beads(viewModel, Modifier.height(72.dp))
                    TapInstruction()
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.weight(1f).heightIn(min = 10.dp))
                Dhikr(viewModel, Modifier.padding(horizontal = 24.dp))
                PhrasePicker(viewModel, onSelectPhrase, Modifier.padding(top = 10.dp))
                Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
                CountView(viewModel, pulse, onIncrement, compact)
                Spacer(Modifier.weight(1f).heightIn(min = 12.dp))
                Beads(viewModel, Modifier.height(if (compact) 72.dp else 92.dp))
                TapInstruction(Modifier.padding(top = 2.dp))
                Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
            }
        }
    }
}

/** Free count only: picks the count at which each tap plays a strong buzz in place of the click. */
@Composable
private fun VibrateMenu(viewModel: TasbihViewModel, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    var menuOpen by remember { mutableStateOf(false) }
    var enteringCustom by remember { mutableStateOf(false) }
    val interval = viewModel.vibrateInterval
    val on = interval != null
    val content = if (on) colors.title else colors.textGray

    Box(modifier) {
        Row(
            Modifier
                .clip(CircleShape)
                .background(if (on) colors.lightGreen.copy(alpha = 0.14f) else colors.backgroundGray)
                .border(
                    1.dp,
                    if (on) colors.lightGreen.copy(alpha = 0.35f) else colors.textGray.copy(alpha = 0.08f),
                    CircleShape,
                )
                .clickable(role = Role.Button) { menuOpen = true }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                SymbolIcon.vector(if (on) "iphone.radiowaves.left.and.right" else "iphone.slash"),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (interval != null) {
                    stringResource(R.string.tasbih_vibrate_every_format, interval)
                } else {
                    stringResource(R.string.tasbih_vibrate_off_label)
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = content,
                maxLines = 1,
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                SymbolIcon.vector("chevron.up.chevron.down"),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(12.dp),
            )
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            VibrateMenuItem(stringResource(R.string.tasbih_vibrate_off), selected = interval == null) {
                menuOpen = false
                viewModel.updateVibrateInterval(null)
            }
            viewModel.vibrateIntervalOptions.forEach { option ->
                VibrateMenuItem(stringResource(R.string.tasbih_vibrate_every_format, option), selected = option == interval) {
                    menuOpen = false
                    viewModel.updateVibrateInterval(option)
                }
            }
            VibrateMenuItem(stringResource(R.string.tasbih_vibrate_custom), selected = false) {
                menuOpen = false
                enteringCustom = true
            }
        }
    }

    if (enteringCustom) {
        CustomIntervalDialog(
            initial = interval,
            onSave = {
                enteringCustom = false
                viewModel.updateVibrateInterval(it)
            },
            onDismiss = { enteringCustom = false },
        )
    }
}

@Composable
private fun VibrateMenuItem(label: String, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = onClick,
        // Every row keeps the same inset so labels line up whether or not they're ticked.
        leadingIcon = {
            Box(Modifier.size(18.dp)) {
                if (selected) Icon(SymbolIcon.vector("checkmark"), contentDescription = null, modifier = Modifier.size(18.dp))
            }
        },
    )
}

@Composable
private fun CustomIntervalDialog(initial: Int?, onSave: (Int?) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial?.toString().orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tasbih_vibrate_custom_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.tasbih_vibrate_custom_message))
                OutlinedTextField(
                    value = text,
                    // Digits only, and short enough that it can't overflow an Int; the view model caps the value.
                    onValueChange = { new -> text = new.filter(Char::isDigit).take(7) },
                    placeholder = { Text(stringResource(R.string.tasbih_vibrate_custom_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.toIntOrNull()) }) {
                Text(stringResource(R.string.tasbih_vibrate_custom_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

@Composable
private fun Beads(viewModel: TasbihViewModel, modifier: Modifier = Modifier) {
    TasbihBeadProgressView(
        progress = viewModel.progress,
        count = viewModel.count,
        target = viewModel.target,
        modifier = modifier.fillMaxWidth().padding(horizontal = 18.dp),
    )
}

@Composable
private fun TapInstruction(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.tasbih_tap_instruction),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = AppColors.current.textGray,
        modifier = modifier,
    )
}

@Composable
private fun Dhikr(viewModel: TasbihViewModel, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    AnimatedContent(
        targetState = viewModel.currentPhrase,
        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
        modifier = modifier,
        label = "dhikr",
    ) { phrase ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(
                phrase.arabic,
                fontFamily = AppFonts.amiri,
                fontWeight = FontWeight.Bold,
                fontSize = 38.sp,
                color = colors.title,
                textAlign = TextAlign.Center,
                maxLines = 2,
                style = LocalTextStyle.current.copy(
                    shadow = Shadow(Color.Black.copy(alpha = 0.2f), Offset(0f, 4f), 8f),
                ),
            )
            Text(
                stringResource(phrase.nameRes),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textGray,
            )
        }
    }
}

@Composable
private fun PhrasePicker(viewModel: TasbihViewModel, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    FlowRow(
        modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        viewModel.phrases.forEachIndexed { index, phrase ->
            val selected = index == viewModel.phraseIndex
            val background by animateColorAsState(
                if (selected) colors.lightGreen.copy(alpha = 0.14f) else colors.backgroundGray,
                tween(220),
                label = "chipBackground",
            )
            Text(
                stringResource(phrase.nameRes),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (selected) colors.title else colors.textGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(background)
                    .border(
                        1.dp,
                        if (selected) colors.lightGreen.copy(alpha = 0.35f) else colors.textGray.copy(alpha = 0.08f),
                        CircleShape,
                    )
                    .clickable(role = Role.Button) { onSelect(index) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun CountView(viewModel: TasbihViewModel, pulse: Boolean, onIncrement: () -> Unit, compact: Boolean) {
    val colors = AppColors.current
    val scale by animateFloatAsState(
        if (pulse) 1.04f else 1f,
        spring(dampingRatio = 0.6f, stiffness = 630f),
        label = "pulse",
    )
    val subtitle = if (viewModel.isFreeCount) {
        stringResource(R.string.tasbih_free_count_active)
    } else {
        stringResource(R.string.tasbih_count_of_format, viewModel.target)
    }
    // The counting area is a tap target that TalkBack can't reach; expose the count as a button.
    Column(
        Modifier.semantics(mergeDescendants = true) {
            role = Role.Button
            onClick { onIncrement(); true }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = viewModel.displayedCount,
            transitionSpec = {
                val up = targetState > initialState
                (slideInVertically(tween(220)) { if (up) it / 2 else -it / 2 } + fadeIn(tween(220))) togetherWith
                    (slideOutVertically(tween(220)) { if (up) -it / 2 else it / 2 } + fadeOut(tween(220)))
            },
            modifier = Modifier.scale(scale),
            label = "count",
        ) { value ->
            Text(
                "$value",
                fontSize = if (compact) 88.sp else 118.sp,
                fontWeight = FontWeight.Light,
                color = colors.title,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
            )
        }
        Text(subtitle, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textGray)
    }
}

@Composable
private fun Controls(viewModel: TasbihViewModel, view: View, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CapsuleButton(
            onClick = { play(view, viewModel.decrement()) },
            enabled = viewModel.canDecrement,
            modifier = Modifier.width(52.dp),
        ) {
            Text(
                "-1",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (viewModel.displayedCount > 0) colors.title else colors.textGray.copy(alpha = 0.45f),
            )
        }

        Spacer(Modifier.weight(1f))

        val free = viewModel.isFreeCount
        val freeBackground by animateColorAsState(if (free) colors.lightGreen else colors.backgroundGray, tween(200), label = "free")
        val freeContent by animateColorAsState(if (free) Color.White else colors.title, tween(200), label = "freeText")
        CapsuleButton(
            onClick = viewModel::toggleFreeCount,
            background = freeBackground,
            horizontalPadding = 11.dp,
        ) {
            Icon(SymbolIcon.vector("infinity"), contentDescription = null, tint = freeContent, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(5.dp))
            // One line each: on narrow or zoomed-in screens a label ends in "…" rather than wrapping.
            Text(stringResource(R.string.tasbih_free_count), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = freeContent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        CapsuleButton(
            onClick = { play(view, viewModel.resetCurrent()) },
            horizontalPadding = 14.dp,
        ) {
            Icon(SymbolIcon.vector("arrow.counterclockwise"), contentDescription = null, tint = colors.title, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(7.dp))
            Text(stringResource(R.string.tasbih_reset), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CapsuleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    background: Color = AppColors.current.backgroundGray,
    horizontalPadding: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val colors = AppColors.current
    Row(
        modifier
            .height(46.dp)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, colors.textGray.copy(alpha = 0.12f), CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}
