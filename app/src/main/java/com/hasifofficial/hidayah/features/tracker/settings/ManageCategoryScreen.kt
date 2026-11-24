package com.hasifofficial.hidayah.features.tracker.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.CustomCategory
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.features.tracker.taskeditor.AddCategorySheet
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SettingsSectionHeader
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * Manage Categories (iOS `ManageCategoryView`), inside the Settings dialog: the custom
 * categories. Swipe a row to delete it (and its tasks, after confirming); tap to rename it or
 * change its icon; long-press for both.
 */
@Composable
fun ManageCategoryScreen(
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { ManageCategoryViewModel(container.taskManager) }
    val colors = AppColors.current
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    val categories = viewModel.categories

    TrackerSettingsScaffold(title = stringResource(R.string.setting_manage_category_header_title), onBack = onBack) {
        if (categories.isEmpty()) {
            EmptyState()
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                item(key = "header") {
                    SettingsSectionHeader(stringResource(R.string.setting_manage_category_section_title), topPadding = 16.dp)
                }
                items(categories, key = { it.id }) { category ->
                    CategoryRow(
                        category = category,
                        onEdit = { editingId = category.id.toString() },
                        onDelete = { deletingId = category.id.toString() },
                        modifier = Modifier.animateItem(),
                    )
                }
                item(key = "footer") {
                    Text(
                        stringResource(R.string.setting_manage_category_footer_title),
                        fontSize = 12.sp,
                        color = colors.textGray,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    )
                }
            }
        }
    }

    editingId?.let { id ->
        val category = viewModel.category(id)
        if (category == null) {
            LaunchedEffect(id) { editingId = null }
        } else {
            AddCategorySheet(taskManager = viewModel.taskManager, editing = category, onDismiss = { editingId = null })
        }
    }

    deletingId?.let { id ->
        val category = viewModel.category(id)
        if (category == null) {
            LaunchedEffect(id) { deletingId = null }
        } else {
            AlertDialog(
                onDismissRequest = { deletingId = null },
                title = { Text(stringResource(R.string.tracker_delete_category_alert_title)) },
                text = { Text(stringResource(R.string.tracker_delete_category_alert_message, category.name)) },
                confirmButton = {
                    TextButton(onClick = {
                        deletingId = null
                        viewModel.delete(category)
                    }) {
                        Text(stringResource(R.string.common_delete), color = TrackerColors.red)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingId = null }) { Text(stringResource(R.string.common_cancel)) }
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryRow(
    category: CustomCategory,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val editLabel = stringResource(R.string.tracker_edit)
    val deleteLabel = stringResource(R.string.common_delete)

    // The swipe asks for confirmation and springs back; the dialog does the deleting.
    @Suppress("DEPRECATION")
    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onDelete()
            false
        },
    )

    Box(modifier.fillMaxWidth()) {
        SwipeToDismissBox(
            state = swipeState,
            enableDismissFromStartToEnd = false,
            backgroundContent = {
                Box(
                    Modifier.fillMaxSize().background(TrackerColors.red).padding(horizontal = 20.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(SymbolIcon.vector("trash"), contentDescription = null, tint = Color.White)
                }
            },
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .background(colors.sheetBackground)
                    .combinedClickable(
                        role = Role.Button,
                        onClick = onEdit,
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuOpen = true
                        },
                    )
                    .semantics {
                        customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    SymbolIcon.vector(category.icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(32.dp).padding(5.dp),
                )
                Text(category.name, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Icon(SymbolIcon.vector("chevron.right"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(18.dp))
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(editLabel) },
                leadingIcon = { Icon(SymbolIcon.vector("pencil"), contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text(deleteLabel, color = TrackerColors.red) },
                leadingIcon = { Icon(SymbolIcon.vector("trash"), contentDescription = null, tint = TrackerColors.red) },
                onClick = {
                    menuOpen = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun EmptyState() {
    val colors = AppColors.current
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        IllustrationImage(Illustration.all, Illustration.emptyStateSize)
        Text(
            stringResource(R.string.setting_manage_category_empty_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.setting_manage_category_empty_subtitle),
            fontSize = 14.sp,
            color = colors.textGray,
            textAlign = TextAlign.Center,
        )
    }
}
