package com.hasifofficial.hidayah.core.prayer

import android.content.Context
import android.text.format.DateFormat
import com.hasifofficial.hidayah.R
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The wording of prayer times and countdowns, shared by the app, its notifications and the widget. */
object PrayerTimeText {
    /** A time of day at the place, following the phone's 12 or 24-hour setting. */
    fun time(context: Context, date: Instant, zone: ZoneId): String = format(context, date, zone, compact = false)

    /** The time without AM or PM, for tight spaces. */
    fun compactTime(context: Context, date: Instant, zone: ZoneId): String = format(context, date, zone, compact = true)

    private fun format(context: Context, date: Instant, zone: ZoneId, compact: Boolean): String {
        val locale = Locale.getDefault()
        val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
        var pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
        if (compact) pattern = pattern.replace(Regex("[aAbB]+"), "").trim { it.isWhitespace() || it == ' ' || it == ' ' }
        // Some locales' patterns have letters java.time doesn't know, such as the day period B.
        val formatter = runCatching { DateTimeFormatter.ofPattern(pattern, locale) }
            .getOrElse { DateTimeFormatter.ofPattern(if (skeleton == "Hm") "HH:mm" else if (compact) "h:mm" else "h:mm a", locale) }
        return date.atZone(zone).format(formatter)
    }

    /** "05:52:13": hours, minutes and seconds, ending at "00:00:00". */
    fun clock(now: Instant, date: Instant): String {
        val seconds = ceilDiv(Duration.between(now, date).toMillis(), 1_000).coerceAtLeast(0)
        return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
    }

    /** "in 1 hr 24 min". Rounded up, so it reads one minute until the prayer begins. */
    fun countdown(context: Context, now: Instant, date: Instant): String {
        val minutes = ceilDiv(Duration.between(now, date).toMillis(), 60_000).toInt()
        return when {
            minutes <= 0 -> context.getString(R.string.prayer_countdown_now)
            minutes < 60 -> context.getString(R.string.prayer_countdown_minutes, minutes)
            minutes % 60 == 0 -> context.getString(R.string.prayer_countdown_hours, minutes / 60)
            else -> context.getString(R.string.prayer_countdown_hours_minutes, minutes / 60, minutes % 60)
        }
    }

    private fun ceilDiv(value: Long, by: Long): Long = -Math.floorDiv(-value, by)
}
