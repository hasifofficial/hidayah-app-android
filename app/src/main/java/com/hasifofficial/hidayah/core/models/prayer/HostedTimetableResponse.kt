package com.hasifofficial.hidayah.core.models.prayer

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** One year of an authority's times for one place, as the app's server keeps them. */
@Serializable
data class HostedTimetableResponse(
    val format: Int,
    val year: Int,
    val place: Place,
    val days: List<Day>,
) {
    /** The times are local to [timeZone]. */
    @Serializable
    data class Place(val timeZone: String)

    /** [date] is "2027-01-01"; the times are "05:44", 24-hour. */
    @Serializable
    data class Day(
        val date: String,
        val fajr: String,
        val sunrise: String,
        val dhuha: String? = null,
        val dhuhr: String,
        val asr: String,
        val maghrib: String,
        val isha: String,
    )

    /** The days that can be read and whose times make sense, tagged with [source]. */
    fun days(source: PrayerTimesSource): List<PrayerDay> {
        if (format != SUPPORTED_FORMAT) return emptyList()
        val zone = runCatching { ZoneId.of(place.timeZone) }.getOrNull() ?: return emptyList()
        return days.mapNotNull { runCatching { prayerDay(it, zone, source) }.getOrNull() }
    }

    private fun prayerDay(day: Day, zone: ZoneId, source: PrayerTimesSource): PrayerDay? {
        val date = LocalDate.parse(day.date)
        fun time(text: String): Instant {
            val clock = text.split(":")
            require(clock.size == 2)
            return date.atTime(LocalTime.of(clock[0].toInt(), clock[1].toInt())).atZone(zone).toInstant()
        }
        return PrayerDay(
            dayKey = date.toString(),
            fajr = time(day.fajr),
            sunrise = time(day.sunrise),
            dhuhr = time(day.dhuhr),
            asr = time(day.asr),
            maghrib = time(day.maghrib),
            isha = time(day.isha),
            dhuha = day.dhuha?.let { runCatching { time(it) }.getOrNull() },
            source = source,
        ).takeIf { it.isInOrder }
    }

    companion object {
        /** The only format this build reads. */
        const val SUPPORTED_FORMAT = 1
    }
}
