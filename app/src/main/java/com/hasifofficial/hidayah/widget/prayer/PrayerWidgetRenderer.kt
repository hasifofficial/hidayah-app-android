package com.hasifofficial.hidayah.widget.prayer

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.models.prayer.PrayerDay
import com.hasifofficial.hidayah.core.models.prayer.PrayerMoment
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.prayer.PrayerNotificationScheduler
import com.hasifofficial.hidayah.core.prayer.PrayerTimeText
import com.hasifofficial.hidayah.shared.ui.components.illustration
import com.hasifofficial.hidayah.widget.shared.WidgetLayouts
import com.hasifofficial.hidayah.widget.shared.WidgetStyle
import java.time.Duration
import java.time.Instant

/**
 * Draws the Prayer Times widget with plain RemoteViews, like the Tracker widget (see
 * `TrackerWidgetRenderer` for why not Glance). Small sizes show the next prayer; wider ones add
 * the day's five. Main thread.
 */
object PrayerWidgetRenderer {
    /** From this width the five prayers fit. */
    private const val MEDIUM_MIN_WIDTH_DP = 240f

    private val columnIds = intArrayOf(
        R.id.prayer_column_0, R.id.prayer_column_1, R.id.prayer_column_2, R.id.prayer_column_3, R.id.prayer_column_4,
    )
    private val columnNameIds = intArrayOf(
        R.id.prayer_column_0_name, R.id.prayer_column_1_name, R.id.prayer_column_2_name, R.id.prayer_column_3_name,
        R.id.prayer_column_4_name,
    )
    private val columnSceneIds = intArrayOf(
        R.id.prayer_column_0_scene, R.id.prayer_column_1_scene, R.id.prayer_column_2_scene, R.id.prayer_column_3_scene,
        R.id.prayer_column_4_scene,
    )
    private val columnTimeIds = intArrayOf(
        R.id.prayer_column_0_time, R.id.prayer_column_1_time, R.id.prayer_column_2_time, R.id.prayer_column_3_time,
        R.id.prayer_column_4_time,
    )

    /** Redraws every Prayer Times widget from the app's schedule. */
    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PrayerWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        val schedule = WidgetStyle.container(context).prayerManager.sharedSchedule
        val now = Instant.now()
        ids.forEach { id ->
            val views = WidgetLayouts.forSizes(manager.getAppWidgetOptions(id)) { width, height ->
                layout(context, schedule, now, width, height, interactive = true)
            }
            manager.updateAppWidget(id, views)
        }
    }

    /**
     * The widget at one size, in dp.
     *
     * @param schedule null until prayer times are set up, or while the feature is off.
     * @param interactive false for previews, where tapping should do nothing.
     */
    fun layout(
        context: Context, schedule: PrayerSchedule?, now: Instant, widthDp: Float, heightDp: Float, interactive: Boolean,
    ): RemoteViews {
        val next = schedule?.next(now)
        val day = schedule?.day(now)
        val medium = widthDp >= MEDIUM_MIN_WIDTH_DP
        val views = when {
            next == null || (medium && day == null) -> empty(context, schedule)
            medium && day != null -> medium(context, schedule, next, day, now, heightDp)
            else -> small(context, schedule, next, now, heightDp)
        }
        if (interactive) views.setOnClickPendingIntent(android.R.id.background, openIntent(context))
        return views
    }

    private fun small(context: Context, schedule: PrayerSchedule, next: PrayerMoment, now: Instant, heightDp: Float): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_prayer_small)
        fillNext(context, views, schedule, next, now)
        views.setTextViewText(R.id.prayer_name, context.getString(next.prayer.nameRes))
        views.setTextViewText(R.id.prayer_time, PrayerTimeText.time(context, next.date, schedule.zone))
        views.setViewVisibility(R.id.prayer_place, visibleIf(heightDp >= 130f))
        return views
    }

    private fun medium(
        context: Context, schedule: PrayerSchedule, next: PrayerMoment, day: PrayerDay, now: Instant, heightDp: Float,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_prayer_medium)
        fillNext(context, views, schedule, next, now)
        val time = PrayerTimeText.time(context, next.date, schedule.zone)
        views.setTextViewText(R.id.prayer_name, "${context.getString(next.prayer.nameRes)} · $time")
        // Short widgets keep the times and leave out what there is no room for.
        views.setViewVisibility(R.id.prayer_place, visibleIf(heightDp >= 150f))
        Prayer.obligatory.forEachIndexed { index, prayer ->
            val date = day.time(prayer)
            val isNext = date == next.date
            views.setInt(columnIds[index], "setBackgroundResource", if (isNext) R.drawable.widget_prayer_cell_next else R.drawable.widget_prayer_cell)
            views.setTextViewText(columnNameIds[index], context.getString(prayer.nameRes))
            views.setImageViewResource(columnSceneIds[index], prayer.illustration)
            views.setViewVisibility(columnSceneIds[index], visibleIf(heightDp >= 138f))
            views.setTextViewText(columnTimeIds[index], PrayerTimeText.compactTime(context, date, schedule.zone))
        }
        return views
    }

    private fun fillNext(context: Context, views: RemoteViews, schedule: PrayerSchedule, next: PrayerMoment, now: Instant) {
        views.setInt(android.R.id.background, "setBackgroundResource", sky(next.prayer))
        views.setImageViewResource(R.id.prayer_scene, next.prayer.illustration)
        // Counts down by itself, so it needs no updates until the prayer begins.
        val base = SystemClock.elapsedRealtime() + Duration.between(now, next.date).toMillis()
        views.setChronometer(R.id.prayer_countdown, base, null, true)
        views.setChronometerCountDown(R.id.prayer_countdown, true)
        views.setTextViewText(R.id.prayer_place, schedule.locationName)
    }

    /** Before prayer times are set up, or once the saved days have run out. */
    private fun empty(context: Context, schedule: PrayerSchedule?): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_prayer_empty)
        val message = if (schedule == null) R.string.widget_prayer_empty else R.string.widget_prayer_stale
        views.setTextViewText(R.id.prayer_message, context.getString(message))
        return views
    }

    /** Only the five prayers can be next. */
    @DrawableRes
    private fun sky(prayer: Prayer): Int = when (prayer) {
        Prayer.FAJR -> R.drawable.widget_prayer_sky_fajr
        Prayer.ASR -> R.drawable.widget_prayer_sky_asr
        Prayer.MAGHRIB -> R.drawable.widget_prayer_sky_maghrib
        Prayer.ISHA -> R.drawable.widget_prayer_sky_isha
        Prayer.DHUHR, Prayer.SUNRISE, Prayer.ISRAK, Prayer.DHUHA -> R.drawable.widget_prayer_sky_dhuhr
    }

    private fun visibleIf(visible: Boolean) = if (visible) View.VISIBLE else View.GONE

    private fun openIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, WidgetStyle.deepLinkIntent(context, PrayerNotificationScheduler.DEEP_LINK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
