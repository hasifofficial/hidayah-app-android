package com.hasifofficial.hidayah.shared.ui.forms

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.core.models.Category
import com.hasifofficial.hidayah.core.models.displayName
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.delay

/**
 * A form pushed onto a back stack: a bar with [title] and a back button, then [content] in a
 * scrolling column kept to a readable width on tablets. The column makes room for the keyboard.
 */
@Composable
fun AppFormScreen(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        containerColor = AppColors.current.appBackground,
        topBar = { AppTopBar(title = title, onBack = onBack) },
    ) { padding ->
        ContentWidth(
            maxWidth = 640.dp,
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content,
            )
        }
    }
}

/**
 * The green-tinted header card at the top of a form: icon tile, bold title and a grey
 * subtitle.
 *
 * @param illustration a 3D illustration shown in place of the [icon] tile.
 */
@Composable
fun AppFormHeader(
    icon: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    @DrawableRes illustration: Int? = null,
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(colors.lightGreen.copy(alpha = 0.12f), colors.backgroundGray)), shape)
            .border(1.dp, colors.lightGreen.copy(alpha = 0.14f), shape)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (illustration != null) {
            IllustrationImage(illustration, 46.dp)
        } else {
            Box(
                Modifier.size(42.dp).background(colors.lightGreen.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SymbolIcon.vector(icon), contentDescription = null, tint = colors.lightGreen, modifier = Modifier.size(21.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.title)
            Text(subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = colors.textGray)
        }
    }
}

/** A grey rounded card with a small uppercase [title] above its [content]. */
@Composable
fun AppFormCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.backgroundGray)
            .border(1.dp, colors.textGray.copy(alpha = 0.06f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(title.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textGray)
        content()
    }
}

/**
 * A labelled single-line text field in the form style.
 *
 * @param focusesOnAppear brings up the keyboard once the screen has finished appearing
 *   (after [AutoFocus.DELAY_MILLIS], so a sheet or push animation can settle first).
 */
@Composable
fun AppTextField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusesOnAppear: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = AppColors.current
    val focusRequester = remember { FocusRequester() }
    if (focusesOnAppear) {
        LaunchedEffect(Unit) {
            delay(AutoFocus.DELAY_MILLIS)
            runCatching { focusRequester.requestFocus() }
        }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textGray)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 15.sp, color = colors.title),
            cursorBrush = SolidColor(colors.lightGreen),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentDescription = label },
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .background(colors.appBackground.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) Text(placeholder, fontSize = 15.sp, color = colors.textGray.copy(alpha = 0.7f))
                    inner()
                }
            },
        )
    }
}

object AutoFocus {
    /** Long enough for a push or sheet presentation to settle. */
    const val DELAY_MILLIS = 450L
}

/**
 * A labelled field that opens a menu of tracker categories.
 * Shows [placeholder] in grey until a category is chosen.
 */
@Composable
fun AppCategoryMenu(
    label: String,
    placeholder: String,
    categories: List<Category>,
    selection: Category?,
    onSelect: (Category) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val resources = LocalResources.current
    var expanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textGray)
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.appBackground.copy(alpha = 0.65f))
                    .clickable(role = Role.DropdownList) { expanded = true }
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(30.dp).background(colors.lightGreen.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        SymbolIcon.vector(selection?.icon ?: "square.grid.2x2"),
                        contentDescription = null,
                        tint = colors.lightGreen,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    selection?.displayName(resources::getString) ?: placeholder,
                    fontSize = 14.sp,
                    color = if (selection == null) colors.textGray else colors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(SymbolIcon.vector("chevron.up.chevron.down"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category.displayName(resources::getString)) },
                        leadingIcon = { Icon(SymbolIcon.vector(category.icon), contentDescription = null) },
                        onClick = {
                            expanded = false
                            onSelect(category)
                        },
                    )
                }
            }
        }
    }
}

/**
 * A 5-column grid of icons to pick from, the chosen one filled green.
 *
 * @param icons icon names; defaults to the tracker category choices.
 */
@Composable
fun AppIconPicker(
    selection: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<String> = SymbolIcon.categoryChoices,
    columns: Int = 5,
) {
    val colors = AppColors.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        icons.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { icon ->
                    val isSelected = icon == selection
                    val shape = RoundedCornerShape(11.dp)
                    Box(
                        Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(shape)
                            .background(if (isSelected) colors.lightGreen else colors.appBackground.copy(alpha = 0.65f))
                            .border(1.dp, if (isSelected) colors.lightGreen else colors.lightGreen.copy(alpha = 0.12f), shape)
                            .clickable(role = Role.RadioButton) { onSelect(icon) }
                            .semantics {
                                contentDescription = icon
                                selected = isSelected
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            SymbolIcon.vector(icon),
                            contentDescription = null,
                            tint = if (isSelected) Color.White else colors.lightGreen,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** The full-width green 50dp button that confirms a form. */
@Composable
fun AppPrimaryButton(
    title: String,
    icon: String,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    FormButton(
        title = title,
        icon = icon,
        contentColor = Color.White,
        background = if (isEnabled) colors.lightGreen else colors.lightGreen.copy(alpha = 0.35f),
        enabled = isEnabled,
        onClick = onClick,
        modifier = modifier,
    )
}

/** A full-width button in the app's green tint, for an action beside an [AppPrimaryButton] that matters less. */
@Composable
fun AppSecondaryButton(title: String, icon: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    FormButton(
        title = title,
        icon = icon,
        contentColor = colors.lightGreen,
        background = colors.lightGreen.copy(alpha = 0.14f),
        enabled = true,
        onClick = onClick,
        modifier = modifier,
    )
}

/** A full-width red-tinted button for actions that remove something. */
@Composable
fun AppDestructiveButton(title: String, icon: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val red = Color(0xFFFF3B30)
    FormButton(title, icon, contentColor = red, background = red.copy(alpha = 0.1f), enabled = true, onClick = onClick, modifier = modifier)
}

@Composable
private fun FormButton(
    title: String,
    icon: String,
    contentColor: Color,
    background: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = null, tint = contentColor, modifier = Modifier.size(17.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = contentColor)
    }
}
