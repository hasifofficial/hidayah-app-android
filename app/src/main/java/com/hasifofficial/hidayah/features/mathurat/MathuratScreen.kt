package com.hasifofficial.hidayah.features.mathurat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.mathurat.MathuratEdition
import com.hasifofficial.hidayah.core.mathurat.MathuratLanguage
import com.hasifofficial.hidayah.core.models.ReadingBook
import com.hasifofficial.hidayah.features.mathurat.components.MathuratEntryRow
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.ItemSelector
import com.hasifofficial.hidayah.shared.ui.forms.ReadingSettingsSheet
import com.hasifofficial.hidayah.shared.ui.forms.SelectionSheet
import com.hasifofficial.hidayah.shared.ui.forms.rememberReadingPreferences
import com.hasifofficial.hidayah.shared.ui.loading.ShimmerBar
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.reader.ReaderHeaderCard
import com.hasifofficial.hidayah.shared.ui.reader.ReaderSelectionButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Leaves room above a deep-linked entry for the progress banner. */
private val FocusTopMargin = 72.dp

/** The reading column's widest size on tablets. */
private val ReadingMaxWidth = 760.dp

/**
 * The Al-Mathurat reader. [focusEdition] switches to that edition, then [onFocusEditionConsumed]
 * clears it; [focusOrder] scrolls to that entry, then [onFocusConsumed] clears it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MathuratScreen(
    focusEdition: MathuratEdition?, focusOrder: Int?, onFocusEditionConsumed: () -> Unit, onFocusConsumed: () -> Unit,
    onOpenSettings: () -> Unit, onBack: () -> Unit,
) {
    val viewModel = rememberMathuratViewModel()
    val preferences = rememberReadingPreferences(ReadingBook.MATHURAT)
    val colors = AppColors.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val topBarBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var showingReadingSettings by rememberSaveable { mutableStateOf(false) }
    var activePicker by rememberSaveable { mutableStateOf<MathuratPicker?>(null) }
    // Each row's top edge in the column, for deep-link scrolling, by edition and entry id.
    val rowOffsets = remember { mutableStateMapOf<Pair<MathuratEdition, Int>, Int>() }
    var headerBottom by remember { mutableIntStateOf(0) }
    val isHeaderHidden by remember { derivedStateOf { headerBottom > 0 && scrollState.value > headerBottom } }

    // Refresh when the screen appears and whenever the app returns to the foreground.
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshTime()
        viewModel.loadIfNeeded()
        onPauseOrDispose { }
    }

    // Switches morning/evening on its own while open.
    LaunchedEffect(viewModel.time) {
        delay(viewModel.millisUntilTimeChange)
        viewModel.refreshTime()
    }

    // Turns the scroll position into how far the session has been read.
    LaunchedEffect(viewModel, viewModel.isLoaded, viewModel.time) {
        snapshotFlow { scrollState.value to scrollState.maxValue }.collect { (value, max) ->
            if (max == Int.MAX_VALUE) return@collect
            viewModel.updateReadFraction(if (max <= 0) 1.0 else value.toDouble() / max)
        }
    }

    // Switches to the deep link's edition, if it named one, before scrolling to its entry.
    LaunchedEffect(focusEdition) {
        val edition = focusEdition ?: return@LaunchedEffect
        onFocusEditionConsumed()
        viewModel.selectEdition(edition)
        viewModel.loadIfNeeded()
    }

    // Scrolls to the deep-linked entry once the session is loaded. An order the session
    // doesn't have leaves the list where it is.
    LaunchedEffect(focusOrder, focusEdition, viewModel.isLoaded) {
        if (focusEdition != null) return@LaunchedEffect
        val order = focusOrder ?: return@LaunchedEffect
        if (!viewModel.isLoaded) return@LaunchedEffect
        onFocusConsumed()
        val edition = viewModel.edition
        val entryId = viewModel.entries.firstOrNull { it.order == order }?.id ?: return@LaunchedEffect
        // Launched outside this effect: clearing the focus restarts it.
        scope.launch {
            val y = snapshotFlow { rowOffsets[edition to entryId] }.filterNotNull().first()
            topBarBehavior.state.heightOffset = topBarBehavior.state.heightOffsetLimit
            val margin = with(density) { FocusTopMargin.roundToPx() }
            scrollState.animateScrollTo((y - margin).coerceAtLeast(0))
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
        containerColor = colors.appBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.mathurat_header_title),
                onBack = onBack,
                large = true,
                scrollBehavior = topBarBehavior,
                actions = {
                    IconButton(onClick = { showingReadingSettings = true }) {
                        Icon(
                            SymbolIcon.vector("textformat.size"),
                            contentDescription = stringResource(R.string.quran_reading_settings_title),
                        )
                    }
                    SettingsButton(onOpenSettings)
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            // Not lazy: the read percentage needs the real content height, and a session is
            // only about 35 entries.
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier
                        .widthIn(max = ReadingMaxWidth)
                        .fillMaxWidth()
                        .padding(bottom = 32.dp),
                ) {
                    MathuratHeader(
                        viewModel = viewModel,
                        onChooseEdition = { activePicker = MathuratPicker.EDITION },
                        onChooseLanguage = { activePicker = MathuratPicker.LANGUAGE },
                        modifier = Modifier
                            .onPlaced { headerBottom = (it.positionInParent().y + it.size.height).toInt() }
                            .loadAnimation(offset = 16.dp),
                    )

                    when {
                        viewModel.loadError != null -> ErrorState(onRetry = viewModel::retry)
                        !viewModel.isLoaded -> Placeholder()
                        else -> viewModel.entries.forEachIndexed { index, entry ->
                            MathuratEntryRow(
                                entry = entry,
                                number = index + 1,
                                count = viewModel.count(entry),
                                arabicFontSize = preferences.arabicFontSize,
                                showTranslation = preferences.showTranslation,
                                shareText = viewModel.shareText(entry),
                                onCount = {
                                    when (viewModel.increment(entry)) {
                                        MathuratCountFeedback.TAP -> AppHaptics.tap(view)
                                        MathuratCountFeedback.SUCCESS -> AppHaptics.success(view)
                                    }
                                },
                                modifier = Modifier
                                    .onPlaced { rowOffsets[viewModel.edition to entry.id] = it.positionInParent().y.toInt() }
                                    .loadAnimation(delayMillis = minOf(index * 20, 300)),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isHeaderHidden && viewModel.isLoaded,
                enter = slideInVertically(tween(200)) { -it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(200)),
                modifier = Modifier.align(Alignment.TopCenter).widthIn(max = ReadingMaxWidth).fillMaxWidth(),
            ) {
                ProgressBanner(viewModel) {
                    scope.launch {
                        topBarBehavior.state.heightOffset = 0f
                        scrollState.animateScrollTo(0)
                    }
                }
            }
        }
    }

    when (activePicker) {
        MathuratPicker.EDITION -> SelectionSheet(
            title = stringResource(R.string.mathurat_choose_edition),
            items = MathuratEdition.entries.map { ItemSelector<Unit>(stringResource(it.titleRes), it.rawValue) },
            selectedValue = viewModel.edition.rawValue,
            onSelect = { item -> MathuratEdition.fromRawValue(item.value)?.let(viewModel::selectEdition) },
            onDismiss = { activePicker = null },
        )
        MathuratPicker.LANGUAGE -> SelectionSheet(
            title = stringResource(R.string.mathurat_translation_language),
            items = MathuratLanguage.entries.map { ItemSelector<Unit>(it.nativeName, it.code) },
            selectedValue = viewModel.language.code,
            onSelect = { item -> MathuratLanguage.fromCode(item.value)?.let(viewModel::selectLanguage) },
            onDismiss = { activePicker = null },
        )
        null -> Unit
    }

    if (showingReadingSettings) {
        ReadingSettingsSheet(onDismiss = { showingReadingSettings = false }, book = ReadingBook.MATHURAT, preferences = preferences)
    }
}

/** The sheet the header's buttons open. */
private enum class MathuratPicker { EDITION, LANGUAGE }

