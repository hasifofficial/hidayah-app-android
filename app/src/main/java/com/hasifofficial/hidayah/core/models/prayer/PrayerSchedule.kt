package com.hasifofficial.hidayah.core.models.prayer

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object InstantAsSeconds : KSerializer<Instant> {
    override val descriptor = PrimitiveSerialDescriptor("InstantAsSeconds", PrimitiveKind.LONG)
    override fun serialize(encoder: Encoder, value: Instant) = encoder.encodeLong(value.epochSecond)
    override fun deserialize(decoder: Decoder): Instant = Instant.ofEpochSecond(decoder.decodeLong())
}

typealias Moment = @Serializable(InstantAsSeconds::class) Instant

/** [id] as a zone, or the device's when it isn't one. */
fun zoneIdOf(id: String): ZoneId = runCatching { ZoneId.of(id) }.getOrElse { ZoneId.systemDefault() }

/** Where times came from. */
@Serializable
enum class PrayerTimesSource {
    @SerialName("aladhan") ALADHAN,

    /** JAKIM's official times. */
    @SerialName("eSolat") E_SOLAT,

    /** MUIS's official times for Singapore, from the app's own server. */
    @SerialName("muis") MUIS,

    /** Kemenag's official times for an Indonesian city, from the app's own server. */
    @SerialName("kemenag") KEMENAG,
    ;

    /** The authority's page for its prayer times. */
    val website: String
        get() = when (this) {
            ALADHAN -> "https://aladhan.com"
            E_SOLAT -> "https://www.e-solat.gov.my"
            MUIS -> "https://www.muis.gov.sg/resources/islamic-calendar/"
            KEMENAG -> "https://bimasislam.kemenag.go.id/jadwal-sholat"
        }
}

/** One day's times at one place. */
@Serializable
data class PrayerDay(
    /** "2026-12-01", in the place's time zone. */
    val dayKey: String,
    val fajr: Moment,
    val sunrise: Moment,
    val dhuhr: Moment,
    val asr: Moment,
    val maghrib: Moment,
    val isha: Moment,
    /**
     * Set once adjusted, or when the source gives them (e-Solat and Kemenag have Dhuha);
     * otherwise they follow from sunrise.
     */
    val israk: Moment? = null,
    val dhuha: Moment? = null,
    /** Kept per day, since Aladhan fills days an official source is missing. */
    val source: PrayerTimesSource = PrayerTimesSource.ALADHAN,
) {
    fun time(prayer: Prayer): Instant = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.SUNRISE -> sunrise
        Prayer.ISRAK -> israk ?: sunrise.plusMinutes(ISRAK_MINUTES)
        Prayer.DHUHA -> dhuha ?: sunrise.plusMinutes(DHUHA_MINUTES)
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }

    /**
     * The times follow one another. Near the poles the API repeats a time for a sun that never
     * rises or sets; such a day can't be relied on.
     */
    val isInOrder: Boolean
        get() = listOf(fajr, sunrise, dhuhr, asr, maghrib, isha).zipWithNext().all { (a, b) -> a < b }

    /** The day with each time moved by the user's minutes. Moving sunrise takes Israk and Dhuha along. */
    fun adjusted(minutes: Map<Prayer, Int>): PrayerDay {
        fun moved(prayer: Prayer) = time(prayer).plusMinutes(minutes[prayer] ?: 0)
        val withSunrise = minutes[Prayer.SUNRISE] ?: 0
        return PrayerDay(
            dayKey = dayKey,
            fajr = moved(Prayer.FAJR),
            sunrise = moved(Prayer.SUNRISE),
            dhuhr = moved(Prayer.DHUHR),
            asr = moved(Prayer.ASR),
            maghrib = moved(Prayer.MAGHRIB),
            isha = moved(Prayer.ISHA),
            israk = moved(Prayer.ISRAK).plusMinutes(withSunrise),
            dhuha = moved(Prayer.DHUHA).plusMinutes(withSunrise),
            source = source,
        )
    }

    companion object {
        /**
         * Minutes after sunrise, for a source without them. They follow the Federal Territories
         * Mufti (Israk, 12 to 15 minutes) and JAKIM's published timetables (Dhuha, 25 minutes).
         */
        const val ISRAK_MINUTES = 15
        const val DHUHA_MINUTES = 25

        private fun Instant.plusMinutes(minutes: Int): Instant = plusSeconds(minutes * 60L)
    }
}

