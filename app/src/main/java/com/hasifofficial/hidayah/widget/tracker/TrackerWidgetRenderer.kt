package com.hasifofficial.hidayah.widget.tracker

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.widget.shared.WidgetStyle

/**
 * Draws the Istiqamah Tracker widget with plain RemoteViews and hands it to the launcher.
 *
 * This is the widget's only drawing path. It used to be a Glance widget, but Glance redraws
 * through a background job that stopped running on a Samsung foldable after unfolding, and
 * mixing a second, direct drawing path with Glance's own made Samsung's launcher show the widget
 * twice. Drawing here is synchronous, on the main thread (it reads `TaskManager`).
 */
object TrackerWidgetRenderer {
    const val DEEP_LINK = "hidayahapp://inAppDeeplink/tracker"

    /** From this width the task list fits beside the ring. */
    private const val MEDIUM_MIN_WIDTH_DP = 240f
    private const val ROW_HEIGHT_DP = 22f
    /** Glance allowed ten rows; the layout has ten. */
    private const val MAX_ROWS = 10

    private val rowIds = intArrayOf(
        R.id.tracker_row_0, R.id.tracker_row_1, R.id.tracker_row_2, R.id.tracker_row_3, R.id.tracker_row_4,
        R.id.tracker_row_5, R.id.tracker_row_6, R.id.tracker_row_7, R.id.tracker_row_8, R.id.tracker_row_9,
    )
    private val rowTextIds = intArrayOf(
        R.id.tracker_row_0_text, R.id.tracker_row_1_text, R.id.tracker_row_2_text, R.id.tracker_row_3_text,
        R.id.tracker_row_4_text, R.id.tracker_row_5_text, R.id.tracker_row_6_text, R.id.tracker_row_7_text,
        R.id.tracker_row_8_text, R.id.tracker_row_9_text,
    )

