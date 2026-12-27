package com.hasifofficial.hidayah.features.settings.homeshortcuts

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.featureflags.LocalFeatureAvailability
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.home.HomeShortcuts
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.cards.FeatureIcon
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SettingsActionRow
import com.hasifofficial.hidayah.shared.ui.components.SettingsSectionHeader
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.isWideLayout
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

private val RowHeight = 52.dp
private val DestructiveRed = Color(0xFFFF3B30)

/**
 * Settings › Home Shortcuts: choose and order the features (up to three on a phone, four to six
 * on a wide screen) shown on Home before the "All" tile, with a live preview of the row. Drag the handle to
 * reorder; TalkBack users get Move up / Move down / Remove actions on each row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeShortcutsScreen(
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val availability = LocalFeatureAvailability.current
    val isWide = isWideLayout
    val viewModel = viewModel { HomeShortcutsViewModel(container.storage, availability, isWide) }
    val colors = AppColors.current

    Scaffold(
        containerColor = colors.sheetBackground,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.setting_home_shortcuts_title), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SymbolIcon.vector("chevron.backward"), contentDescription = stringResource(R.string.common_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.sheetBackground,
                    scrolledContainerColor = colors.sheetBackground,
                ),
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
                    .animateContentSize(),
            ) {
                SettingsSectionHeader(stringResource(R.string.home_shortcuts_preview_title), topPadding = 16.dp)
                ShortcutPreviewRow(
                    features = viewModel.selected,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )

                SettingsSectionHeader(stringResource(R.string.home_shortcuts_selected_title))
                SelectedList(viewModel)
                Note(
                    if (viewModel.isWide) {
                        stringResource(
                            R.string.home_shortcuts_wide_footer,
                            viewModel.range.first,
                            viewModel.range.last,
                            HomeShortcuts.LIMIT,
                        )
                    } else {
                        stringResource(R.string.home_shortcuts_footer, HomeShortcuts.LIMIT)
                    },
                )

                val available = viewModel.available
                if (available.isNotEmpty()) {
                    SettingsSectionHeader(stringResource(R.string.home_shortcuts_available_title))
                    available.forEach { feature ->
                        key("add-${feature.key}") { AddRow(feature, enabled = viewModel.canAdd, onAdd = { viewModel.add(feature) }) }
                    }
                    if (!viewModel.canAdd) Note(stringResource(R.string.home_shortcuts_full_footer))
                }

                if (!viewModel.isDefault) {
                    Spacer(Modifier.height(16.dp))
                    SettingsActionRow(
                        icon = "arrow.counterclockwise",
                        title = stringResource(R.string.home_shortcuts_reset),
                        showsDisclosure = false,
                        onClick = viewModel::resetToDefault,
                    )
                }
            }
        }
    }
}

/** The "On Home" rows: remove button, name and a drag handle that reorders. */
@Composable
private fun SelectedList(viewModel: HomeShortcutsViewModel) {
    val colors = AppColors.current
    val view = LocalView.current
    val rowHeightPx = with(LocalDensity.current) { RowHeight.toPx() }
    var dragging by remember { mutableStateOf<AppFeature?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    val moveUp = stringResource(R.string.home_shortcuts_move_up)
    val moveDown = stringResource(R.string.home_shortcuts_move_down)

    Column {
        viewModel.selected.forEachIndexed { index, feature ->
            key(feature) {
                val isDragging = dragging == feature
                val title = stringResource(feature.titleRes)
                val removeLabel = stringResource(R.string.home_shortcuts_remove_accessibility, title)
                Row(
                    Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragging) dragOffset else 0f }
                        .then(if (isDragging) Modifier.shadow(6.dp, RoundedCornerShape(12.dp)) else Modifier)
                        .background(colors.sheetBackground, RoundedCornerShape(12.dp))
                        .fillMaxWidth()
                        .height(RowHeight)
                        .semantics(mergeDescendants = true) {
                            customActions = buildList {
                                if (index > 0) add(CustomAccessibilityAction(moveUp) { viewModel.move(index, index - 1); true })
                                if (index < viewModel.selected.lastIndex) {
                                    add(CustomAccessibilityAction(moveDown) { viewModel.move(index, index + 1); true })
                                }
                                if (viewModel.canRemove) add(CustomAccessibilityAction(removeLabel) { viewModel.remove(feature); true })
                            }
                        }
                        .padding(start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { viewModel.remove(feature) }, enabled = viewModel.canRemove) {
                        Icon(
                            SymbolIcon.vector("minus.circle.fill"),
                            contentDescription = removeLabel,
                            tint = if (viewModel.canRemove) DestructiveRed else colors.textGray.copy(alpha = 0.4f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        title,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 4.dp),
                    )
                    Box(
                        Modifier
                            .size(48.dp)
                            .pointerInput(feature) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragging = feature
                                        dragOffset = 0f
                                        AppHaptics.selection(view)
                                    },
                                    onDragEnd = { dragging = null; dragOffset = 0f },
                                    onDragCancel = { dragging = null; dragOffset = 0f },
                                ) { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    val current = viewModel.selected.indexOf(feature)
                                    if (dragOffset > rowHeightPx / 2 && current < viewModel.selected.lastIndex) {
                                        viewModel.move(current, current + 1)
                                        dragOffset -= rowHeightPx
                                        AppHaptics.selection(view)
                                    } else if (dragOffset < -rowHeightPx / 2 && current > 0) {
                                        viewModel.move(current, current - 1)
                                        dragOffset += rowHeightPx
                                        AppHaptics.selection(view)
                                    }
                                }
                            }
                            .clearAndSetSemantics { },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(SymbolIcon.vector("line.3.horizontal"), contentDescription = null, tint = colors.textGray)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddRow(feature: AppFeature, enabled: Boolean, onAdd: () -> Unit) {
    val colors = AppColors.current
    val title = stringResource(feature.titleRes)
    val label = stringResource(R.string.home_shortcuts_add_accessibility, title)
    Row(
        Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onAdd)
            .semantics { contentDescription = label }
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            SymbolIcon.vector("plus.circle.fill"),
            contentDescription = null,
            tint = if (enabled) colors.lightGreen else colors.textGray.copy(alpha = 0.5f),
            modifier = Modifier.size(22.dp),
        )
        Text(
            title,
            fontSize = 14.sp,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else colors.textGray,
        )
    }
}

/** A small grey note under a section, as in Tracker Settings. */
@Composable
private fun Note(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = AppColors.current.textGray,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp),
    )
}

/**
 * A non-interactive copy of Home's shortcut row (the selected features, then "All"), so the
 * user sees the result while editing.
 */
@Composable
private fun ShortcutPreviewRow(features: List<AppFeature>, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        features.forEach { feature ->
            key(feature) {
                PreviewTile(
                    icon = feature.icon,
                    assetIcon = feature.assetIcon,
                    illustration = feature.illustration,
                    title = stringResource(feature.shortTitleRes),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        PreviewTile(
            icon = "square.grid.2x2.fill",
            assetIcon = null,
            illustration = AppFeature.allIllustration,
            title = stringResource(R.string.home_explore_all),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PreviewTile(icon: String, assetIcon: Int?, illustration: Int?, title: String, modifier: Modifier) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(16.dp)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(shape)
                .background(colors.backgroundGray)
                .border(1.dp, colors.lightGreen.copy(alpha = 0.12f), shape),
            contentAlignment = Alignment.Center,
        ) {
            if (illustration != null) IllustrationImage(illustration, size = 46.dp)
            else FeatureIcon(systemName = icon, size = 20.dp, assetIcon = assetIcon)
        }
        Text(
            title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
