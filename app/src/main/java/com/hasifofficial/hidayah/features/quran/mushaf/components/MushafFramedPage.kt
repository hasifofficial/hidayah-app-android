package com.hasifofficial.hidayah.features.quran.mushaf.components

import android.graphics.Typeface
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.features.quran.mushaf.MushafViewModel
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts

/** The sizes a framed page is built from, shared by the page and the pagers that lay pages out. */
object MushafPageMetrics {
    /** Width over height of the printed page's text block. */
    const val PAGE_ASPECT = 1920f / 3106f
    /** Space around the frame. */
    val margin = 10.dp
    /** The decorated border's width, up to the inner hairline. */
    val frameWidth = 16.dp
    /** Space between the inner hairline and the text. */
    val innerPadding = 8.dp
    val runningHeadHeight = 26.dp
    val footHeight = 36.dp

    /** Everything around the text across one side. */
    val sideInset: Dp get() = margin + frameWidth + innerPadding

    /** The image size that fits [size] with room for the frame, the running head and the foot. */
    fun imageSize(fitting: DpSize): DpSize {
        val width = maxOf(fitting.width - sideInset * 2, 1.dp)
        val height = maxOf(fitting.height - sideInset * 2 - runningHeadHeight - footHeight, 1.dp)
        val fittedHeight = minOf(height, width / PAGE_ASPECT)
        return DpSize(fittedHeight * PAGE_ASPECT, fittedHeight)
    }

    /** The height a page needs when it is [width] wide, for scrolling pages one under another. */
    fun height(forWidth: Dp): Dp {
        val imageWidth = maxOf(forWidth - sideInset * 2, 1.dp)
        return imageWidth / PAGE_ASPECT + runningHeadHeight + footHeight + sideInset * 2
    }
}

/** Which physical side of the page faces the binding in a spread. */
enum class MushafSpine { NONE, LEFT, RIGHT }

/** The colours the open book is drawn in: the page and the desk it lies on. */
object MushafPaper {
    /** White paper in light mode; in dark mode a lifted grey, so the spine shadow still shows. */
    val paper: Color @Composable get() = if (AppColors.current.isDark) Color(0xFF2C2C2E) else Color.White

    /** The desk the open book lies on. */
    val canvas: Color @Composable get() = if (AppColors.current.isDark) Color.Black else Color(0xFFF2F2F7)
}

/**
 * One Mushaf page as printed: the page text in a green double-ruled frame, with a running head,
 * a star medallion holding the page number, margin marks where a quarter hizb begins, and a
 * bookmark ribbon. The text is set in the page's own font, in tajweed colours or plain, white on
 * black in dark mode.
 *
 * [fillsSpace] stretches the frame to fill [size], with the text centred inside, rather than
 * hugging the text. Spreads use it so the open book fills the screen.
 */
