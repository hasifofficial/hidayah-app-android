package com.hasifofficial.hidayah.features.quran.mushaf.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.pageLeft
import androidx.compose.ui.semantics.pageRight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.hasifofficial.hidayah.core.models.quran.MushafLayout
import com.hasifofficial.hidayah.features.quran.mushaf.MushafViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

/** A leaf on its way over. [from] is the spread it was lifted from. */
private class LeafTurn(val from: Int, val isForward: Boolean) {
    var progress by mutableFloatStateOf(0f)

    /** Where it is held: -1 the top corner, 1 the bottom one. */
    var lead by mutableFloatStateOf(0f)

    /** Where it lands once let go. */
    var lands = false

    val to: Int get() = if (isForward) from + 2 else from - 2
}

/** The open book: which leaf is turning, and each page as drawn, to bend along with it. */
private class MushafBookState(private val scope: CoroutineScope, private val onOpened: (Int) -> Unit) {
    /** The right page of the open spread, and how many pages the book has with its blank last one. */
    var open = 1
    var lastLeaf = 1

    var turn by mutableStateOf<LeafTurn?>(null)
        private set

    val pages = HashMap<Int, GraphicsLayer>()
    private var settling: Job? = null

    /** Lifts a leaf, or returns null at either cover. One still landing is put down first. */
    fun lift(forward: Boolean): LeafTurn? {
        putDown()
        val lifted = LeafTurn(open, forward)
        if (lifted.to !in 1..lastLeaf) return null
        turn = lifted
        return lifted
    }

    /** Lets go: the leaf goes on over, or falls back. [velocity] is in turns a second. */
    fun release(leaf: LeafTurn, lands: Boolean, velocity: Float) {
        leaf.lands = lands
        settling = scope.launch {
            animate(
                initialValue = leaf.progress,
                targetValue = if (lands) 1f else 0f,
                initialVelocity = velocity.coerceIn(-4f, 4f),
                animationSpec = spring(Spring.DampingRatioNoBouncy, stiffness = 110f, visibilityThreshold = 0.002f),
            ) { value, _ -> leaf.progress = value.coerceIn(0f, 1f) }
            settling = null
            putDown()
        }
    }

    /** Ends the turn where it was going. */
    fun putDown() {
        settling?.cancel()
        settling = null
        val leaf = turn ?: return
        turn = null
        if (leaf.lands && leaf.from == open) {
            open = leaf.to
            onOpened(leaf.to)
        }
    }
}

/**
 * Wide-screen spreads that turn like the leaves of a printed book: drag across and the page curls
 * over the spine, its back showing the next page. A Mushaf opens from the right, so reading on
 * turns the left page over to the right.
 *
 * The spreads either side stay composed, unseen, so their pages are ready to turn to.
 */
@Composable
fun MushafBookPager(
    layout: MushafLayout,
    viewModel: MushafViewModel,
    onToggleBookmark: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val book = remember(viewModel) { MushafBookState(scope, viewModel::onPageSettled) }
    val open = layout.spreadStart(viewModel.currentPage)
    val lastLeaf = layout.pageCount + layout.pageCount % 2
    val paper = MushafPaper.paper

    SideEffect {
        // A jump from the navigator leaves a leaf mid-turn behind.
        if (book.open != open) {
            book.open = open
            book.putDown()
        }
        book.lastLeaf = lastLeaf
    }

    // The order of the pages is physical, whatever the app's language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val density = LocalDensity.current
            // Whole pixels, so the two pages meet exactly at the spine.
            val sheetWidth: Int
            val sheetHeight: Int
            val sheetSize: DpSize
            with(density) {
                sheetWidth = ((maxWidth - MushafSpreadMetrics.canvasPadding * 2) / 2).roundToPx().coerceAtLeast(1)
                sheetHeight = (maxHeight - MushafSpreadMetrics.canvasPadding * 2).roundToPx().coerceAtLeast(1)
                sheetSize = DpSize(sheetWidth.toDp(), sheetHeight.toDp())
            }
            val bookSize = DpSize(sheetSize.width * 2, sheetSize.height)

            Box(
                Modifier
                    .size(bookSize)
                    .shadow(
                        12.dp, RoundedCornerShape(MushafSpreadMetrics.cornerRadius), clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.12f),
                    )
                    .turnByDragging(book)
                    .semantics {
                        // The left page is the one that leads on.
                        pageLeft { book.lift(forward = true)?.let { book.release(it, lands = true, velocity = 0f) } != null }
                        pageRight { book.lift(forward = false)?.let { book.release(it, lands = true, velocity = 0f) } != null }
                    },
            ) {
                for (page in (open - 2)..(open + 3)) {
                    if (page !in 1..lastLeaf) continue
                    key(page) {
                        val isOpen = page == open || page == open + 1
                        BookPage(
                            page = page,
                            exists = page <= layout.pageCount,
                            isOpen = isOpen,
                            size = sheetSize,
                            book = book,
                            viewModel = viewModel,
                            onToggleBookmark = onToggleBookmark,
                            modifier = Modifier
                                .zIndex(if (isOpen) 1f else 0f)
                                .offset { IntOffset(if (page % 2 == 0) 0 else sheetWidth, 0) },
                        )
                    }
                }
                Box(
                    Modifier
                        .zIndex(2f)
                        .size(bookSize)
                        .graphicsLayer()
                        .drawBehind {
                            val leaf = book.turn ?: return@drawBehind
                            if (leaf.progress <= 0f) return@drawBehind
                            fun face(page: Int, mirrored: Boolean) = LeafFace(book.pages[page], paper, mirrored)
                            val forward = leaf.isForward
                            drawTurningLeaf(
                                curl = LeafCurl.at(leaf.progress, leaf.lead, size.width / 2, size.height),
                                fromLeft = forward,
                                front = face(if (forward) leaf.from + 1 else leaf.from, forward),
                                back = face(if (forward) leaf.to else leaf.to + 1, !forward),
                                uncovered = face(if (forward) leaf.to + 1 else leaf.to, forward),
                                cornerRadius = MushafSpreadMetrics.cornerRadius.toPx(),
                                shadowWidth = 28.dp.toPx(),
                            )
                        },
                )
            }
        }
    }
}

