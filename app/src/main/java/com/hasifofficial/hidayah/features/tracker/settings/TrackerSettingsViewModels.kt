package com.hasifofficial.hidayah.features.tracker.settings

import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.core.models.CustomCategory
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayKey
import com.hasifofficial.hidayah.core.tracker.TaskManager
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Tracker Settings (iOS `TrackerSettingsView` state): the daily reset time. */
class TrackerSettingsViewModel(private val taskManager: TaskManager) : ViewModel() {
    val dayStartMinutes: Int get() = taskManager.dayStartMinutes

    val dayStartChoices: List<Int> = TrackerDayKey.dayStartChoices

    fun changeDayStart(minutes: Int) = taskManager.changeDayStartMinutes(minutes)

    /** "12:00 AM" or "00:00": a time of day in the user's 12/24-hour format. */
    fun timeLabel(minutes: Int, is24Hour: Boolean, locale: Locale = Locale.getDefault()): String =
        LocalTime.of(minutes / 60, minutes % 60)
            .format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale))
}

/** Manage Categories (iOS `ManageCategoryContentView` state): the custom categories. */
class ManageCategoryViewModel(val taskManager: TaskManager) : ViewModel() {
    val categories: List<CustomCategory> get() = taskManager.customCategories

    fun category(id: String): CustomCategory? = categories.firstOrNull { it.id.toString() == id }

    /** Deletes the category and every task in it. */
    fun delete(category: CustomCategory) = taskManager.deleteCustomCategory(category)
}
