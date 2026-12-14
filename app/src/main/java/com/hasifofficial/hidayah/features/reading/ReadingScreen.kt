package com.hasifofficial.hidayah.features.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.featureflags.LocalFeatureAvailability
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.shared.ui.cards.FeatureCard
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * Landing page of the Reading tab: one card per reading collection, each
 * opening its own screen on the tab's back stack.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingScreen(
    onOpenQuran: () -> Unit, onOpenMathurat: () -> Unit, onOpenHisnulMuslim: () -> Unit, onOpenSettings: () -> Unit,
) {
    val topBarBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val availability = LocalFeatureAvailability.current
    Scaffold(
        modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
        containerColor = AppColors.current.appBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.reading_header_title),
                large = true,
                scrollBehavior = topBarBehavior,
                actions = { SettingsButton(onOpenSettings) },
            )
        },
    ) { padding ->
        // One card per row on every screen size; on tablets centred and kept to a readable width.
        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            modifier = Modifier.fillMaxSize().padding(padding).wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (availability.isEnabled(AppFeature.QURAN)) {
                item(key = "quran") {
                    FeatureCard(
                        icon = "book.fill",
                        title = stringResource(R.string.surah_list_header_title),
                        subtitle = stringResource(R.string.reading_quran_subtitle),
                        onClick = onOpenQuran,
                        illustration = AppFeature.QURAN.illustration,
                        modifier = Modifier.fillMaxHeight().loadAnimation(),
                    )
                }
            }
            if (availability.isEnabled(AppFeature.MATHURAT)) {
                item(key = "mathurat") {
                    FeatureCard(
                        icon = "sun.horizon.fill",
                        title = stringResource(R.string.mathurat_header_title),
                        subtitle = stringResource(R.string.reading_mathurat_subtitle),
                        onClick = onOpenMathurat,
                        illustration = AppFeature.MATHURAT.illustration,
                        modifier = Modifier.fillMaxHeight().loadAnimation(delayMillis = 50),
                    )
                }
            }
            if (availability.isEnabled(AppFeature.HISN)) {
                item(key = "hisn") {
                    FeatureCard(
                        icon = AppFeature.HISN.icon,
                        title = stringResource(R.string.hisn_header_title),
                        subtitle = stringResource(R.string.reading_hisn_subtitle),
                        onClick = onOpenHisnulMuslim,
                        illustration = AppFeature.HISN.illustration,
                        modifier = Modifier.fillMaxHeight().loadAnimation(delayMillis = 100),
                    )
                }
            }
        }
    }
}
