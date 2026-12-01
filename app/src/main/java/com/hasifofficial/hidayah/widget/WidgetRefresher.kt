package com.hasifofficial.hidayah.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayKey
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.prayer.PrayerNotificationScheduler
import com.hasifofficial.hidayah.widget.prayer.PrayerWidgetReceiver
import com.hasifofficial.hidayah.widget.prayer.PrayerWidgetRenderer
import com.hasifofficial.hidayah.widget.quicksurah.QuickSurahWidgetReceiver
import com.hasifofficial.hidayah.widget.tracker.TrackerWidgetReceiver
import com.hasifofficial.hidayah.widget.tracker.TrackerWidgetRenderer
import com.hasifofficial.hidayah.widget.tracker.TrackerWidgetState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Keeps home screen widgets current: redraws the Tracker widget after tracker data is saved and the
 * Prayer Times widget after its times change, and wakes them when a new tracker day starts or a
 * prayer begins, even if the app isn't running.
 */
class WidgetRefresher(
    private val context: Context,
    private val dayStartMinutes: () -> Int,
    private val prayerSchedule: () -> PrayerSchedule?,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val redrawTracker = Runnable {
        TrackerWidgetRenderer.updateAll(context)
        // The reset time may have changed too.
        scheduleTrackerDayStart()
    }

    /**
     * Call after tracker data changes. Bursts of saves (e.g. a day rollover) redraw once.
     * Main thread; the redraw runs there too, because it reads `TaskManager`.
     */
    fun trackerChanged() {
        if (!hasWidgets(TrackerWidgetReceiver::class.java)) return
        mainHandler.removeCallbacks(redrawTracker)
        mainHandler.postDelayed(redrawTracker, 300)
    }

    /**
     * Asks for a Tracker widget update within 10 minutes after the next tracker day starts
     * (the narrowest window Android allows without the exact-alarm permission). Not a wake-up
     * alarm: the widget only needs to be right by the time someone looks at the screen.
     */
    fun scheduleTrackerDayStart() {
        val next = TrackerDayKey.nextDayStart(LocalDateTime.now(), dayStartMinutes())
        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        context.getSystemService(AlarmManager::class.java)?.setWindow(AlarmManager.RTC, at, 10 * 60 * 1000L, updateIntent(TrackerWidgetReceiver::class.java))
    }

    private val redrawPrayer = Runnable {
        PrayerWidgetRenderer.updateAll(context)
        schedulePrayerChange()
    }

    /** Call after the shared prayer schedule may have changed, or a prayer began. Main thread. */
    fun prayerChanged() {
        if (!hasWidgets(PrayerWidgetReceiver::class.java)) return
        mainHandler.removeCallbacks(redrawPrayer)
        mainHandler.postDelayed(redrawPrayer, 300)
    }

    /**
     * Asks for a Prayer Times widget update when the next prayer begins or a new day starts; within
     * 10 minutes after it, without the exact-alarm permission. Not a wake-up alarm, like
     * [scheduleTrackerDayStart].
     */
    fun schedulePrayerChange() {
        val at = prayerSchedule()?.nextChange(Instant.now())?.toEpochMilli() ?: return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = updateIntent(PrayerWidgetReceiver::class.java)
        try {
            if (PrayerNotificationScheduler.canScheduleExact(context)) {
                alarmManager.setExact(AlarmManager.RTC, at, intent)
                return
            }
        } catch (_: SecurityException) {
            // Access was taken away in between.
        }
        alarmManager.setWindow(AlarmManager.RTC, at, 10 * 60 * 1000L, intent)
    }

    private fun updateIntent(receiver: Class<*>): PendingIntent {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, receiver))
        val intent = Intent(context, receiver)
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
            if (TrackerWidgetReceiver::class.java.name !in published) {
                // Drawn at the size the picker shows for a 2x2 widget, from sample data.
                val preview = TrackerWidgetRenderer.layout(context, TrackerWidgetState.sample, 160f, 160f, interactive = false)
                runCatching {
                    val provider = ComponentName(context, TrackerWidgetReceiver::class.java)
                    if (!manager.setWidgetPreview(provider, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN, preview)) {
                        Log.i("WidgetRefresher", "Tracker preview not published yet (rate limited)")
                    }
                }.onFailure { Log.w("WidgetRefresher", "Could not publish the Tracker preview", it) }
            }
            if (PrayerWidgetReceiver::class.java.name !in published) {
                val now = Instant.now()
                val preview = PrayerWidgetRenderer.layout(context, PrayerSchedule.sample(now), now, 160f, 160f, interactive = false)
                runCatching {
                    val provider = ComponentName(context, PrayerWidgetReceiver::class.java)
                    if (!manager.setWidgetPreview(provider, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN, preview)) {
                        Log.i("WidgetRefresher", "Prayer Times preview not published yet (rate limited)")
                    }
                }.onFailure { Log.w("WidgetRefresher", "Could not publish the Prayer Times preview", it) }
            }
            if (QuickSurahWidgetReceiver::class.java.name !in published) {
                runCatching { glanceManager.setWidgetPreviews(QuickSurahWidgetReceiver::class) }
                    .onSuccess { result ->
                        if (result != GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS) {
                            Log.i("WidgetRefresher", "QuickSurahWidgetReceiver preview not published yet (result $result)")
                        }
                    }
                    .onFailure { Log.w("WidgetRefresher", "Could not publish the Quick Surahs preview", it) }
            }
        }
    }

    private fun hasWidgets(receiver: Class<*>): Boolean =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, receiver)).isNotEmpty()
}