/** One prayer at one moment. */
data class PrayerMoment(val prayer: Prayer, val date: Instant)

/**
 * Prayer times for a run of days at one place, ready to show: the user's adjustments are already
 * in. The app and the widget both read this.
 */
data class PrayerSchedule(
    val placeName: String,
    val timeZoneId: String,
    val days: List<PrayerDay>,
    /** Times the user hides. They still count when finding the time of day. */
    val hidden: List<Prayer> = emptyList(),
    /** The districts in the JAKIM zone, when the times are JAKIM's: "Gombak, Petaling, Sepang"; or the Kemenag city: "Kota Bandung". */
    val zoneName: String? = null,
) {
    /** Where the times are for: the zone when they are for all of it, else the place. */
    val locationName: String get() = zoneName ?: placeName

    /** The times to show, in order. */
    val visiblePrayers: List<Prayer> get() = Prayer.entries.filter { it !in hidden }

    val zone: ZoneId by lazy { zoneIdOf(timeZoneId) }

    fun day(dayKey: String): PrayerDay? = days.firstOrNull { it.dayKey == dayKey }

    /** The times of the place's calendar day that [date] falls on. */
    fun day(date: Instant): PrayerDay? = day(dayKey(date, zone))

    /** Every time in the schedule, in order. */
    val moments: List<PrayerMoment> by lazy {
        days.flatMap { day -> Prayer.entries.map { PrayerMoment(it, day.time(it)) } }.sortedBy { it.date }
    }

    /** The time of day [date] falls in: the last one to have begun, such as yesterday's Isha before Fajr. */
    fun current(date: Instant): PrayerMoment? = moments.lastOrNull { it.date <= date }

    /** The latest of the five prayers to have begun: Fajr until Dhuhr, even after sunrise. */
    fun latestPrayer(date: Instant): PrayerMoment? = moments.lastOrNull { it.date <= date && it.prayer.isObligatory }

    /** The next of the five prayers after [date]. */
    fun next(date: Instant): PrayerMoment? = moments.firstOrNull { it.date > date && it.prayer.isObligatory }

    /** When what the widget shows next changes: a prayer begins, or midnight brings another day's times. */
    fun nextChange(date: Instant): Instant? {
        val midnight = date.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant()
        return listOfNotNull(next(date)?.date, midnight).min()
    }

    companion object {
        /** "2026-12-01" for the day [date] falls on in [zone]. */
        fun dayKey(date: Instant, zone: ZoneId): String = date.atZone(zone).toLocalDate().toString()

        /** Made-up times around [date], for widget previews. */
        fun sample(date: Instant, zone: ZoneId = ZoneId.systemDefault()): PrayerSchedule {
            val today = date.atZone(zone).toLocalDate()
            fun at(day: LocalDate, hour: Int, minute: Int) = day.atTime(hour, minute).atZone(zone).toInstant()
            val days = (-1L..2L).map { offset ->
                val day = today.plusDays(offset)
                PrayerDay(
                    dayKey = day.toString(),
                    fajr = at(day, 5, 41),
                    sunrise = at(day, 7, 3),
                    dhuhr = at(day, 13, 2),
                    asr = at(day, 16, 26),
                    maghrib = at(day, 19, 1),
                    isha = at(day, 20, 15),
                )
            }
            return PrayerSchedule(placeName = "Kuala Lumpur", timeZoneId = zone.id, days = days)
        }
    }
}
