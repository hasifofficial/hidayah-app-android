package com.hasifofficial.hidayah.features.haid.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * A section with its title above the card, in sentence case, like the section titles on
 * Qada Fasting and the Istiqamah Tracker. Follows the iOS `HaidFormSection`.
 *
 * @param bordered the faint outline form cards have
 * @param titleTopPadding extra room above the title, for sections that follow other cards
 */
@Composable
fun HaidSection(
    title: String,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 18,
    bordered: Boolean = false,
    contentSpacing: Dp = 14.dp,
    titleTopPadding: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(cornerRadius.dp)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .padding(top = titleTopPadding)
                .semantics { heading() },
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.backgroundGray)
                .then(if (bordered) Modifier.border(1.dp, colors.textGray.copy(alpha = 0.06f), shape) else Modifier)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(contentSpacing),
            content = content,
        )
    }
}

/** A form section: [HaidSection] with the form card's outline. */
@Composable
fun HaidFormSection(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    HaidSection(title = title, modifier = modifier, bordered = true, content = content)
