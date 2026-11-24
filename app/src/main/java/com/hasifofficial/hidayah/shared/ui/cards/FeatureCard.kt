package com.hasifofficial.hidayah.shared.ui.cards

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * A tappable card with an icon tile (or a 56dp [illustration]), a title, a description and a
 * chevron, used to open a feature from Reading and Explore (iOS `FeatureCard`).
 * Fills the width; in grids on wide screens give it `Modifier.fillMaxHeight()` too.
 */
@Composable
fun FeatureCard(
    icon: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes assetIcon: Int? = null,
    @DrawableRes illustration: Int? = null,
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(colors.lightGreen.copy(alpha = 0.14f), colors.backgroundGray)))
            .border(1.dp, colors.lightGreen.copy(alpha = 0.16f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (illustration != null) {
            IllustrationImage(illustration, size = 56.dp)
        } else {
            Box(
                Modifier.size(46.dp).background(colors.lightGreen.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                FeatureIcon(systemName = icon, size = 19.dp, assetIcon = assetIcon)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.title)
            Text(subtitle, fontSize = 13.sp, lineHeight = 17.sp, color = colors.textGray)
        }
        Icon(
            SymbolIcon.vector("chevron.right"),
            contentDescription = null,
            tint = colors.textGray,
            modifier = Modifier.padding(start = 8.dp).size(20.dp),
        )
    }
}
