package com.hasifofficial.hidayah.widget.tracker

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.hasifofficial.hidayah.widget.shared.WidgetStyle
import java.util.UUID

/**
 * The Istiqamah Tracker widget's provider. Small sizes show today's progress ring; wider sizes
 * add the tasks still to do, and tapping one ticks it off. Tapping elsewhere opens the Tracker.
 *
 * Broadcasts arrive on the main thread, where `TaskManager` lives, so a tick is saved and the
 * widget redrawn before this returns: nothing is left to a background job that might not run.
 * The class name is kept from the Glance version so widgets already on home screens keep working.
 */
class TrackerWidgetReceiver : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_COMPLETE_TASK) {
            completeTask(context, intent.getStringExtra(EXTRA_TASK_ID))
            return
        }
        super.onReceive(context, intent)
    }

    /** Placed, restored, the periodic update, and the day-start alarm. */
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val container = WidgetStyle.container(context)
        // The app only moves to a new tracker day when something asks, so ask before drawing.
        container.taskManager.refreshForCurrentDay()
        TrackerWidgetRenderer.updateAll(context)
        container.widgetRefresher.scheduleTrackerDayStart()
    }

    /** Resized, or the launcher changed layout (folding, unfolding, rotating). */
    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        TrackerWidgetRenderer.updateAll(context)
    }

    private fun completeTask(context: Context, id: String?) {
        val taskId = id?.let { runCatching { UUID.fromString(it) }.getOrNull() } ?: return
        val container = WidgetStyle.container(context)
        // If storage failed to open, the tick would only live in memory and vanish later.
        if (container.store.isPersistent) {
            val taskManager = container.taskManager
            val dayKey = taskManager.activeDayKey
            // Mark complete rather than toggle: the widget only lists tasks still to do, so a
            // double tap must not undo the first one. A tap from before the day reset is ignored.
            if (dayKey != null) taskManager.setTaskCompletion(taskId, isCompleted = true, dayKey = dayKey)
        }
        TrackerWidgetRenderer.updateAll(context)
    }

    companion object {
        const val ACTION_COMPLETE_TASK = "com.hasifofficial.hidayah.widget.tracker.COMPLETE_TASK"
        const val EXTRA_TASK_ID = "taskId"
    }
}
