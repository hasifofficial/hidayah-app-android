package com.hasifofficial.hidayah.features.tracker.levels

import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.core.models.tracker.TrackerLevel
import com.hasifofficial.hidayah.core.models.tracker.TrackerLevelCatalog
import com.hasifofficial.hidayah.core.models.tracker.TrackerStats
import com.hasifofficial.hidayah.core.tracker.TaskManager

/** The Levels screen (iOS `TrackerLevelsViewModel`). */
class TrackerLevelsViewModel(private val taskManager: TaskManager) : ViewModel() {
    val stats: TrackerStats get() = taskManager.stats

    val levels: List<TrackerLevel> = TrackerLevelCatalog.levels
}
