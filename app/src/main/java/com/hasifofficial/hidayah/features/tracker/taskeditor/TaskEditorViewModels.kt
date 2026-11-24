package com.hasifofficial.hidayah.features.tracker.taskeditor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.core.models.Category
import com.hasifofficial.hidayah.core.models.CustomCategory
import com.hasifofficial.hidayah.core.models.TaskDetails
import com.hasifofficial.hidayah.core.tracker.TaskManager
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon

/** Add Task form (iOS `AddTaskViewModel`). Starts on the first category. */
class AddTaskViewModel(private val taskManager: TaskManager) : ViewModel() {
    var taskName by mutableStateOf("")
    var selectedCategory by mutableStateOf<Category?>(null)
    val categories: List<Category> get() = taskManager.allCategories()

    init {
        selectedCategory = categories.firstOrNull()
    }

    private val trimmedName: String get() = taskName.trim()

    val canSave: Boolean get() = trimmedName.isNotEmpty() && selectedCategory != null

    fun save(): Boolean {
        val category = selectedCategory
        if (!canSave || category == null) return false
        taskManager.addTask(trimmedName, category)
        return true
    }
}

/** Edit Task form (iOS `EditTaskView` state): rename, move or delete one task. */
class EditTaskViewModel(private val taskManager: TaskManager, private val task: TaskDetails) : ViewModel() {
    var taskName by mutableStateOf(task.name)
    var selectedCategory by mutableStateOf<Category?>(task.category)
    val categories: List<Category> get() = taskManager.allCategories()

    private val trimmedName: String get() = taskName.trim()

    val canSave: Boolean get() = trimmedName.isNotEmpty() && selectedCategory != null

    fun save(): Boolean {
        val category = selectedCategory
        if (!canSave || category == null) return false
        taskManager.updateTask(task, trimmedName, category)
        return true
    }

    fun delete() = taskManager.deleteTask(task)
}

/**
 * Add Category form (iOS `AddCategoryViewModel`); with [editing], the same form renames a
 * custom category or changes its icon.
 */
class AddCategoryViewModel(
    private val taskManager: TaskManager,
    private val editing: CustomCategory? = null,
) : ViewModel() {
    val icons: List<String> = SymbolIcon.categoryChoices
    var categoryName by mutableStateOf(editing?.name ?: "")
    var iconName by mutableStateOf(editing?.icon ?: "folder")

    val isEditing: Boolean get() = editing != null

    private val trimmedName: String get() = categoryName.trim()

    val canSave: Boolean get() = trimmedName.isNotEmpty()

    fun save(): Boolean {
        if (!canSave) return false
        if (editing != null) {
            taskManager.updateCustomCategory(editing.copy(name = trimmedName, icon = iconName))
        } else {
            taskManager.addCustomCategory(trimmedName, iconName)
        }
        return true
    }
}
