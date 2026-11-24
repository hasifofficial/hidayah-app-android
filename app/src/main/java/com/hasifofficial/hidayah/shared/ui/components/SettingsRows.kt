package com.hasifofficial.hidayah.shared.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * A flat Settings row: icon, title, an optional grey [value] and a chevron
 * (iOS `SettingsActionRow`). The whole row is the tap target.
 *
 * @param icon an SF Symbol name, resolved through [SymbolIcon].
 * @param titleColor override for destructive rows (e.g. `Color.Red`).
 */
@Composable
fun SettingsActionRow(
    icon: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    showsDisclosure: Boolean = true,
    enabled: Boolean = true,
    titleColor: Color = Color.Unspecified,
) {
    val colors = AppColors.current
    val primary = if (titleColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else titleColor
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIcon(icon, tint = primary)
        Text(title, fontSize = 14.sp, color = primary, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(
                value,
                fontSize = 14.sp,
                color = colors.textGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Only the title stretches, so the value sits right next to the chevron.
                // Capped so a long value cannot squeeze the title away.
                modifier = Modifier.widthIn(max = 200.dp),
            )
        }
        if (showsDisclosure) {
            Icon(SymbolIcon.vector("chevron.right"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * A flat Settings row with a green switch (iOS `SettingsToggleRow`). Tapping anywhere on the
 * row toggles it, and TalkBack reads it as one switch.
 */
@Composable
fun SettingsToggleRow(
    icon: String,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIcon(icon, tint = MaterialTheme.colorScheme.onSurface)
        Text(title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = AppColors.current.lightGreen,
                checkedThumbColor = Color.White,
                checkedBorderColor = AppColors.current.lightGreen,
            ),
        )
    }
}

/**
 * The bold title above a group of Settings rows (iOS `SettingsSectionHeader`).
 * Use [topPadding] = 16.dp for the first section on a screen.
 */
@Composable
fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    topPadding: Dp = 24.dp,
) {
    Text(
        title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = topPadding, bottom = 8.dp)
            .semantics { heading() },
    )
}

/** The 32dp icon slot that starts every Settings row. */
@Composable
fun SettingsRowIcon(icon: String, tint: Color, modifier: Modifier = Modifier) {
    Icon(SymbolIcon.vector(icon), contentDescription = null, tint = tint, modifier = modifier.padding(4.dp).size(24.dp))
}
