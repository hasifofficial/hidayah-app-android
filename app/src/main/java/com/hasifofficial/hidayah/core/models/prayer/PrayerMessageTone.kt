package com.hasifofficial.hidayah.core.models.prayer

import android.content.Context
import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How prayer notifications are worded. */
@Serializable
enum class PrayerMessageTone(@StringRes val titleRes: Int) {
    /** What and where, plainly. */
    @SerialName("simple") SIMPLE(R.string.prayer_tone_simple),
    @SerialName("gentle") GENTLE(R.string.prayer_tone_gentle),
    @SerialName("encouraging") ENCOURAGING(R.string.prayer_tone_encouraging),

    /** As few words as possible; the title already has the prayer and time. */
    @SerialName("brief") BRIEF(R.string.prayer_tone_brief);

    /** What the notification says when [prayer] begins. */
    fun message(context: Context, prayer: Prayer, placeName: String): String = when (this) {
        SIMPLE -> simple(context, prayer, placeName)
        BRIEF -> context.getString(R.string.push_notification_prayer_brief_body)
        GENTLE -> gentle(prayer)?.let(context::getString) ?: simple(context, prayer, placeName)
        ENCOURAGING -> encouraging(prayer)?.let(context::getString) ?: simple(context, prayer, placeName)
    }

    /** What the early reminder says. */
    fun reminder(context: Context, prayer: Prayer, minutes: Int): String {
        val text = when (this) {
            SIMPLE -> R.string.push_notification_prayer_reminder_body
            GENTLE -> R.string.push_notification_prayer_gentle_reminder
            ENCOURAGING -> R.string.push_notification_prayer_encouraging_reminder
            BRIEF -> R.string.push_notification_prayer_brief_reminder
        }
        return context.getString(text, context.getString(prayer.nameRes), minutes)
    }

    private fun simple(context: Context, prayer: Prayer, placeName: String) =
        context.getString(R.string.push_notification_prayer_body, context.getString(prayer.nameRes), placeName)

    /** Null for sunrise, which doesn't notify. */
    @StringRes
    private fun gentle(prayer: Prayer): Int? = when (prayer) {
        Prayer.FAJR -> R.string.push_notification_prayer_gentle_fajr
        Prayer.SUNRISE -> null
        Prayer.ISRAK -> R.string.push_notification_prayer_gentle_israk
        Prayer.DHUHA -> R.string.push_notification_prayer_gentle_dhuha
        Prayer.DHUHR -> R.string.push_notification_prayer_gentle_dhuhr
        Prayer.ASR -> R.string.push_notification_prayer_gentle_asr
        Prayer.MAGHRIB -> R.string.push_notification_prayer_gentle_maghrib
        Prayer.ISHA -> R.string.push_notification_prayer_gentle_isha
    }

    @StringRes
    private fun encouraging(prayer: Prayer): Int? = when (prayer) {
        Prayer.FAJR -> R.string.push_notification_prayer_encouraging_fajr
        Prayer.SUNRISE -> null
        Prayer.ISRAK -> R.string.push_notification_prayer_encouraging_israk
        Prayer.DHUHA -> R.string.push_notification_prayer_encouraging_dhuha
        Prayer.DHUHR -> R.string.push_notification_prayer_encouraging_dhuhr
        Prayer.ASR -> R.string.push_notification_prayer_encouraging_asr
        Prayer.MAGHRIB -> R.string.push_notification_prayer_encouraging_maghrib
        Prayer.ISHA -> R.string.push_notification_prayer_encouraging_isha
    }
}
