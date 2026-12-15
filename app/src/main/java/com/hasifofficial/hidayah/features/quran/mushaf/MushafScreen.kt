package com.hasifofficial.hidayah.features.quran.mushaf

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hasifofficial.hidayah.core.mushaf.SurahRecitationSource
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.mushaf.AssetMushafLoader
import com.hasifofficial.hidayah.core.mushaf.MushafLoading
import com.hasifofficial.hidayah.core.mushaf.MushafPageFonts
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafBookPager
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafNavigatorSheet
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafPagePager
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafPaper
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafSpreadPager
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafStar
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafToolbar
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafAyahBar
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafRecitationBar
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafVerticalPager
import com.hasifofficial.hidayah.features.quran.mushaf.components.MushafZoomedPage
import com.hasifofficial.hidayah.features.quran.mushaf.components.mushafPinch
import com.hasifofficial.hidayah.features.quran.mushaf.components.juzAndHizbLabel
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.forms.rememberReadingPreferences
import com.hasifofficial.hidayah.shared.ui.reader.TajweedGuideSheet
import com.hasifofficial.hidayah.shared.ui.components.LocalWidthClass
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.WidthClass
import com.hasifofficial.hidayah.shared.ui.modifiers.rememberReduceMotion
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** Builds the Mushaf loader; one per process, so the layout is parsed once. */
object MushafLoaderFactory {
    fun loader(context: Context): MushafLoading = AssetMushafLoader.shared(context.applicationContext)
}

/**
 * A spread needs room for two readable pages: at least 600dp across, on a screen not much taller
 * than wide. A phone or a 16:10 tablet held upright keeps one page.
 */
fun mushafShowsSpread(width: Dp, height: Dp): Boolean =
    height > 0.dp && width >= 600.dp && width / height >= 0.65f

/** Room kept free above the page for the floating bar. When the bar hides, the page grows into it. */
private val toolbarReserve = 60.dp

/**
 * The Quran as Mushaf pages, framed like a printed copy and swiped right to left. On a wide
 * screen it shows two pages side by side like an open book, whose leaves turn over the spine. Readers can also scroll the pages
 * one under another (`Storage.Key.mushafScrollsVertically`).
 *
 * The page has the screen to itself: a floating bar replaces the top app bar, and tapping the
 * page hides it along with the status bar.
 */
