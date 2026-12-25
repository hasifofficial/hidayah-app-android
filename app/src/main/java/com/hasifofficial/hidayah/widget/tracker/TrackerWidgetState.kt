package com.hasifofficial.hidayah.widget.tracker

import com.hasifofficial.hidayah.core.tracker.TaskManager

/** What the Tracker widget shows: today's counts and the tasks still to do. */
data class TrackerWidgetState(
    val completedTasks: Int,
    val totalTasks: Int,
    val upcomingTasks: List<UpcomingTask>,
) {
    data class UpcomingTask(val id: String, val name: String)

    val progress: Float get() = if (totalTasks > 0) completedTasks.toFloat() / totalTasks else 0f
    val percent: Int get() = (progress.coerceIn(0f, 1f) * 100).toInt()
    val allComplete: Boolean get() = totalTasks > 0 && completedTasks >= totalTasks

    companion object {
        /** Reads the tracker. Reading Compose state, so a running widget session follows changes. */
        fun from(taskManager: TaskManager): TrackerWidgetState {
            val tasks = taskManager.orderedTasks
            return TrackerWidgetState(
                completedTasks = tasks.count { it.isCompleted },
                totalTasks = tasks.size,
                upcomingTasks = tasks.filter { !it.isCompleted }.map { UpcomingTask(it.id.toString(), it.name) },
            )
        }

        /** Shown in the widget picker. */
        val sample = TrackerWidgetState(
            completedTasks = 15,
            totalTasks = 23,
            upcomingTasks = listOf(
                "Dawn Alms (Sodaqah)", "Solawat 10x", "Recitation of Ayatul Qursi 1x",
                "Do'a to parents", "Qabliah Fajr",
            ).mapIndexed { index, name -> UpcomingTask("sample-$index", name) },
        )
    }
}
