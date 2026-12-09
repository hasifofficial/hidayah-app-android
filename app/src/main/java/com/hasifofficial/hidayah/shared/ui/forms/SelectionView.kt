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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.launch

/**
 * One choice in a [SelectionView]. [value] identifies it (and is compared
 * with the selected value); [item] carries the model behind it, such as an `EditionResponse`.
 */
data class ItemSelector<out T>(val title: String, val value: String, val item: T? = null)

/**
 * A list of choices with a radio dot on the selected one, under a title bar with a close
 * button. Usually shown through [SelectionSheet]; use this directly to
 * embed the list in your own container. A [searchPrompt] shows a search field over the list
 * that filters it by title, for long lists.
 */
@Composable
fun <T> SelectionView(
    title: String,
    items: List<ItemSelector<T>>,
    selectedValue: String?,
    onSelect: (ItemSelector<T>) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    searchPrompt: String? = null,
) {
    val colors = AppColors.current
    val listState = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf("") }
    val shownItems = remember(items, query, searchPrompt) { filtered(items, query.takeIf { searchPrompt != null }) }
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
        if (searchPrompt != null) {
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                placeholder = { Text(searchPrompt, maxLines = 1) },
                leadingIcon = { Icon(SymbolIcon.vector("magnifyingglass"), contentDescription = null) },
                singleLine = true,
                shape = SearchBarDefaults.inputFieldShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colors.backgroundGray,
                    unfocusedContainerColor = colors.backgroundGray,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = colors.lightGreen,
                    focusedPlaceholderColor = colors.textGray,
                    unfocusedPlaceholderColor = colors.textGray,
                ),
            )
        }
        HorizontalDivider(color = colors.textGray.copy(alpha = 0.2f))
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
            items(shownItems, key = { it.value }) { item ->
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
 * The [items] whose title contains [query], ignoring case and accents ("bandung" finds
 * "Kota Bandung"); all of them when [query] is null or blank.
 */
private fun <T> filtered(items: List<ItemSelector<T>>, query: String?): List<ItemSelector<T>> {
    val text = query?.trim().orEmpty()
    if (text.isEmpty()) return items
    val needle = folded(text)
    return items.filter { folded(it.title).contains(needle) }
}

private fun folded(text: String): String =
    java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(java.util.Locale.ROOT)

/**
 * [SelectionView] in a full-height bottom sheet. Choosing an item calls [onSelect] and then
 * [onDismiss]. Show it while some state is non-null and clear that in [onDismiss].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectionSheet(
    title: String,
    items: List<ItemSelector<T>>,
    selectedValue: String?,
    onSelect: (ItemSelector<T>) -> Unit,
    onDismiss: () -> Unit,
    searchPrompt: String? = null,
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
            searchPrompt = searchPrompt,
        )
    }
}
