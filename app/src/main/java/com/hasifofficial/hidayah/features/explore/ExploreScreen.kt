package com.hasifofficial.hidayah.features.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.featureflags.LocalFeatureAvailability
import com.hasifofficial.hidayah.shared.ui.cards.FeatureCard
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** The app's main features in one list, opened from Home. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onOpenFeature: (AppFeature) -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit,
) {
    val topBarBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val features = LocalFeatureAvailability.current.exploreFeatures
    Scaffold(
        modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
        containerColor = AppColors.current.appBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.explore_header_title),
                onBack = onBack,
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
            itemsIndexed(features, key = { _, feature -> feature.key }) { index, feature ->
                FeatureCard(
                    icon = feature.icon,
                    title = stringResource(feature.titleRes),
                    subtitle = stringResource(feature.subtitleRes),
                    onClick = { onOpenFeature(feature) },
                    assetIcon = feature.assetIcon,
                    illustration = feature.illustration,
                    modifier = Modifier.fillMaxHeight().loadAnimation(delayMillis = index * 40),
                )
            }
        }
    }
}
