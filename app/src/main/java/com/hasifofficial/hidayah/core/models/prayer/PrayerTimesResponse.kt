package com.hasifofficial.hidayah.core.models.prayer

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The Aladhan calendar response, with ISO 8601 times. */
@Serializable
data class PrayerTimesResponse(val data: List<Day>? = null) {
    @Serializable
    data class Day(val timings: Timings, val date: DateInfo, val meta: Meta? = null)

    @Serializable
    data class Timings(
        @SerialName("Fajr") val fajr: String,
        @SerialName("Sunrise") val sunrise: String,
        @SerialName("Dhuhr") val dhuhr: String,
        @SerialName("Asr") val asr: String,
        @SerialName("Maghrib") val maghrib: String,
        @SerialName("Isha") val isha: String,
    )

    @Serializable
    data class DateInfo(val gregorian: Gregorian)

    /** [date] is "01-12-2026". */
    @Serializable
    data class Gregorian(val date: String)

    @Serializable
    data class Meta(val method: Method? = null, val timezone: String? = null)

    @Serializable
    data class Method(val name: String? = null)

    /** The days that can be read and whose times make sense. */
    val days: List<PrayerDay> get() = data.orEmpty().mapNotNull { runCatching { prayerDay(it) }.getOrNull() }

    /** The authority the times were worked out by. */
    val methodName: String? get() = data?.firstOrNull()?.meta?.method?.name

    /** The time zone the times are in. */
    val timeZoneId: String? get() = data?.firstOrNull()?.meta?.timezone

    private fun prayerDay(day: Day): PrayerDay? {
        val date = LocalDate.parse(day.date.gregorian.date, DateTimeFormatter.ofPattern("dd-MM-uuuu", Locale.ROOT))
        fun time(text: String): Instant = OffsetDateTime.parse(text).toInstant()

        val fajr = time(day.timings.fajr)
        val maghrib = time(day.timings.maghrib)
        var isha = time(day.timings.isha)
        // Isha after midnight comes dated with its own day.
        if (isha < maghrib && isha < fajr) isha = isha.plusSeconds(24 * 60 * 60)

        return PrayerDay(
            dayKey = date.toString(),
            fajr = fajr,
            sunrise = time(day.timings.sunrise),
            dhuhr = time(day.timings.dhuhr),
            asr = time(day.timings.asr),
            maghrib = maghrib,
            isha = isha,
        ).takeIf { it.isInOrder }
    }
}

/** JAKIM's e-Solat timetable for one zone. */
@Serializable
data class ESolatResponse(val prayerTime: List<Day>) {
    /** [date] is "01-Dis-2026": the months are in Malay. The times are "05:52:00", in Malaysian time. */
    @Serializable
    data class Day(
        val date: String,
        val fajr: String,
        val syuruk: String,
        val dhuha: String? = null,
        val dhuhr: String,
        val asr: String,
        val maghrib: String,
        val isha: String,
    )

    /** The days that can be read and whose times make sense. */
    val days: List<PrayerDay> get() = prayerTime.mapNotNull { runCatching { prayerDay(it) }.getOrNull() }

    private fun prayerDay(day: Day): PrayerDay? {
        val (dayOfMonth, monthName, year) = day.date.split("-")
        val month = months[monthName.take(3).lowercase()] ?: return null
        val date = LocalDate.of(year.toInt(), month, dayOfMonth.toInt())
        fun time(text: String): Instant {
            val clock = text.split(":")
            return date.atTime(LocalTime.of(clock[0].toInt(), clock[1].toInt())).atZone(ZONE).toInstant()
        }
        return PrayerDay(
            dayKey = date.toString(),
            fajr = time(day.fajr),
            sunrise = time(day.syuruk),
            dhuhr = time(day.dhuhr),
            asr = time(day.asr),
            maghrib = time(day.maghrib),
            isha = time(day.isha),
            dhuha = day.dhuha?.let { runCatching { time(it) }.getOrNull() },
            source = PrayerTimesSource.E_SOLAT,
        ).takeIf { it.isInOrder }
    }

    companion object {
        val ZONE: ZoneId = ZoneId.of("Asia/Kuala_Lumpur")

        /** By their first three letters, with the English ones in case e-Solat answers in English. */
        private val months = mapOf(
            "jan" to 1, "feb" to 2, "mac" to 3, "mar" to 3, "apr" to 4, "mei" to 5, "may" to 5, "jun" to 6, "jul" to 7,
            "ogo" to 8, "aug" to 8, "sep" to 9, "okt" to 10, "oct" to 10, "nov" to 11, "dis" to 12, "dec" to 12,
        )
    }
}