    /** Redraws every Tracker widget from today's tracker. Main thread. */
    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, TrackerWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        val state = TrackerWidgetState.from(WidgetStyle.container(context).taskManager)
        ids.forEach { id -> manager.updateAppWidget(id, build(context, state, manager.getAppWidgetOptions(id))) }
    }

    /**
     * The widget for every size the launcher reports in [options]: one layout per size on
     * Android 12+, or a portrait and a landscape layout before that.
     */
    fun build(context: Context, state: TrackerWidgetState, options: Bundle): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                ?.distinct()
                ?.take(16) // RemoteViews takes at most 16 sizes.
            if (!sizes.isNullOrEmpty()) {
                return RemoteViews(sizes.associateWith { layout(context, state, it.width, it.height, interactive = true) })
            }
        }
        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat()
        val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).toFloat()
        val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).toFloat()
        val maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat()
        if (minWidth <= 0f || minHeight <= 0f) return layout(context, state, 160f, 160f, interactive = true)
        val portrait = layout(context, state, minWidth, maxHeight, interactive = true)
        val landscape = layout(context, state, maxWidth, minHeight, interactive = true)
        return RemoteViews(landscape, portrait)
    }

    /**
     * The widget at one size, in dp.
     * @param interactive false for previews, where tapping should do nothing.
     */
    fun layout(context: Context, state: TrackerWidgetState, widthDp: Float, heightDp: Float, interactive: Boolean): RemoteViews {
        val medium = widthDp >= MEDIUM_MIN_WIDTH_DP
        val views = RemoteViews(context.packageName, if (medium) R.layout.widget_tracker_medium else R.layout.widget_tracker_small)
        if (medium) fillMedium(context, views, state, heightDp, interactive) else fillSmall(context, views, state, widthDp, heightDp)
        if (interactive) views.setOnClickPendingIntent(android.R.id.background, openTrackerIntent(context))
        return views
    }

    private fun fillSmall(context: Context, views: RemoteViews, state: TrackerWidgetState, widthDp: Float, heightDp: Float) {
        val showsLogo = heightDp >= 130f
        val ring = minOf(widthDp - 28f, heightDp - 28f - if (showsLogo) 38f else 0f).coerceIn(56f, 112f)
        views.setViewVisibility(R.id.tracker_logo, if (showsLogo) View.VISIBLE else View.GONE)
        setRing(context, views, state, ring, detail = context.getString(R.string.widget_tasks_count_format, state.completedTasks, state.totalTasks))
    }

    private fun fillMedium(context: Context, views: RemoteViews, state: TrackerWidgetState, heightDp: Float, interactive: Boolean) {
        val ring = (heightDp - 28f - 35f).coerceIn(56f, 90f)
        val counts = "${state.completedTasks}/${state.totalTasks}"
        setRing(context, views, state, ring, detail = counts)
        views.setTextViewText(R.id.tracker_count, counts)

        val tasks = state.upcomingTasks
        if (tasks.isEmpty()) {
            views.setViewVisibility(R.id.tracker_rows, View.GONE)
            views.setViewVisibility(R.id.tracker_done, View.VISIBLE)
            val hasTasks = state.totalTasks > 0
            views.setImageViewResource(R.id.tracker_done_icon, if (hasTasks) R.drawable.widget_complete else R.drawable.widget_add_tasks)
            views.setTextViewText(R.id.tracker_done_title, context.getString(if (hasTasks) R.string.widget_complete_title else R.string.widget_no_tasks_title))
            views.setTextViewText(R.id.tracker_done_detail, if (hasTasks) completionMessage(context) else context.getString(R.string.widget_add_tasks_hint))
            return
        }

        // As many rows as fit under the header (14dp padding top and bottom, ~18dp title, 6dp gap).
        val rows = ((heightDp - 28f - 18f - 6f) / ROW_HEIGHT_DP).toInt().coerceIn(1, MAX_ROWS)
        // When they don't all fit, the last row says how many are left instead.
        val shown = if (tasks.size > rows) (rows - 1).coerceAtLeast(1) else tasks.size
        rowIds.forEachIndexed { index, rowId ->
            val task = tasks.getOrNull(index)?.takeIf { index < shown }
            if (task == null) {
                views.setViewVisibility(rowId, View.GONE)
                return@forEachIndexed
            }
            views.setViewVisibility(rowId, View.VISIBLE)
            views.setTextViewText(rowTextIds[index], task.name)
            if (interactive) {
                views.setOnClickPendingIntent(rowId, completeTaskIntent(context, task.id))
                views.setContentDescription(rowId, context.getString(R.string.widget_toggle_task_accessibility, task.name))
            }
        }
        val remaining = tasks.size - shown
        views.setViewVisibility(R.id.tracker_more, if (remaining > 0) View.VISIBLE else View.GONE)
        if (remaining > 0) views.setTextViewText(R.id.tracker_more, context.getString(R.string.widget_remaining_format, remaining))
    }

    private fun setRing(context: Context, views: RemoteViews, state: TrackerWidgetState, sizeDp: Float, detail: String) {
        val size = sizeDp.toInt()
        views.setImageViewBitmap(R.id.tracker_ring, WidgetStyle.progressRing(context, state.progress, size))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setViewLayoutWidth(R.id.tracker_ring_box, size.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(R.id.tracker_ring_box, size.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
        }
        views.setTextViewText(R.id.tracker_percent, "${state.percent}%")
        views.setTextViewTextSize(R.id.tracker_percent, TypedValue.COMPLEX_UNIT_SP, if (size >= 80) 20f else 16f)
        views.setTextViewText(R.id.tracker_detail, detail)
    }

    /** One of five encouraging lines, changing every 15 minutes. */
    private fun completionMessage(context: Context): String {
        val messages = listOf(
            R.string.widget_completion_1, R.string.widget_completion_2, R.string.widget_completion_3,
            R.string.widget_completion_4, R.string.widget_completion_5,
        )
        val seed = (System.currentTimeMillis() / (15 * 60 * 1000)).toInt()
        return context.getString(messages[Math.floorMod(seed, messages.size)])
    }

    private fun openTrackerIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, WidgetStyle.deepLinkIntent(context, DEEP_LINK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Marks [taskId] complete. The data URI keeps each task's intent distinct. */
    private fun completeTaskIntent(context: Context, taskId: String): PendingIntent {
        val intent = Intent(context, TrackerWidgetReceiver::class.java)
            .setAction(TrackerWidgetReceiver.ACTION_COMPLETE_TASK)
            .setData(Uri.parse("hidayahapp-widget://tracker/task/$taskId"))
            .putExtra(TrackerWidgetReceiver.EXTRA_TASK_ID, taskId)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
