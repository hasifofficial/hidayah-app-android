package com.hasifofficial.hidayah.shared.ui.forms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.launch

/**
 * One choice in a [SelectionView] (iOS `ItemSelector`). [value] identifies it (and is compared
 * with the selected value); [item] carries the model behind it, such as an `EditionResponse`.
 */
data class ItemSelector<out T>(val title: String, val value: String, val item: T? = null)

/**
 * A list of choices with a radio dot on the selected one, under a title bar with a close
 * button (iOS `SelectionView`). Usually shown through [SelectionSheet]; use this directly to
 * embed the list in your own container.
 */
@Composable
fun <T> SelectionView(
    title: String,
    items: List<ItemSelector<T>>,
    selectedValue: String?,
    onSelect: (ItemSelector<T>) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val listState = rememberLazyListState()
    LaunchedEffect(items, selectedValue) {
        val index = items.indexOfFirst { it.value == selectedValue }
        if (index > 3) listState.scrollToItem(index - 3)
    }
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(SymbolIcon.vector("xmark"), contentDescription = stringResource(R.string.common_close), tint = colors.textGray)
            }
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Spacer(Modifier.size(48.dp))
        }
        HorizontalDivider(color = colors.textGray.copy(alpha = 0.2f))
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
            items(items, key = { it.value }) { item ->
                val isSelected = item.value == selectedValue
                Row(
                    Modifier
                        .fillMaxWidth()
                        .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(item) }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(item.title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    Icon(
                        SymbolIcon.vector(if (isSelected) "circle.fill" else "circle"),
                        contentDescription = null,
                        tint = if (isSelected) colors.lightGreen else colors.textGray,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            item { Box(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) }
        }
    }
}

/**
 * [SelectionView] in a full-height bottom sheet. Choosing an item calls [onSelect] and then
 * [onDismiss], like iOS. Show it while some state is non-null and clear that in [onDismiss].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectionSheet(
    title: String,
    items: List<ItemSelector<T>>,
    selectedValue: String?,
    onSelect: (ItemSelector<T>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppColors.current.sheetBackground,
        dragHandle = null,
    ) {
        SelectionView(
            title = title,
            items = items,
            selectedValue = selectedValue,
            onSelect = {
                onSelect(it)
                close()
            },
            onClose = close,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
