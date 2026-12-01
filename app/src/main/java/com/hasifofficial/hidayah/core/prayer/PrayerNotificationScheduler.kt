package com.hasifofficial.hidayah.core.prayer

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.NotificationIdentifier
import com.hasifofficial.hidayah.core.models.prayer.AzanSound
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.models.prayer.PrayerDay
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.models.prayer.PrayerSettings
import com.hasifofficial.hidayah.core.notifications.AndroidNotificationScheduler
import com.hasifofficial.hidayah.core.notifications.NotificationResync
import com.hasifofficial.hidayah.core.persistence.Storage
import java.time.Duration
import java.time.Instant

/**
 * Posts the azan notifications. Alarms are only ever set for the next one; when one goes off,
 * what is due is posted from the latest schedule and settings, and the next alarm is set. So there
 * is nothing to cancel when the times or settings change.
 *
 * When the alarm is set for is remembered in [storage]. So if something else runs the app between
 * then and a late alarm, the notification is posted at that point rather than lost, and only once.
 *
 * The alarm is exact when the user allows it ("Alarms & reminders", which Android 14+ turns off by
 * default). Otherwise there are two: one within 10 minutes, the narrowest window Android allows,
 * which waits while the phone is idle, and one that fires while idle but may come much later.
 */
class PrayerNotificationScheduler(private val context: Context, private val storage: Storage) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** One notification to come. [date] is when it shows; the prayer itself may begin later. */
    private class Planned(val date: Instant, val day: PrayerDay, val prayer: Prayer, val isReminder: Boolean)

    /** Posts what is due, then sets the alarm for the next notification, or clears it when there is none. */
    fun sync(schedule: PrayerSchedule?, settings: PrayerSettings, now: Instant) {
        val planned = planned(schedule, settings)
        storage.getString(Storage.Key.prayerNextAlarm)?.toLongOrNull()?.let(Instant::ofEpochMilli)?.let { due ->
            if (schedule != null && due <= now) postDue(planned, schedule, settings, due, now)
        }

        val intent = alarmIntent()
        val idleIntent = alarmIntent(IDLE_REQUEST)
        // Left over when exact alarms have since been allowed.
        alarmManager.cancel(idleIntent)
        val next = planned.firstOrNull { it.date > now }
        if (next == null) {
            storage.delete(Storage.Key.prayerNextAlarm)
            alarmManager.cancel(intent)
            return
        }
        val at = next.date.toEpochMilli()
        storage.putString(Storage.Key.prayerNextAlarm, at.toString())
        try {
            if (canScheduleExact(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
                return
            }
        } catch (_: SecurityException) {
            // Access was taken away in between.
        }
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW.toMillis(), intent)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, idleIntent)
    }

    /** Posts what became due from [due], when the alarm was set for, until [now]. */
    private fun postDue(planned: List<Planned>, schedule: PrayerSchedule, settings: PrayerSettings, due: Instant, now: Instant) {
        // A phone that was off or asleep for long would otherwise call prayers that have passed.
        val from = maxOf(due, now.minus(MAXIMUM_LATENESS))
        for (item in planned.filter { it.date in from..now }) {
            // An early reminder is pointless once its prayer has begun.
            if (item.isReminder && item.day.time(item.prayer) <= now) continue
            post(item, schedule, settings)
        }
    }

    private fun planned(schedule: PrayerSchedule?, settings: PrayerSettings): List<Planned> {
        if (schedule == null || !settings.notificationsEnabled) return emptyList()
        return schedule.days.flatMap { day ->
            Prayer.entries.filter(settings::notifies).flatMap { prayer ->
                val time = day.time(prayer)
                listOfNotNull(
                    Planned(time, day, prayer, isReminder = false),
                    if (prayer.isObligatory && settings.reminderMinutes > 0) {
                        Planned(time.minusSeconds(settings.reminderMinutes * 60L), day, prayer, isReminder = true)
                    } else {
                        null
                    },
                )
            }
        }.sortedBy { it.date }
    }

    private fun post(item: Planned, schedule: PrayerSchedule, settings: PrayerSettings) {
        val prayer = item.prayer
        val time = PrayerTimeText.time(context, item.day.time(prayer), schedule.zone)
        val tone = settings.messageTone
        // The azan is only called for the obligatory prayers. Its early reminder is always the usual sound.
        val sound = when {
            item.isReminder -> AzanSound.SYSTEM
            settings.azanSound.isRecording && !prayer.isObligatory -> AzanSound.SYSTEM
            else -> settings.azanSound
        }
        AndroidNotificationScheduler.post(
            context = context,
            // The prayer replaces its early reminder, if that is still showing.
            identifier = "${NotificationIdentifier.PRAYER_PREFIX}${item.day.dayKey}-${prayer.name.lowercase()}",
            title = "${context.getString(prayer.nameRes)} · $time",
            body = if (item.isReminder) {
                tone.reminder(context, prayer, settings.reminderMinutes)
            } else {
                tone.message(context, prayer, schedule.placeName)
            },
            url = DEEP_LINK,
            channelId = channel(sound, prayer),
        )
    }

    /**
     * The channel that plays [sound], created when first needed. Android takes a notification's
     * sound from its channel, so each one has its own.
     */
    private fun channel(sound: AzanSound, prayer: Prayer): String {
        val recording = sound.recording(prayer)
        val ownFajr = prayer == Prayer.FAJR && sound.hasFajrRecording
        val id: String
        val name: String
        when {
            sound == AzanSound.SILENT -> {
                id = "prayer_silent"
                name = context.getString(R.string.notification_channel_prayer_silent)
            }
            recording != null -> {
                id = "prayer_azan_${sound.key}" + if (ownFajr) "_fajr" else ""
                val title = context.getString(sound.titleRes) + if (ownFajr) ", " + context.getString(R.string.prayer_name_fajr) else ""
                name = context.getString(R.string.notification_channel_prayer_azan_format, title)
            }
            else -> {
                id = "prayer"
                name = context.getString(R.string.notification_channel_prayer)
            }
        }
        val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH)
        if (sound == AzanSound.SILENT) {
            channel.setSound(null, null)
            channel.enableVibration(false)
        } else if (recording != null) {
            // By name: the channel keeps the URI, and resource ids change between builds.
            val file = context.resources.getResourceEntryName(recording)
            val uri = Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/raw/$file")
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            channel.setSound(uri, attributes)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        return id
    }

    private fun alarmIntent(request: Int = 0): PendingIntent = PendingIntent.getBroadcast(
        context, request, Intent(context, PrayerAlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val DEEP_LINK = "hidayahapp://inAppDeeplink/prayer"
        private const val IDLE_REQUEST = 1
        private val WINDOW: Duration = Duration.ofMinutes(10)
        private val MAXIMUM_LATENESS: Duration = Duration.ofHours(1)

        fun canScheduleExact(context: Context): Boolean =
            Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }
}

/** The next prayer notification is due. */
class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        (context.applicationContext as? NotificationResync)?.prayerNotificationsDue()
    }
}
