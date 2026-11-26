package com.hasifofficial.hidayah.widget.tracker

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.hasifofficial.hidayah.widget.shared.WidgetStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/** Ticks off a task tapped in the Tracker widget, through the same TaskManager the app uses. */
class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val taskId = parameters[TaskId]?.let { runCatching { UUID.fromString(it) }.getOrNull() } ?: return
        val container = WidgetStyle.container(context)
        withContext(Dispatchers.Main) {
            // If storage failed to open, the tick would only live in memory and vanish later.
            if (!container.store.isPersistent) return@withContext
            val taskManager = container.taskManager
            val dayKey = taskManager.activeDayKey ?: return@withContext
            // Mark complete rather than toggle: the widget only lists tasks still to do, so a
            // double tap must not undo the first one. A tap from before the day reset is ignored.
            taskManager.setTaskCompletion(taskId, isCompleted = true, dayKey = dayKey)
        }
        // Redraw before returning: once this tap's broadcast ends, Android may freeze the app,
        // so a redraw left for later (or queued as a background job) might never happen.
        container.widgetRefresher.redrawTracker()
    }

    companion object {
        val TaskId = ActionParameters.Key<String>("taskId")
    }
}
