package com.hasifofficial.hidayah.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.runComposition
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayKey
import com.hasifofficial.hidayah.widget.quicksurah.QuickSurahWidgetReceiver
import com.hasifofficial.hidayah.widget.tracker.TrackerWidget
import com.hasifofficial.hidayah.widget.tracker.TrackerWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Keeps home screen widgets current: redraws the Tracker widget after tracker data is saved,
 * and wakes it when a new tracker day starts, even if the app isn't running.
 */
class WidgetRefresher(
    private val context: Context,
    private val dayStartMinutes: () -> Int,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pendingTrackerUpdate: Job? = null

    /** Call after tracker data changes. Bursts of saves (e.g. a day rollover) redraw once. Main thread. */
    fun trackerChanged() {
        if (!hasWidgets(TrackerWidgetReceiver::class.java)) return
        pendingTrackerUpdate?.cancel()
        pendingTrackerUpdate = scope.launch {
            delay(300)
            redrawTracker()
            // The reset time may have changed too.
            scheduleTrackerDayStart()
        }
    }

    /**
     * Draws every Tracker widget now and hands the result straight to the launcher.
     *
     * Glance's own `update()` redraws through a background job (WorkManager). On some phones,
     * notably Samsung foldables after folding or unfolding, that job stopped running until the
     * phone restarted, so ticks were saved but the widget never changed. Drawing here doesn't
     * depend on it. Safe to call from a broadcast, as long as it is awaited there.
     */
    @OptIn(ExperimentalGlanceApi::class)
    suspend fun redrawTracker() {
        val manager = AppWidgetManager.getInstance(context)
        val glanceManager = GlanceAppWidgetManager(context)
        val widget = TrackerWidget()
        manager.getAppWidgetIds(ComponentName(context, TrackerWidgetReceiver::class.java)).forEach { id ->
            runCatching {
                val views = widget.runComposition(context, glanceManager.getGlanceIdBy(id), manager.getAppWidgetOptions(id)).first()
                manager.updateAppWidget(id, views)
            }.onFailure { Log.w("WidgetRefresher", "Could not redraw Tracker widget $id", it) }
        }
    }

    /**
     * Asks for a Tracker widget update within 10 minutes after the next tracker day starts
     * (the narrowest window Android allows without the exact-alarm permission). Not a wake-up
     * alarm: the widget only needs to be right by the time someone looks at the screen.
     */
    fun scheduleTrackerDayStart() {
        val next = TrackerDayKey.nextDayStart(LocalDateTime.now(), dayStartMinutes())
        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        context.getSystemService(AlarmManager::class.java)?.setWindow(AlarmManager.RTC, at, 10 * 60 * 1000L, dayStartIntent())
    }

    private fun dayStartIntent(): PendingIntent {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, TrackerWidgetReceiver::class.java))
        val intent = Intent(context, TrackerWidgetReceiver::class.java)
            .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /**
     * Publishes the widget picker previews (Android 15+) for any widget that has none, e.g. on
     * first launch or after an update cleared them. The system rate-limits publishing, so one
     * that fails is retried on a later launch.
     */
    fun publishPreviewsIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        scope.launch {
            val manager = AppWidgetManager.getInstance(context)
            val glanceManager = GlanceAppWidgetManager(context)
            val published = manager.getInstalledProvidersForPackage(context.packageName, null)
                .filter { it.generatedPreviewCategories and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }
                .map { it.provider.className }
                .toSet()
            listOf(TrackerWidgetReceiver::class, QuickSurahWidgetReceiver::class)
                .filter { it.java.name !in published }
                .forEach { receiver ->
                    runCatching { glanceManager.setWidgetPreviews(receiver) }
                        .onSuccess { result ->
                            if (result != GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS) {
                                Log.i("WidgetRefresher", "${receiver.simpleName} preview not published yet (result $result)")
                            }
                        }
                        .onFailure { Log.w("WidgetRefresher", "Could not publish the ${receiver.simpleName} preview", it) }
                }
        }
    }

    private fun hasWidgets(receiver: Class<*>): Boolean =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, receiver)).isNotEmpty()
}
