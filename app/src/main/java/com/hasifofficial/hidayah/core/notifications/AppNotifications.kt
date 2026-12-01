package com.hasifofficial.hidayah.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hasifofficial.hidayah.MainActivity
import com.hasifofficial.hidayah.R
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** A repeating local notification: daily at a time, or weekly on a day at a time. */
data class RepeatingNotification(
    val identifier: String,
    val title: String,
    val body: String,
    val url: String?,
    val hour: Int,
    val minute: Int,
    /** Null repeats daily. */
    val dayOfWeek: DayOfWeek? = null,
) {
    fun nextTrigger(now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
        var next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (dayOfWeek != null) {
            next = next.with(TemporalAdjusters.nextOrSame(dayOfWeek))
            if (!next.isAfter(now)) next = next.plusWeeks(1)
        } else if (!next.isAfter(now)) {
            next = next.plusDays(1)
        }
        return next
    }
}

/** Abstraction over local notifications. */
interface NotificationScheduling {
    fun schedule(notification: RepeatingNotification)
    fun showNow(identifier: String, title: String, body: String, url: String?)
    fun cancel(identifier: String)
    fun cancelShown(prefix: String)
}

class AndroidNotificationScheduler(private val context: Context) : NotificationScheduling {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    init {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_reminders),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun schedule(notification: RepeatingNotification) {
        val trigger = notification.nextTrigger().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Inexact is fine for reminders and needs no exact-alarm permission.
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, alarmIntent(notification))
    }

    override fun cancel(identifier: String) {
        val intent = Intent(context, NotificationReceiver::class.java).setAction(identifier)
        PendingIntent.getBroadcast(context, identifier.hashCode(), intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            ?.let { alarmManager.cancel(it); it.cancel() }
    }

    override fun cancelShown(prefix: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.activeNotifications.filter { it.tag?.startsWith(prefix) == true }.forEach { manager.cancel(it.tag, it.id) }
    }

    override fun showNow(identifier: String, title: String, body: String, url: String?) {
        post(context, identifier, title, body, url)
    }

    private fun alarmIntent(n: RepeatingNotification): PendingIntent {
        val intent = Intent(context, NotificationReceiver::class.java)
            .setAction(n.identifier)
            .putExtra(EXTRA_TITLE, n.title)
            .putExtra(EXTRA_BODY, n.body)
            .putExtra(EXTRA_URL, n.url)
            .putExtra(EXTRA_HOUR, n.hour)
            .putExtra(EXTRA_MINUTE, n.minute)
            .putExtra(EXTRA_DAY_OF_WEEK, n.dayOfWeek?.value ?: 0)
        return PendingIntent.getBroadcast(
            context,
            n.identifier.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_ID = "reminders"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_URL = "url"
        const val EXTRA_HOUR = "hour"
        const val EXTRA_MINUTE = "minute"
        const val EXTRA_DAY_OF_WEEK = "dayOfWeek"

        fun post(
            context: Context,
            identifier: String,
            title: String,
            body: String,
            url: String?,
            channelId: String = CHANNEL_ID,
        ) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return

            val open = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                url?.let { data = Uri.parse(it) }
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context, identifier.hashCode(), open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(identifier, 0, notification)
        }
    }
}

/** Posts a scheduled notification and schedules its next occurrence. */
class NotificationReceiver : BroadcastReceiver() {
    private val resyncActions = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        // Exact alarms were just allowed, so the next azan can have one.
        AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in resyncActions) {
            (context.applicationContext as? NotificationResync)?.resyncNotifications()
            return
        }
        val identifier = intent.action ?: return
        val title = intent.getStringExtra(AndroidNotificationScheduler.EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(AndroidNotificationScheduler.EXTRA_BODY) ?: return
        val url = intent.getStringExtra(AndroidNotificationScheduler.EXTRA_URL)
        AndroidNotificationScheduler.post(context, identifier, title, body, url)

        val day = intent.getIntExtra(AndroidNotificationScheduler.EXTRA_DAY_OF_WEEK, 0)
        AndroidNotificationScheduler(context).schedule(
            RepeatingNotification(
                identifier, title, body, url,
                intent.getIntExtra(AndroidNotificationScheduler.EXTRA_HOUR, 9),
                intent.getIntExtra(AndroidNotificationScheduler.EXTRA_MINUTE, 0),
                if (day in 1..7) DayOfWeek.of(day) else null,
            ),
        )
    }
}

/** Implemented by the Application so the receivers can restore schedules and post prayer notifications. */
interface NotificationResync {
    fun resyncNotifications()

    /** The prayer alarm went off. */
    fun prayerNotificationsDue()
}
