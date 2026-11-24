package com.hasifofficial.hidayah.shared.ui.reader

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The green-tinted card at the top of a reading screen (iOS `ReaderHeaderCard`): an icon tile
 * (or an [illustration]), a small uppercase [label] and a bold [title], followed by [content]
 * (for example two [ReaderSelectionButton]s).
 *
 * Like iOS, the card carries its own outer padding (16dp sides and top) so it can sit
 * directly at the top of a list; pass [outerPadding] = `PaddingValues(0.dp)` to opt out.
 */
@Composable
fun ReaderHeaderCard(
    icon: String,
    label: String,
    title: String,
    modifier: Modifier = Modifier,
    @DrawableRes illustration: Int? = null,
    outerPadding: PaddingValues = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp),
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .padding(outerPadding)
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(colors.lightGreen.copy(alpha = 0.14f), colors.backgroundGray)),
                shape,
            )
            .border(1.dp, colors.lightGreen.copy(alpha = 0.16f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            if (illustration != null) {
                IllustrationImage(illustration, size = 48.dp)
            } else {
                Box(
                    Modifier
                        .size(42.dp)
                        .background(colors.lightGreen.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SymbolIcon.vector(icon), contentDescription = null, tint = colors.lightGreen, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.textGray)
                Text(
                    title,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        content()
    }
}
