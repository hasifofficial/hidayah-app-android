package com.hasifofficial.hidayah.features.home.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.shared.ui.cards.FeatureIcon
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** The row of feature shortcuts on Home, ending with the "All" tile (iOS `HomeShortcutRow`). */
@Composable
fun HomeShortcutRow(
    features: List<AppFeature>,
    onOpen: (AppFeature) -> Unit,
    onOpenAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        features.forEach { feature ->
            HomeShortcutTile(
                icon = feature.icon,
                assetIcon = feature.assetIcon,
                illustration = feature.illustration,
                title = stringResource(feature.shortTitleRes),
                accessibilityLabel = stringResource(feature.titleRes),
                onClick = { onOpen(feature) },
                modifier = Modifier.weight(1f),
            )
        }
        HomeShortcutTile(
            icon = "square.grid.2x2.fill",
            illustration = AppFeature.allIllustration,
            title = stringResource(R.string.home_explore_all),
            accessibilityLabel = stringResource(R.string.home_explore_all_accessibility),
            onClick = onOpenAll,
            modifier = Modifier.weight(1f),
        )
    }
}

/** One shortcut: an illustration (or icon) in a rounded tile with a short name under it. */
@Composable
fun HomeShortcutTile(
    icon: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes assetIcon: Int? = null,
    @DrawableRes illustration: Int? = null,
    accessibilityLabel: String? = null,
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(16.dp)
    val label = accessibilityLabel ?: title
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(shape)
                .background(colors.backgroundGray)
                .border(1.dp, colors.lightGreen.copy(alpha = 0.12f), shape),
            contentAlignment = Alignment.Center,
        ) {
            if (illustration != null) {
                IllustrationImage(illustration, size = 46.dp)
            } else {
                FeatureIcon(systemName = icon, size = 20.dp, assetIcon = assetIcon)
            }
        }
        Text(
            title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
