package com.hasifofficial.hidayah.features.prayertimes

import android.content.Context
import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.prayer.PrayerTimesManager
import kotlin.math.abs

/** The wording around prayer times. */
object PrayerTimesFormatter {
    @StringRes
    fun problem(problem: PrayerTimesManager.Problem): Int = when (problem) {
        PrayerTimesManager.Problem.LOCATION_DENIED -> R.string.prayer_problem_location_denied
        PrayerTimesManager.Problem.LOCATION_TURNED_OFF -> R.string.prayer_problem_location_off
        PrayerTimesManager.Problem.LOCATION_UNAVAILABLE -> R.string.prayer_problem_location_unavailable
        PrayerTimesManager.Problem.DOWNLOAD_FAILED -> R.string.prayer_problem_download
        PrayerTimesManager.Problem.NO_TIMES -> R.string.prayer_problem_no_times
    }

    /** "+2 min", "0 min". */
    fun adjustment(context: Context, minutes: Int): String {
        val sign = if (minutes > 0) "+" else if (minutes < 0) "−" else ""
        return sign + context.getString(R.string.prayer_minutes_format, abs(minutes))
    }

    fun reminder(context: Context, minutes: Int): String =
        if (minutes > 0) context.getString(R.string.prayer_reminder_format, minutes) else context.getString(R.string.prayer_reminder_off)
}
