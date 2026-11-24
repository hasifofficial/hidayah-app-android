package com.hasifofficial.hidayah.features.tracker.taskeditor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.CustomCategory
import com.hasifofficial.hidayah.core.models.TaskDetails
import com.hasifofficial.hidayah.core.tracker.TaskManager
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.shared.ui.forms.AppCategoryMenu
import com.hasifofficial.hidayah.shared.ui.forms.AppDestructiveButton
import com.hasifofficial.hidayah.shared.ui.forms.AppFormCard
import com.hasifofficial.hidayah.shared.ui.forms.AppFormHeader
import com.hasifofficial.hidayah.shared.ui.forms.AppIconPicker
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.forms.AppTextField
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * A view model scoped to one presentation of a sheet: each time the sheet opens it gets a
 * fresh form, while rotation keeps the one being filled in.
 */
@Composable
private inline fun <reified VM : ViewModel> sheetViewModel(noinline create: () -> VM): VM {
    val key = rememberSaveable { UUID.randomUUID().toString() }
    return viewModel(key = key) { create() }
}

/**
 * The tracker form sheet: a full-height bottom sheet with a centred title and a Cancel
 * button (the iOS sheet's inline navigation bar), scrolling [content] kept to a readable width.
 * [content] receives `close`, which animates the sheet away before [onDismiss].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerFormSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val colors = AppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.appBackground,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(80.dp))
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Box(Modifier.width(80.dp), contentAlignment = Alignment.CenterEnd) {
                TextButton(onClick = close) {
                    Text(stringResource(R.string.common_cancel), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                content(close)
            }
        }
    }
}

/** Add Task sheet (iOS `AddTaskView`). */
@Composable
fun AddTaskSheet(taskManager: TaskManager, onDismiss: () -> Unit) {
    val viewModel = sheetViewModel { AddTaskViewModel(taskManager) }
    TrackerFormSheet(title = stringResource(R.string.add_task_header_title), onDismiss = onDismiss) { close ->
        AppFormHeader(
            icon = "plus.circle.fill",
            title = stringResource(R.string.add_task_intro_title),
            subtitle = stringResource(R.string.add_task_intro_subtitle),
        )
        AppFormCard(title = stringResource(R.string.add_task_task_detail_section_title)) {
            AppTextField(
                label = stringResource(R.string.add_task_task_detail_task_name),
                placeholder = stringResource(R.string.add_task_task_name_placeholder),
                value = viewModel.taskName,
                onValueChange = { viewModel.taskName = it },
                focusesOnAppear = true,
            )
            AppCategoryMenu(
                label = stringResource(R.string.add_task_task_detail_category),
                placeholder = stringResource(R.string.add_task_task_detail_category_placeholder),
                categories = viewModel.categories,
                selection = viewModel.selectedCategory,
                onSelect = { viewModel.selectedCategory = it },
            )
        }
        AppPrimaryButton(
            title = stringResource(R.string.add_task_task_detail_add_task_button),
            icon = "plus",
            isEnabled = viewModel.canSave,
            onClick = { if (viewModel.save()) close() },
        )
    }
}

/**
 * Add Category sheet (iOS `AddCategoryView`). With [editing], the same form edits that custom
 * category's name and icon.
 */
@Composable
fun AddCategorySheet(taskManager: TaskManager, onDismiss: () -> Unit, editing: CustomCategory? = null) {
    val viewModel = sheetViewModel { AddCategoryViewModel(taskManager, editing) }
    val isEditing = viewModel.isEditing
    TrackerFormSheet(
        title = stringResource(if (isEditing) R.string.tracker_edit_category_header_title else R.string.add_category_header_title),
        onDismiss = onDismiss,
    ) { close ->
        AppFormHeader(
            icon = if (isEditing) "pencil.circle.fill" else "square.grid.2x2.fill",
            title = stringResource(if (isEditing) R.string.tracker_edit_category_intro_title else R.string.add_category_intro_title),
            subtitle = stringResource(
                if (isEditing) R.string.tracker_edit_category_intro_subtitle else R.string.add_category_intro_subtitle,
            ),
        )
        AppFormCard(title = stringResource(R.string.add_category_category_detail_section_title)) {
            AppTextField(
                label = stringResource(R.string.add_category_category_detail_category_name),
                placeholder = stringResource(R.string.add_category_category_name_placeholder),
                value = viewModel.categoryName,
                onValueChange = { viewModel.categoryName = it },
                focusesOnAppear = !isEditing,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.add_category_category_detail_icon),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.current.textGray,
                )
                AppIconPicker(
                    selection = viewModel.iconName,
                    onSelect = { viewModel.iconName = it },
                    icons = viewModel.icons,
                )
            }
        }
        AppPrimaryButton(
            title = stringResource(
                if (isEditing) R.string.edit_task_save_button else R.string.add_category_category_detail_add_category_button,
            ),
            icon = if (isEditing) "checkmark" else "plus",
            isEnabled = viewModel.canSave,
            onClick = { if (viewModel.save()) close() },
        )
    }
}

/** Edit Task sheet (iOS `EditTaskView`): rename, move to another category or delete. */
@Composable
fun EditTaskSheet(taskManager: TaskManager, task: TaskDetails, onDismiss: () -> Unit) {
    val viewModel = sheetViewModel { EditTaskViewModel(taskManager, task) }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    // Deleted once the sheet has animated away, so it doesn't vanish mid-animation.
    var deleteRequested by remember { mutableStateOf(false) }
    TrackerFormSheet(
        title = stringResource(R.string.edit_task_header_title),
        onDismiss = {
            if (deleteRequested) viewModel.delete()
            onDismiss()
        },
    ) { close ->
        AppFormHeader(
            icon = "pencil.circle.fill",
            title = stringResource(R.string.edit_task_intro_title),
            subtitle = stringResource(R.string.edit_task_intro_subtitle),
        )
        AppFormCard(title = stringResource(R.string.edit_task_task_detail_section_title)) {
            AppTextField(
                label = stringResource(R.string.edit_task_task_detail_task_name),
                placeholder = stringResource(R.string.add_task_task_name_placeholder),
                value = viewModel.taskName,
                onValueChange = { viewModel.taskName = it },
            )
            AppCategoryMenu(
                label = stringResource(R.string.edit_task_task_detail_category),
                placeholder = stringResource(R.string.add_task_task_detail_category_placeholder),
                categories = viewModel.categories,
                selection = viewModel.selectedCategory,
                onSelect = { viewModel.selectedCategory = it },
            )
        }
        AppPrimaryButton(
            title = stringResource(R.string.edit_task_save_button),
            icon = "checkmark",
            isEnabled = viewModel.canSave,
            onClick = { if (viewModel.save()) close() },
        )
        AppDestructiveButton(
            title = stringResource(R.string.edit_task_delete_task_button),
            icon = "trash",
            onClick = { confirmingDelete = true },
        )

        if (confirmingDelete) {
            AlertDialog(
                onDismissRequest = { confirmingDelete = false },
                title = { Text(stringResource(R.string.edit_task_delete_task_confirmation_dialog_title)) },
                text = { Text(stringResource(R.string.edit_task_delete_task_confirmation_dialog_subtitle)) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmingDelete = false
                        deleteRequested = true
                        close()
                    }) {
                        Text(
                            stringResource(R.string.edit_task_delete_task_confirmation_dialog_delete_button),
                            color = TrackerColors.red,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmingDelete = false }) {
                        Text(stringResource(R.string.edit_task_delete_task_confirmation_dialog_cancel_button))
                    }
                },
            )
        }
    }
}