@Composable
private fun MathuratHeader(
    viewModel: MathuratViewModel, onChooseEdition: () -> Unit, onChooseLanguage: () -> Unit, modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val time = viewModel.time
    val editionTitle = stringResource(viewModel.edition.titleRes)
    ReaderHeaderCard(
        icon = time.icon,
        illustration = time.illustration,
        label = stringResource(time.labelRes, editionTitle),
        title = stringResource(time.titleRes),
        modifier = modifier,
    ) {
        Text(
            stringResource(R.string.mathurat_about),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = colors.textGray,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderSelectionButton(icon = "book.closed", title = editionTitle, onClick = onChooseEdition, modifier = Modifier.weight(1f))
            ReaderSelectionButton(
                icon = "globe",
                title = viewModel.language.nativeName,
                onClick = onChooseLanguage,
                modifier = Modifier.weight(1f),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MathuratProgressBar(viewModel.progress.toFloat())
            Text(
                stringResource(R.string.mathurat_progress_completed_format, viewModel.progressPercent),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                color = colors.lightGreen,
            )
        }
    }
}

@Composable
private fun MathuratProgressBar(progress: Float) {
    val colors = AppColors.current
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(4.dp),
        color = colors.lightGreen,
        trackColor = colors.lightGreen.copy(alpha = 0.16f),
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/** Pinned to the top once the header card scrolls away; tapping it scrolls back up. */
@Composable
private fun ProgressBanner(viewModel: MathuratViewModel, onTap: () -> Unit) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(16.dp)
    val timeTitle = stringResource(viewModel.time.titleRes)
    val description = stringResource(R.string.mathurat_banner_accessibility, timeTitle, viewModel.progressPercent)
    val hint = stringResource(R.string.mathurat_banner_hint)
    Column(
        Modifier
            // Inset like the rows, so it lines up with them.
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
            .fillMaxWidth()
            .shadow(8.dp, shape, ambientColor = Color.Black.copy(alpha = 0.06f), spotColor = Color.Black.copy(alpha = 0.06f))
            // The header card's gradient, on an opaque base so the text underneath doesn't show through.
            .background(colors.appBackground, shape)
            .background(Brush.linearGradient(listOf(colors.lightGreen.copy(alpha = 0.14f), colors.backgroundGray)), shape)
            .border(1.dp, colors.lightGreen.copy(alpha = 0.16f), shape)
            .clickable(role = Role.Button, onClickLabel = hint, onClick = onTap)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                SymbolIcon.vector(viewModel.time.icon),
                contentDescription = null,
                tint = colors.lightGreen,
                modifier = Modifier.size(15.dp),
            )
            Text(timeTitle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.title)
            Spacer(Modifier.weight(1f))
            Text(
                "${viewModel.progressPercent}%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                color = colors.lightGreen,
            )
        }
        MathuratProgressBar(viewModel.progress.toFloat())
    }
}

@Composable
private fun ErrorState(onRetry: () -> Unit) {
    val colors = AppColors.current
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            SymbolIcon.vector("exclamationmark.triangle"),
            contentDescription = null,
            tint = colors.lightGreen,
            modifier = Modifier.size(30.dp),
        )
        Text(
            stringResource(R.string.mathurat_load_error),
            fontSize = 15.sp,
            color = colors.title,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.mathurat_retry), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.lightGreen)
        }
    }
}

@Composable
private fun Placeholder() {
    val colors = AppColors.current
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(3) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(46.dp).background(colors.backgroundGray, RoundedCornerShape(10.dp)))
                ShimmerBar(Modifier.fillMaxWidth().height(16.dp))
                ShimmerBar(Modifier.width(200.dp).height(12.dp))
            }
        }
    }
}
