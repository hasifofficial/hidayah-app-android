package com.hasifofficial.hidayah.shared.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.quran.TajweedLegendItem
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.launch

/**
 * What each tajweed colour means, opened from the Quran reader. It opens at half height so the
 * ayahs stay in view, and can be dragged up for the whole list.
 *
 * @param includesHeavyLetters heavy letters are coloured in the Mushaf only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TajweedGuideSheet(onDismiss: () -> Unit, includesHeavyLetters: Boolean = false) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    val colors = AppColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.appBackground,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Balances Done so the title stays centred.
            Spacer(Modifier.size(width = 64.dp, height = 1.dp))
            Text(
                stringResource(R.string.tajweed_guide_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            TextButton(onClick = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }) {
                Text(stringResource(R.string.quran_reading_done), fontWeight = FontWeight.SemiBold, color = colors.lightGreen)
            }
        }
        ContentWidth(maxWidth = 640.dp) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.tajweed_guide_intro), fontSize = 13.sp, color = colors.textGray)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.backgroundGray),
                ) {
                    TajweedLegendItem.items(includesHeavyLetters).forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                Modifier.padding(start = 40.dp),
                                color = colors.textGray.copy(alpha = 0.15f),
                            )
                        }
                        GuideRow(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideRow(item: TajweedLegendItem) {
    val colors = AppColors.current
    val color = item.color(colors.isDark)
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.padding(top = 2.dp).size(14.dp).background(color, CircleShape))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(item.titleRes), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = color)
            Text(stringResource(item.descriptionRes), fontSize = 13.sp, lineHeight = 17.sp, color = colors.title)
        }
    }
}