/** Dragging to the right reads on and to the left goes back, as swiping the single pages does. */
private fun Modifier.turnByDragging(book: MushafBookState): Modifier = pointerInput(book) {
    val tracker = VelocityTracker()
    var leaf: LeafTurn? = null
    var isRefused = false
    var startX = 0f
    /** How far to drag for a whole turn. */
    var reach = 1f

    fun end(cancelled: Boolean) {
        val held = leaf ?: return
        leaf = null
        // Put down by a jump while it was held.
        if (book.turn !== held) return
        val direction = if (held.isForward) 1 else -1
        val velocity = if (cancelled) 0f else tracker.calculateVelocity().x * direction / reach
        val lands = when {
            cancelled -> false
            abs(velocity) > 0.35f -> velocity > 0
            else -> held.progress > 0.4f
        }
        book.release(held, lands, velocity)
    }

    detectHorizontalDragGestures(
        onDragStart = {
            tracker.resetTracking()
            startX = it.x
            leaf = null
            isRefused = false
        },
        onDragEnd = { end(cancelled = false) },
        onDragCancel = { end(cancelled = true) },
    ) { change, amount ->
        change.consume()
        tracker.addPointerInputChange(change)
        if (leaf == null && !isRefused && amount != 0f) {
            val forward = amount > 0
            leaf = book.lift(forward)
            isRefused = leaf == null
            // From the outer edge the page stays under the finger.
            reach = max(size.width / 2f, if (forward) size.width - startX else startX)
        }
        leaf?.let {
            val dragged = (change.position.x - startX) * if (it.isForward) 1 else -1
            it.progress = (dragged / reach).coerceIn(0f, 1f)
            it.lead = (change.position.y / size.height * 2 - 1).coerceIn(-1f, 1f)
        }
    }
}

/** One page on its half of the book, recorded so the turning leaf can draw it bent. Pages not open are recorded only. */
@Composable
private fun BookPage(
    page: Int,
    exists: Boolean,
    isOpen: Boolean,
    size: DpSize,
    book: MushafBookState,
    viewModel: MushafViewModel,
    onToggleBookmark: (Int) -> Unit,
    modifier: Modifier,
) {
    val drawn = rememberGraphicsLayer()
    DisposableEffect(page, drawn) {
        // Drawn once into a texture, then only moved about as the leaf bends.
        drawn.compositingStrategy = CompositingStrategy.Offscreen
        book.pages[page] = drawn
        onDispose { book.pages.remove(page) }
    }
    // Odd pages are right pages, bound on their left.
    val spine = if (page % 2 == 0) MushafSpine.RIGHT else MushafSpine.LEFT
    Box(
        modifier
            .size(size)
            .graphicsLayer()
            .drawWithContent {
                drawn.record { this@drawWithContent.drawContent() }
                if (isOpen) drawLayer(drawn)
            }
            .then(if (isOpen) Modifier else Modifier.clearAndSetSemantics {})
            .paperSheet(spine, MushafPaper.paper),
    ) {
        if (exists) {
            MushafFramedPage(
                page = page,
                size = size,
                viewModel = viewModel,
                onToggleBookmark = onToggleBookmark,
                spine = spine,
                fillsSpace = true,
            )
        }
    }
}
