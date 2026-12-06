package com.hasifofficial.hidayah.features.haid.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.launch

/** The usual way to do ghusl, in order. */
private val stepRes = listOf(
    R.string.haid_ghusl_info_step_intention,
    R.string.haid_ghusl_info_step_hands,
    R.string.haid_ghusl_info_step_clean,
    R.string.haid_ghusl_info_step_wudu,
    R.string.haid_ghusl_info_step_head,
    R.string.haid_ghusl_info_step_body,
)

/**
 * What ghusl is and how it is done, from the ghusl reminder's info button.
 * Follows the iOS `HaidGhuslInfoView.swift`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaidGhuslInfoSheet(onDismiss: () -> Unit) {
    val colors = AppColors.current
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = colors.appBackground) {
        Box {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IllustrationImage(Illustration.ghusl, 56.dp)
                    Text(
                        stringResource(R.string.haid_ghusl_info_title),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.title,
                        modifier = Modifier.weight(1f).padding(end = 36.dp).semantics { heading() },
                    )
                }

                Text(stringResource(R.string.haid_ghusl_info_intro), fontSize = 15.sp, lineHeight = 21.sp, color = colors.title)

                HaidSection(title = stringResource(R.string.haid_ghusl_info_steps_title), contentSpacing = 12.dp) {
                    stepRes.forEachIndexed { index, res -> Step(index + 1, stringResource(res)) }
                }

                HaidNoteCard(icon = "info.circle", text = stringResource(R.string.haid_ghusl_info_madhab_note))
            }

            val closeLabel = stringResource(R.string.haid_ghusl_info_close)
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.backgroundGray)
                    .clickable(role = Role.Button) {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    }
                    .semantics { contentDescription = closeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(SymbolIcon.vector("xmark"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun ColumnScope.Step(number: Int, text: String) {
    val colors = AppColors.current
    Row(
        Modifier.semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .background(HaidPalette.ghuslGreen, CircleShape)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Text(text, fontSize = 14.sp, lineHeight = 19.sp, color = colors.title, modifier = Modifier.padding(top = 2.dp))
    }
}
