package com.hasifofficial.hidayah.shared.ui.cards

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * A feature's icon, tinted green (iOS `FeatureIcon`): a drawable when [assetIcon] is given
 * (such as the Tasbih bead icon, drawn 1.45x larger like iOS), otherwise the SF Symbol
 * [systemName] through [SymbolIcon].
 *
 * @param size the iOS symbol point size; the Material icon is drawn slightly larger to match.
 */
@Composable
fun FeatureIcon(
    systemName: String,
    size: Dp,
    modifier: Modifier = Modifier,
    @DrawableRes assetIcon: Int? = null,
    tint: Color = AppColors.current.lightGreen,
) {
    if (assetIcon != null) {
        Icon(painterResource(assetIcon), contentDescription = null, tint = tint, modifier = modifier.size(size * 1.45f))
    } else {
        Icon(SymbolIcon.vector(systemName), contentDescription = null, tint = tint, modifier = modifier.size(size * 1.2f))
    }
}
