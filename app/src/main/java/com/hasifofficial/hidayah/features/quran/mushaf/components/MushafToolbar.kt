package com.hasifofficial.hidayah.features.quran.mushaf.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The floating bar above the page: back, where you are, the navigator, the page's note and reading settings. It
 * stands in for the top app bar so the page has the screen to itself.
 */
@Composable
fun MushafToolbar(
    pageLabel: String,
    detailLabel: String,
    onBack: () -> Unit,
    onOpenNavigator: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    hasNote: Boolean = false,
    onOpenNote: (() -> Unit)? = null,
    /** Shown while tajweed colours are on. */
    onOpenTajweedGuide: (() -> Unit)? = null,
) {
    val colors = AppColors.current
    val navigatorHint = stringResource(R.string.quran_mushaf_navigator_hint)
    Surface(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .border(0.5.dp, colors.textGray.copy(alpha = 0.12f), CircleShape),
        shape = CircleShape,
        color = if (colors.isDark) colors.sheetBackground.copy(alpha = 0.94f) else colors.appBackground.copy(alpha = 0.94f),
        shadowElevation = 6.dp,
    ) {
        Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            ToolbarIcon("chevron.backward", stringResource(R.string.quran_mushaf_back), onBack)
            Column(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clickable(role = Role.Button, onClick = onOpenNavigator)
                    .semantics(mergeDescendants = true) { onClick(navigatorHint) { onOpenNavigator(); true } },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    pageLabel,
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                    color = colors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    detailLabel,
                    fontSize = 11.sp,
                    color = colors.textGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ToolbarIcon("rectangle.split.3x1", stringResource(R.string.quran_mushaf_navigator_title), onOpenNavigator)
            if (onOpenNote != null) {
                ToolbarIcon(
                    if (hasNote) "note.text.fill" else "note.text.badge.plus",
                    stringResource(if (hasNote) R.string.quran_mushaf_edit_note else R.string.quran_mushaf_add_note),
                    onOpenNote,
                )
            }
            if (onOpenTajweedGuide != null) {
                ToolbarIcon("info.circle", stringResource(R.string.tajweed_guide_title), onOpenTajweedGuide)
            }
            ToolbarIcon("textformat.size", stringResource(R.string.quran_reading_settings_title), onOpenSettings)
        }
    }
}

@Composable
private fun ToolbarIcon(symbol: String, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(
            SymbolIcon.vector(symbol),
            contentDescription = label,
            tint = AppColors.current.lightGreen,
            modifier = Modifier.size(22.dp),
        )
    }
}
