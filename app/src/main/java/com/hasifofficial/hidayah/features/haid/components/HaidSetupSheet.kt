package com.hasifofficial.hidayah.features.haid.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.haid.Madhab
import com.hasifofficial.hidayah.features.haid.HaidViewModel
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.AppFormCard
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The first-time setup: a short explanation, the madhab whose limits the notes use, and where
 * the data is kept. Shown again from the privacy line to change the madhab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaidSetupSheet(
    initialMadhab: Madhab,
    canDismiss: Boolean,
    onContinue: (Madhab) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AppColors.current
    val context = LocalContext.current
    var madhab by rememberSaveable { mutableStateOf(initialMadhab) }

    ModalBottomSheet(
        onDismissRequest = { if (canDismiss) onDismiss() },
        // Until setup is done it can't be swiped or tapped away; she must tap Continue, as on iOS.
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden || canDismiss },
        ),
        containerColor = colors.appBackground,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                stringResource(R.string.haid_header_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            IllustrationImage(Illustration.haid, 110.dp, Modifier.align(Alignment.CenterHorizontally))
            Text(stringResource(R.string.haid_setup_message), fontSize = 15.sp, lineHeight = 21.sp, color = colors.title)

            AppFormCard(title = stringResource(R.string.haid_setup_madhab_section)) {
                Column(Modifier.selectableGroup()) {
                    Madhab.entries.forEachIndexed { index, option ->
                        val isSelected = option == madhab
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .semantics { selected = isSelected }
                                .clickable(role = Role.RadioButton) { madhab = option }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                HaidViewModel.madhabName(context, option),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.title,
                                modifier = Modifier.weight(1f),
                            )
                            if (isSelected) {
                                Icon(SymbolIcon.vector("checkmark"), contentDescription = null, tint = HaidPalette.rose, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (index != Madhab.entries.lastIndex) HorizontalDivider(color = colors.textGray.copy(alpha = 0.15f))
                    }
                }
                Text(stringResource(R.string.haid_setup_madhab_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.textGray)
            }

            HaidNoteCard(icon = "lock", text = stringResource(R.string.haid_setup_privacy), tint = HaidPalette.rose)

            AppPrimaryButton(
                title = stringResource(R.string.haid_setup_continue),
                icon = "checkmark",
                isEnabled = true,
                onClick = { onContinue(madhab) },
            )
        }
    }
}
