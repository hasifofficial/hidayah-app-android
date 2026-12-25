package com.hasifofficial.hidayah.features.tracker.home

import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.core.models.Category
import com.hasifofficial.hidayah.core.models.TaskDetails
import com.hasifofficial.hidayah.core.tracker.TaskManager
import java.util.UUID

/** Today's tracker list state. Reads TaskManager's Compose state. */
class TrackerListViewModel(val taskManager: TaskManager) : ViewModel() {
    val tasks: List<TaskDetails> get() = taskManager.tasks

    val completedCount: Int get() = tasks.count { it.isCompleted }

    /** Categories that have tasks today, in tracker order, with their tasks. */
    val sections: List<Pair<Category, List<TaskDetails>>>
        get() = taskManager.allCategories()
            .map { it to taskManager.tasks(it) }
            .filter { it.second.isNotEmpty() }

    fun task(id: UUID): TaskDetails? = tasks.firstOrNull { it.id == id }

    fun refresh() = taskManager.refreshForCurrentDay()

    /**
     * Toggles [task]. Returns true when this completed the last open task, so the screen can
     * celebrate the perfect day.
     */
    fun toggle(task: TaskDetails): Boolean {
        val wasPerfect = tasks.isNotEmpty() && tasks.all { it.isCompleted }
        taskManager.toggleTaskCompletion(task)
        val isPerfect = tasks.isNotEmpty() && tasks.all { it.isCompleted }
        return !wasPerfect && isPerfect
    }

    fun move(category: Category, from: Int, to: Int) = taskManager.moveTask(category, from, to)

    fun delete(task: TaskDetails) = taskManager.deleteTask(task)
}