@Composable
fun MushafScreen(
    surahNumber: Int,
    ayahNumber: Int?,
    onBack: () -> Unit,
    onOpenReadingSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenNote: ((surahNumber: Int, numberInSurah: Int) -> Unit)? = null,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val view = LocalView.current
    val loader = remember { MushafLoaderFactory.loader(context) }
    val viewModel = viewModel(key = "mushaf-$surahNumber-${ayahNumber ?: 0}") {
        MushafViewModel(
            surahNumber, ayahNumber, loader, container.surahCatalog, container.store,
            MushafPageFonts.shared(context),
            recitation = SurahRecitationSource(container.surahService),
            storage = container.storage,
        )
    }
    val preferences = rememberReadingPreferences()
    // Pages follow the Tajweed Colors setting, which Reading Settings changes behind the page. Set
    // before the pages compose, so the first frame is already in the right colours.
    if (viewModel.showsTajweed != preferences.showTajweed) viewModel.showsTajweed = preferences.showTajweed
    val colors = AppColors.current

    val storage = container.storage
    var allowsSpread by remember { mutableStateOf(storage.getBoolean(Storage.Key.mushafShowsSpread, true)) }
    var scrollsVertically by remember { mutableStateOf(storage.getBoolean(Storage.Key.mushafScrollsVertically, false)) }
    // The reading settings sheet (owned elsewhere) writes these; follow it live.
    DisposableEffect(storage) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
            when (changed) {
                Storage.Key.mushafShowsSpread.name ->
                    allowsSpread = storage.getBoolean(Storage.Key.mushafShowsSpread, true)
                Storage.Key.mushafScrollsVertically.name ->
                    scrollsVertically = storage.getBoolean(Storage.Key.mushafScrollsVertically, false)
            }
        }
        allowsSpread = storage.getBoolean(Storage.Key.mushafShowsSpread, true)
        scrollsVertically = storage.getBoolean(Storage.Key.mushafScrollsVertically, false)
        storage.prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { storage.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    // Beside a rail or drawer the book would be cramped, and an unfolded foldable would have no
    // room for a spread; the page has the whole width instead. Phones keep the bar.
    val hidesNavigation = LocalWidthClass.current != WidthClass.COMPACT
    DisposableEffect(hidesNavigation) {
        if (hidesNavigation) container.router.screenHidesNavigation = true
        onDispose { if (hidesNavigation) container.router.screenHidesNavigation = false }
    }

    var showingNavigator by rememberSaveable { mutableStateOf(false) }
    var showingTajweedGuide by rememberSaveable { mutableStateOf(false) }
    // The pinch under way, as a factor of the current zoom, and where it began.
    var pinchScale by remember { mutableFloatStateOf(1f) }
    var pinchAnchor by remember { mutableStateOf(Offset.Zero) }
    // Where the zoomed page is scrolled to, and the reading area's size, to find the point of the
    // page under a pinch.
    var zoomScroll by remember { mutableStateOf(Offset.Zero) }
    var readingSize by remember { mutableStateOf(Size.Zero) }

    LaunchedEffect(Unit) {
        viewModel.loadIfNeeded()
        viewModel.refreshBookmarks()
    }

    // Notes change in the editor; re-read them each time the Mushaf shows again.
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshNotes()
        onPauseOrDispose { }
    }

    // Leaving the Mushaf stops the recitation and lets go of the selected ayah.
    DisposableEffect(viewModel) {
        onDispose {
            viewModel.stopRecitation()
            viewModel.clearSelection()
        }
    }

    // TalkBack users keep the bar: there is no page to tap.
    val screenReaderOn = remember {
        (context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager)?.isTouchExplorationEnabled == true
    }
    val reduceMotion = rememberReduceMotion()
    val hidesChrome = viewModel.isChromeHidden && !screenReaderOn
    StatusBarVisibility(hidden = hidesChrome)

    val onToggleBookmark: (Int) -> Unit = { page ->
        when (viewModel.toggleBookmark(page)) {
            true -> AppHaptics.success(view)
            false -> AppHaptics.tap(view)
            null -> Unit
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val isSpread = !scrollsVertically && allowsSpread && mushafShowsSpread(maxWidth, maxHeight)
        viewModel.showsSpread = isSpread
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
        val layout = viewModel.layout

        Box(
            Modifier
                .fillMaxSize()
                .background(if (isSpread) MushafPaper.canvas else colors.appBackground),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = if (hidesChrome) cutoutTop else statusTop + toolbarReserve)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            ) {
                when {
                    layout != null -> BoxWithConstraints(
                        Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .onGloballyPositioned { viewModel.readingArea = it.boundsInRoot() }
                            .mushafPinch(
                                onPinch = { scale, anchor ->
                                    pinchScale = scale
                                    pinchAnchor = anchor
                                },
                                onPinchEnd = { scale, anchor ->
                                    pinchScale = 1f
                                    viewModel.zoom(scale, pageAnchor(anchor, viewModel.zoomScale, zoomScroll, readingSize))
                                },
                            )
                            // Follows the fingers while pinching; the page is redrawn at its new
                            // size when they lift, so the text stays sharp.
                            .graphicsLayer {
                                val zoom = viewModel.zoomScale
                                val live = (zoom * pinchScale).coerceIn(0.85f, MushafViewModel.MAX_ZOOM * 1.1f) / zoom
                                scaleX = live
                                scaleY = live
                                if (size.width > 0 && size.height > 0) {
                                    transformOrigin = TransformOrigin(pinchAnchor.x / size.width, pinchAnchor.y / size.height)
                                }
                            },
                    ) {
                    readingSize = with(LocalDensity.current) { Size(maxWidth.toPx(), maxHeight.toPx()) }
                    when {
                        viewModel.isZoomed -> key("zoomed") {
                            MushafZoomedPage(
                                layout = layout,
                                viewModel = viewModel,
                                isSpread = isSpread,
                                onToggleBookmark = onToggleBookmark,
                                onScroll = { zoomScroll = it },
                            )
                        }
                        scrollsVertically -> key("vertical") {
                            MushafVerticalPager(layout, viewModel, onToggleBookmark)
                        }
                        isSpread -> key("spread") {
                            // TalkBack and reduced motion keep the sliding spreads.
                            if (screenReaderOn || reduceMotion) {
                                MushafSpreadPager(layout, viewModel, onToggleBookmark)
                            } else {
                                MushafBookPager(layout, viewModel, onToggleBookmark)
                            }
                        }
                        else -> key("page") {
                            MushafPagePager(layout, viewModel, onToggleBookmark)
                        }
                    }
                    }
                    viewModel.loadError != null -> ErrorState(onRetry = viewModel::retry)
                    else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.lightGreen)
                    }
                }
            }

            AnimatedVisibility(
                visible = !hidesChrome,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = statusTop + 8.dp),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    val current = viewModel.currentPage
                    val pages = if (isSpread) layout?.spreadPages(current) ?: listOf(current) else listOf(current)
                    MushafToolbar(
                        pageLabel = if (pages.size == 2) {
                            stringResource(R.string.quran_mushaf_spread_format, pages[0], pages[1])
                        } else {
                            stringResource(R.string.quran_mushaf_page_of_format, pages.first(), viewModel.pageCount)
                        },
                        detailLabel = juzAndHizbLabel(viewModel, pages.first()),
                        onBack = onBack,
                        onOpenNavigator = { showingNavigator = true },
                        onOpenSettings = onOpenReadingSettings,
                        hasNote = viewModel.hasNote(current),
                        onOpenNote = onOpenNote?.let { open ->
                            {
                                viewModel.readingPosition(viewModel.currentPage)?.let { (surah, ayah) -> open(surah, ayah) }
                            }
                        },
                        onOpenTajweedGuide = if (preferences.showTajweed) ({ showingTajweedGuide = true }) else null,
                    )
                }
            }

            MushafAyahBars(
                viewModel = viewModel,
                onOpenNote = onOpenNote,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(bottom = 12.dp),
            )
        }
    }

    if (showingTajweedGuide) TajweedGuideSheet(onDismiss = { showingTajweedGuide = false }, includesHeavyLetters = true)

    if (viewModel.recitationFailed) {
        AlertDialog(
            onDismissRequest = { viewModel.recitationFailed = false },
            title = { Text(stringResource(R.string.quran_mushaf_recitation_failed_title)) },
            text = { Text(stringResource(R.string.quran_mushaf_recitation_failed)) },
            confirmButton = {
                TextButton(onClick = { viewModel.recitationFailed = false }) { Text(stringResource(R.string.common_ok)) }
            },
        )
    }

    if (showingNavigator && viewModel.layout != null) {
        MushafNavigatorSheet(viewModel = viewModel, onDismiss = { showingNavigator = false })
    }
}

