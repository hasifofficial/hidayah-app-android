package com.hasifofficial.hidayah.features.settings.widgetguide

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.tracker.TaskManager
import com.hasifofficial.hidayah.widget.quicksurah.QuickSurahWidgetReceiver
import com.hasifofficial.hidayah.widget.tracker.TrackerWidgetReceiver
import com.hasifofficial.hidayah.widget.tracker.TrackerWidgetState

enum class WidgetGuideKind(
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    val receiver: Class<*>,
) {
    TRACKER(R.string.widget_guide_tracker_title, R.string.widget_guide_tracker_body, TrackerWidgetReceiver::class.java),
    QUICK_SURAHS(R.string.widget_guide_quick_title, R.string.widget_guide_quick_body, QuickSurahWidgetReceiver::class.java),
}

/** The Widget Guide: which widget is being shown, and the data its live preview draws. */
class WidgetGuideViewModel(private val taskManager: TaskManager) : ViewModel() {
    var selected by mutableStateOf(WidgetGuideKind.TRACKER)
        private set

    /** Today's tracker, so the Tracker preview shows the user's own progress. */
    val trackerState: TrackerWidgetState get() = TrackerWidgetState.from(taskManager)

    fun select(kind: WidgetGuideKind) {
        selected = kind
    }
}
