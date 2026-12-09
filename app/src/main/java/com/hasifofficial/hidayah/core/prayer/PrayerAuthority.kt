package com.hasifofficial.hidayah.core.prayer

import com.hasifofficial.hidayah.core.models.prayer.PrayerCalculationMethod
import com.hasifofficial.hidayah.core.models.prayer.PrayerTimesSource

/** A country's religious authority whose own published times the app shows in that country, in place of calculated ones. */
enum class PrayerAuthority(
    /** Aladhan's id for the authority's method, used when its own times can't be had. */
    val methodId: Int,
    val source: PrayerTimesSource,
) {
    /** Malaysia, from e-Solat. */
    JAKIM(PrayerCalculationMethod.JAKIM_ID, PrayerTimesSource.E_SOLAT),

    /** Singapore, from MUIS's yearly timetable on the app's server. */
    MUIS(PrayerCalculationMethod.MUIS_ID, PrayerTimesSource.MUIS),

    /** Indonesia, from Kemenag's city timetables on the app's server. */
    KEMENAG(PrayerCalculationMethod.KEMENAG_ID, PrayerTimesSource.KEMENAG),
    ;

    val methodName: String? get() = PrayerCalculationMethod.name(methodId)

    companion object {
        /** The authority a method id stands for, if any. */
        fun forMethod(methodId: Int): PrayerAuthority? = entries.firstOrNull { it.methodId == methodId }

        /** The authority of the country a place's time zone is in, for the Automatic method. */
        fun forTimeZone(timeZoneId: String): PrayerAuthority? = when {
            JakimZone.covers(timeZoneId) -> JAKIM
            coversSingapore(timeZoneId) -> MUIS
            KemenagCity.covers(timeZoneId) -> KEMENAG
            else -> null
        }

        fun coversSingapore(timeZoneId: String): Boolean = timeZoneId == "Asia/Singapore"
    }
}
