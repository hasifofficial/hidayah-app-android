package com.hasifofficial.hidayah.shared.ui.forms

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** A Material 3 search input with a magnifier and a clear button, used by Search and Hisnul Muslim. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchField(query: String, onQueryChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    val colors = AppColors.current
    Box(modifier.fillMaxWidth()) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.lightGreen.copy(alpha = 0.12f), SearchBarDefaults.inputFieldShape),
            placeholder = { Text(placeholder, maxLines = 1) },
            leadingIcon = { Icon(SymbolIcon.vector("magnifyingglass"), contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(SymbolIcon.vector("xmark.circle.fill"), contentDescription = stringResource(R.string.search_clear_accessibility))
                    }
                }
            },
            singleLine = true,
            shape = SearchBarDefaults.inputFieldShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.backgroundGray,
                unfocusedContainerColor = colors.backgroundGray,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = colors.lightGreen,
                focusedLeadingIconColor = colors.textGray,
                unfocusedLeadingIconColor = colors.textGray,
                // textGray, not placeholderGray: that one is the faint shimmer colour, too light for text.
                focusedPlaceholderColor = colors.textGray,
                unfocusedPlaceholderColor = colors.textGray,
            ),
        )
    }
}
