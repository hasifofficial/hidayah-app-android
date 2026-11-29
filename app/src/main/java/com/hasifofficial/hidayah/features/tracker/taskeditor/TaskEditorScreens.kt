package com.hasifofficial.hidayah.features.tracker.taskeditor

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.forms.AppCategoryMenu
import com.hasifofficial.hidayah.shared.ui.forms.AppFormCard
import com.hasifofficial.hidayah.shared.ui.forms.AppFormHeader
import com.hasifofficial.hidayah.shared.ui.forms.AppFormScreen
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.forms.AppTextField

/** Add Task, pushed over the tracker list. Saves into the shared `TaskManager` and goes back. */
@Composable
fun AddTaskScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { AddTaskViewModel(container.taskManager) }
    AppFormScreen(title = stringResource(R.string.add_task_header_title), onBack = onBack) {
        AppFormHeader(
            icon = "plus.circle.fill",
            title = stringResource(R.string.add_task_intro_title),
            subtitle = stringResource(R.string.add_task_intro_subtitle),
            illustration = Illustration.taskAdd,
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
            onClick = { if (viewModel.save()) onBack() },
        )
    }
}

/** Add Category, pushed over the tracker list. Saves into the shared `TaskManager` and goes back. */
@Composable
fun AddCategoryScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { AddCategoryViewModel(container.taskManager) }
    AppFormScreen(title = stringResource(R.string.add_category_header_title), onBack = onBack) {
        CategoryForm(viewModel, onSaved = onBack)
    }
}