@Composable
fun MushafFramedPage(
    page: Int,
    size: DpSize,
    viewModel: MushafViewModel,
    onToggleBookmark: (Int) -> Unit,
    modifier: Modifier = Modifier,
    spine: MushafSpine = MushafSpine.NONE,
    fillsSpace: Boolean = false,
) {
    val imageSize = MushafPageMetrics.imageSize(size)

    val isBookmarked = viewModel.isBookmarked(page)
    val pageLabel = stringResource(
        R.string.quran_mushaf_page_accessibility,
        page,
        viewModel.surahs(page).map { surahDisplayName(viewModel, it) }.joinToString(", "),
        viewModel.juz(page),
    ) + if (isBookmarked) stringResource(R.string.quran_mushaf_bookmarked_suffix) else ""
    val playAction = stringResource(R.string.quran_mushaf_play_page)
    val bookmarkAction = stringResource(
        if (isBookmarked) R.string.quran_mushaf_remove_bookmark else R.string.quran_mushaf_add_bookmark,
    )

    // Where the page sits on screen, to place a double tap within the reading area.
    var pageOrigin by remember { mutableStateOf(Offset.Zero) }

    // The page's own geometry is physical, whatever the app's language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier
                .size(size)
                .onGloballyPositioned { pageOrigin = it.positionInRoot() }
                // A double tap zooms; a single tap waits for it to fail.
                .pointerInput(viewModel) {
                    detectTapGestures(
                        onDoubleTap = { viewModel.toggleZoom(pageOrigin + it) },
                        onTap = { viewModel.tapPage() },
                    )
                }
                .semantics { onClick { viewModel.tapPage(); true } }
                .semantics {
                    contentDescription = pageLabel
                    customActions = listOf(
                        CustomAccessibilityAction(bookmarkAction) { onToggleBookmark(page); true },
                        CustomAccessibilityAction(playAction) { viewModel.startRecitation(onPage = page); true },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            val framedModifier = if (fillsSpace) {
                Modifier.size(
                    maxOf(size.width - MushafPageMetrics.margin * 2, 0.dp),
                    maxOf(size.height - MushafPageMetrics.margin * 2, 0.dp),
                )
            } else {
                Modifier.width(imageSize.width + (MushafPageMetrics.frameWidth + MushafPageMetrics.innerPadding) * 2)
            }
            Box(framedModifier) {
                MushafFrame(Modifier.matchParentSize())
                Column(
                    Modifier
                        .then(if (fillsSpace) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                        .padding(MushafPageMetrics.frameWidth + MushafPageMetrics.innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RunningHead(page, viewModel, Modifier.fillMaxWidth().height(MushafPageMetrics.runningHeadHeight))
                    Box(
                        if (fillsSpace) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        MushafPage(page, viewModel, Modifier.size(imageSize), interactive = true) {
                            PagePlaceholder(Modifier.size(imageSize))
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(MushafPageMetrics.footHeight), contentAlignment = Alignment.Center) {
                        MushafStarMedallion(MushafViewModel.arabicNumber(page))
                    }
                }
                QuarterMarkers(page, spine, viewModel)
                MushafBookmarkRibbon(
                    isBookmarked = isBookmarked,
                    page = page,
                    onClick = { onToggleBookmark(page) },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }
}

/** "Juz N" on the left in green and the calligraphic surah names on the right in gold. */
@Composable
private fun RunningHead(page: Int, viewModel: MushafViewModel, modifier: Modifier) {
    val colors = AppColors.current
    Column(modifier) {
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.quran_mushaf_juz_format, viewModel.juz(page)),
                color = colors.lightGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f).width(8.dp))
            // The first surah on the right, as Arabic reads.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    viewModel.surahs(page).forEach { surah ->
                        AppFonts.surahNameLigature(surah)?.let { ligature ->
                            Text(
                                ligature,
                                fontFamily = AppFonts.surahName,
                                fontSize = 24.sp,
                                color = colors.mushafGold,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                            )
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.mushafGold.copy(alpha = 0.45f)))
    }
}

/**
 * The page set in its font, once the font is read off the main thread; [placeholder] until then.
 * When the palette changes the page keeps its old colours until the new font is ready.
 *
 * @param interactive whether ayahs can be picked with a long press, and the selected, recited,
 *   bookmarked and noted ones are drawn. Thumbnails aren't.
 */
@Composable
fun MushafPage(
    page: Int,
    viewModel: MushafViewModel,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    placeholder: @Composable () -> Unit = {},
) {
    val palette = viewModel.palette(AppColors.current.isDark)
    var loaded by remember(page) { mutableStateOf<Typeface?>(null) }
    var loadedBismillah by remember { mutableStateOf<Typeface?>(null) }
    LaunchedEffect(page, palette) {
        loaded = viewModel.typeface(page, palette)
        loadedBismillah = viewModel.typeface(1, palette)
    }
    val typeface = viewModel.cachedTypeface(page, palette) ?: loaded
    val bismillah = viewModel.cachedTypeface(1, palette) ?: loadedBismillah
    val text = viewModel.pageText(page)
    if (text != null && typeface != null) {
        if (interactive) {
            MushafTajweedPageText(
                text, typeface, bismillah, modifier,
                highlighted = viewModel.highlightedAyah,
                bookmarked = viewModel.bookmarkedAyahs,
                noted = viewModel.notedAyahs,
                onLongPress = { viewModel.select(it) },
            )
        } else {
            MushafTajweedPageText(text, typeface, bismillah, modifier)
        }
    } else {
        placeholder()
    }
}

@Composable
private fun PagePlaceholder(modifier: Modifier) {
    Column(modifier.padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(8) { ShimmerBar(Modifier.fillMaxWidth().height(14.dp)) }
    }
}

/** A placeholder bar that pulses while the page decodes. */
@Composable
fun ShimmerBar(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "shimmerAlpha",
    )
    Box(
        modifier
            .alpha(alpha)
            .clip(RoundedCornerShape(7.dp))
            .background(AppColors.current.placeholderGray),
    )
}

/**
 * Margin marks for the quarters beginning on the page, straddling the outer double rule: the
 * right page's right edge and the left page's left edge. A single page follows the same rule,
 * odd pages being right pages.
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.QuarterMarkers(
    page: Int,
    spine: MushafSpine,
    viewModel: MushafViewModel,
) {
    val quarters = viewModel.quarterStarts(page)
    if (quarters.isEmpty()) return
    val outerEdgeIsRight = when (spine) {
        MushafSpine.LEFT -> true
        MushafSpine.RIGHT -> false
        MushafSpine.NONE -> page % 2 != 0
    }
    val maskColor = if (spine == MushafSpine.NONE) AppColors.current.appBackground else MushafPaper.paper
    Column(
        Modifier
            .align(if (outerEdgeIsRight) Alignment.TopEnd else Alignment.TopStart)
            .padding(top = MushafPageMetrics.runningHeadHeight + 24.dp)
            .offset(x = if (outerEdgeIsRight) 8.dp else (-8).dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        quarters.forEach { quarter ->
            Box(Modifier.background(maskColor, CircleShape).padding(2.dp)) {
                MushafQuarterMarker(quarter, MushafViewModel::arabicNumber)
            }
        }
    }
}

/**
 * A two-page spread on a sheet of paper, the pages meeting at a soft spine shadow like an open
 * book. [pages] lists the right page first.
 */
@Composable
fun MushafSpreadView(
    pages: List<Int>,
    size: DpSize,
    viewModel: MushafViewModel,
    onToggleBookmark: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val padding = MushafSpreadMetrics.canvasPadding
    val sheetSize = DpSize(
        maxOf((size.width - padding * 2) / 2, 0.dp),
        maxOf(size.height - padding * 2, 0.dp),
    )
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier.size(size), contentAlignment = Alignment.Center) {
            Row(
                Modifier.shadow(12.dp, RoundedCornerShape(MushafSpreadMetrics.cornerRadius), clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.12f)),
            ) {
                // Physical order: the second (left) page first.
                pages.reversed().forEach { page ->
                    val spine = when {
                        pages.size != 2 -> MushafSpine.NONE
                        page == pages[0] -> MushafSpine.LEFT
                        else -> MushafSpine.RIGHT
                    }
                    Box(Modifier.size(sheetSize).paperSheet(spine, MushafPaper.paper)) {
                        MushafFramedPage(
                            page = page,
                            size = sheetSize,
                            viewModel = viewModel,
                            onToggleBookmark = onToggleBookmark,
                            spine = spine,
                            fillsSpace = true,
                        )
                    }
                }
            }
        }
    }
}

