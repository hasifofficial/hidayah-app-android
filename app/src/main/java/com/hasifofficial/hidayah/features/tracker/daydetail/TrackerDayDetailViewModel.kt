package com.hasifofficial.hidayah.features.tracker.daydetail

import android.content.res.Resources
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.core.models.DefaultCategory
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayKey
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayRecord
import com.hasifofficial.hidayah.core.models.tracker.TrackerTaskSnapshot
import com.hasifofficial.hidayah.core.tracker.TaskManager
import com.hasifofficial.hidayah.features.tracker.components.TrackerDateText
import java.time.LocalDate

/** One category's tasks on a saved day. */
data class TrackerDayGroup(val categoryID: String, val tasks: List<TrackerTaskSnapshot>) {
    val completed: Int get() = tasks.count { it.isCompleted }
    val progress: Double get() = if (tasks.isEmpty()) 0.0 else completed.toDouble() / tasks.size
    val icon: String get() = tasks.firstOrNull()?.categoryIcon ?: "folder"
}

/** A saved day's progress (iOS `TrackerDayDetailViewModel`). */
class TrackerDayDetailViewModel(private val taskManager: TaskManager, val dayKey: String) : ViewModel() {
    val record: TrackerDayRecord? get() = taskManager.record(dayKey)

    private val date: LocalDate? = TrackerDayKey.date(dayKey)

    val gregorianDateText: String get() = date?.let { TrackerDateText.gregorian(it) } ?: dayKey

    val islamicDateText: String get() = date?.let { TrackerDateText.islamic(it) } ?: ""

    /**
     * Default category names are looked up when shown rather than taken from the snapshot,
     * which holds the untranslated name. Custom categories keep the name they had that day.
     */
    fun categoryName(group: TrackerDayGroup, resources: Resources): String =
        DefaultCategory.fromCategoryId(group.categoryID)?.let { resources.getString(it.displayNameRes) }
            ?: group.tasks.firstOrNull()?.categoryName.orEmpty()

    /** Tasks grouped by category, in the tracker's category order; unknown ones last by name. */
    val groupedTasks: List<TrackerDayGroup>
        get() {
            val record = record ?: return emptyList()
            val order = taskManager.allCategories().withIndex().associate { it.value.id to it.index }
            return record.tasks.groupBy { it.categoryID }
                .map { (id, tasks) -> TrackerDayGroup(id, tasks) }
                .sortedWith(
                    compareBy<TrackerDayGroup> { order[it.categoryID] ?: Int.MAX_VALUE }
                        .thenBy { it.tasks.firstOrNull()?.categoryName.orEmpty() },
                )
        }
}