/** The selected ayah's actions, or the recitation's controls while it plays. */
@Composable
private fun MushafAyahBars(
    viewModel: MushafViewModel,
    onOpenNote: ((Int, Int) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val selected = viewModel.selectedAyah
    val reciting = viewModel.recitingAyah
    // Keeps the last bar's contents while it slides away.
    val shown = selected ?: reciting
    var lastShown by remember { mutableStateOf<MushafAyah?>(null) }
    var lastWasSelection by remember { mutableStateOf(true) }
    if (shown != null) {
        lastShown = shown
        lastWasSelection = selected != null
    }
    LaunchedEffect(selected) { if (selected != null) AppHaptics.selection(view) }

    AnimatedVisibility(
        visible = shown != null,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier,
    ) {
        val ayah = lastShown ?: return@AnimatedVisibility
        val title = stringResource(
            R.string.quran_mushaf_ayah_title_format,
            viewModel.surahName(ayah.surah) ?: stringResource(R.string.quran_mushaf_surah_fallback, ayah.surah),
            ayah.ayah,
        )
        if (lastWasSelection) {
            MushafAyahBar(
                title = title,
                isBookmarked = viewModel.isBookmarked(ayah),
                hasNote = viewModel.hasNote(ayah),
                onPlay = { viewModel.startRecitation(from = ayah) },
                onBookmark = {
                    if (viewModel.toggleBookmark(ayah)) AppHaptics.success(view) else AppHaptics.tap(view)
                },
                onNote = onOpenNote?.let { open ->
                    {
                        viewModel.clearSelection()
                        open(ayah.surah, ayah.ayah)
                    }
                },
                onClose = { viewModel.clearSelection() },
            )
        } else {
            MushafRecitationBar(
                title = title,
                isPaused = viewModel.isRecitationPaused,
                isLoading = viewModel.isLoadingRecitation,
                onPauseResume = { viewModel.toggleRecitationPause() },
                onStop = { viewModel.stopRecitation() },
            )
        }
    }
}

/**
 * The point of the page under [anchor] of the reading area, as fractions of the page: the same
 * point until zoomed, then wherever the zoomed page has been scrolled to.
 */
private fun pageAnchor(anchor: Offset, zoom: Float, scroll: Offset, viewport: Size): Offset {
    if (viewport.width <= 0 || viewport.height <= 0) return Offset(0.5f, 0.5f)
    if (zoom <= 1f) return Offset(anchor.x / viewport.width, anchor.y / viewport.height)
    return Offset(
        (anchor.x + scroll.x) / (viewport.width * zoom),
        (anchor.y + scroll.y) / (viewport.height * zoom),
    )
}

/** Hides the status bar while the page has the screen to itself; a swipe from the edge shows it briefly. */
@Composable
private fun StatusBarVisibility(hidden: Boolean) {
    val view = LocalView.current
    DisposableEffect(hidden) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (hidden) {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        }
        onDispose {
            if (hidden) controller?.show(WindowInsetsCompat.Type.statusBars())
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun ErrorState(onRetry: () -> Unit) {
    val colors = AppColors.current
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            MushafStar(colors.lightGreen, 1.5.dp, Modifier.size(64.dp))
            Icon(
                SymbolIcon.vector("book.closed"),
                contentDescription = null,
                tint = colors.lightGreen,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            stringResource(R.string.quran_mushaf_load_error),
            fontSize = 15.sp,
            color = colors.title,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.lightGreen, contentColor = Color.White),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(SymbolIcon.vector("arrow.clockwise"), contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.quran_mushaf_retry), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