object MushafSpreadMetrics {
    val canvasPadding = 12.dp
    val cornerRadius = 12.dp
}

/**
 * A sheet of paper with rounded outer corners. A page in a spread gets a square edge at the
 * binding, darkest there and fading out over about an eighth of the page, with a hairline seam.
 */
fun Modifier.paperSheet(spine: MushafSpine, paper: Color, cornerRadius: Dp = MushafSpreadMetrics.cornerRadius): Modifier {
    val shape = RoundedCornerShape(
        topStart = if (spine == MushafSpine.LEFT) 0.dp else cornerRadius,
        bottomStart = if (spine == MushafSpine.LEFT) 0.dp else cornerRadius,
        topEnd = if (spine == MushafSpine.RIGHT) 0.dp else cornerRadius,
        bottomEnd = if (spine == MushafSpine.RIGHT) 0.dp else cornerRadius,
    )
    return this
        .clip(shape)
        .background(paper)
        .drawBehind {
            if (spine == MushafSpine.NONE) return@drawBehind
            val width = size.width * 0.12f
            val stops = arrayOf(
                0f to Color.Black.copy(alpha = 0.16f),
                0.4f to Color.Black.copy(alpha = 0.05f),
                1f to Color.Transparent,
            )
            if (spine == MushafSpine.LEFT) {
                drawRect(Brush.horizontalGradient(*stops, startX = 0f, endX = width), size = size.copy(width = width))
                drawRect(Color.Black.copy(alpha = 0.12f), size = size.copy(width = 0.5.dp.toPx()))
            } else {
                drawRect(
                    Brush.horizontalGradient(*stops, startX = size.width, endX = size.width - width),
                    topLeft = Offset(size.width - width, 0f),
                    size = size.copy(width = width),
                )
                val seam = 0.5.dp.toPx()
                drawRect(Color.Black.copy(alpha = 0.12f), topLeft = Offset(size.width - seam, 0f), size = size.copy(width = seam))
            }
        }
}

/** "Surah N" when the catalog has no English name. */
@Composable
fun surahDisplayName(viewModel: MushafViewModel, surah: Int): String =
    viewModel.surahName(surah) ?: stringResource(R.string.quran_mushaf_surah_fallback, surah)
