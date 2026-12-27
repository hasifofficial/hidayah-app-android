package com.hasifofficial.hidayah.app.root

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.navigation.AppRoute
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.LocalIsNarrowPane
import com.hasifofficial.hidayah.shared.ui.components.LocalSidebarButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * Shows a reading list beside what is open from it. Both stay entries of the same back stack
 * (split the way `ListDetailPath` does), so going back and folding work as on a phone. Lists
 * are the entries marked with [listPane]; returns null, for one screen at a time, without one.
 */
class ListDetailSceneStrategy(private val isEnabled: Boolean) : SceneStrategy<AppRoute> {
    override fun SceneStrategyScope<AppRoute>.calculateScene(entries: List<NavEntry<AppRoute>>): Scene<AppRoute>? {
        if (!isEnabled) return null
        val start = entries.indexOfFirst { it.isList }
        if (start < 0) return null
        val lists = entries.drop(start).takeWhile { it.isList }
        return ListDetailScene(
            key = lists.first().contentKey,
            list = lists.last(),
            detail = entries.drop(start + lists.size).lastOrNull(),
            previousEntries = entries.dropLast(1),
        )
    }

    private val NavEntry<AppRoute>.isList get() = LIST_ILLUSTRATION in metadata

    companion object {
        const val LIST_ILLUSTRATION = "hidayah-list-illustration"

        /** Marks an entry as a list, with the picture shown beside it until something is chosen. */
        fun listPane(@DrawableRes illustration: Int): Map<String, Any> = mapOf(LIST_ILLUSTRATION to illustration)
    }
}

private data class ListDetailScene(
    override val key: Any,
    private val list: NavEntry<AppRoute>,
    private val detail: NavEntry<AppRoute>?,
    override val previousEntries: List<NavEntry<AppRoute>>,
) : Scene<AppRoute> {
    override val entries: List<NavEntry<AppRoute>> = listOfNotNull(list, detail)

    override val content: @Composable () -> Unit = {
        BoxWithConstraints(Modifier.fillMaxSize().background(AppColors.current.appBackground)) {
            val listWidth = (maxWidth * 0.4f).coerceIn(340.dp, 360.dp)
            Row(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .width(listWidth)
                        .fillMaxHeight()
                        .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.End)),
                ) {
                    CompositionLocalProvider(LocalIsNarrowPane provides true) {
                        key(list.contentKey) { list.Content() }
                    }
                }
                VerticalDivider(color = AppColors.current.textGray.copy(alpha = 0.15f))
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)),
                ) {
                    // The list's bar has the menu button.
                    CompositionLocalProvider(LocalSidebarButton provides null) {
                        if (detail != null) {
                            key(detail.contentKey) { detail.Content() }
                        } else {
                            EmptyDetail(
                                list.metadata[ListDetailSceneStrategy.LIST_ILLUSTRATION] as? Int ?: Illustration.quranClosed,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The reading side until something is chosen from the list. */
@Composable
private fun EmptyDetail(@DrawableRes illustration: Int) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        IllustrationImage(illustration, Illustration.emptyStateSize)
        Text(
            stringResource(R.string.list_detail_empty_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.current.title,
            textAlign = TextAlign.Center,
        )
    }
}
