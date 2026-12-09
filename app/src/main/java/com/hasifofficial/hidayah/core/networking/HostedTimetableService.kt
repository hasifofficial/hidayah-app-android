package com.hasifofficial.hidayah.core.networking

import com.hasifofficial.hidayah.core.models.prayer.HostedTimetableResponse
import com.hasifofficial.hidayah.core.models.prayer.PrayerTimesSource

/** A timetable the app's server keeps. */
sealed interface HostedTimetable {
    val source: PrayerTimesSource

    data object Singapore : HostedTimetable {
        override val source get() = PrayerTimesSource.MUIS
    }

    /** [city] is a `KemenagCity` id. */
    data class Indonesia(val city: String) : HostedTimetable {
        override val source get() = PrayerTimesSource.KEMENAG
    }

    fun endpoint(year: Int): HostedTimetableEndpoints = when (this) {
        Singapore -> HostedTimetableEndpoints.Singapore(year)
        is Indonesia -> HostedTimetableEndpoints.Indonesia(city, year)
    }
}

/**
 * Official timetables the app's own server keeps for authorities with no API of their own.
 * They're made once a year by the scripts in the hidayah-app-landing-page repo
 * (`scripts/prayer_sg.py`, `prayer_id.py`). `v1` is the file format; a new format gets a new
 * folder, so older builds keep reading theirs.
 */
sealed class HostedTimetableEndpoints(override val path: String) : Endpoint {
    override val host: String get() = "hidayah.hasifofficial.com"
    override val headers: Map<String, String> get() = mapOf("Accept" to "application/json")
    override val readTimeoutMillis: Int get() = 20_000

    /** The app keeps its own copy of the times, so it only asks when it wants the latest, such as a year that wasn't up yet. */
    override val useCaches: Boolean get() = false

    /** "/prayer/v1/sg/2027.json". */
    class Singapore(year: Int) : HostedTimetableEndpoints("/prayer/v1/sg/$year.json")

    /** "/prayer/v1/id/2027/dki-jakarta/kota-jakarta.json". */
    class Indonesia(city: String, year: Int) : HostedTimetableEndpoints("/prayer/v1/id/$year/$city.json")
}

interface HostedTimetableServiceable {
    /** Throws when the year isn't up yet (the server answers 404). */
    suspend fun getTimetable(timetable: HostedTimetable, year: Int): HostedTimetableResponse
}

class HostedTimetableService(private val apiClient: ApiClient) : HostedTimetableServiceable {
    override suspend fun getTimetable(timetable: HostedTimetable, year: Int): HostedTimetableResponse =
        apiClient.request(timetable.endpoint(year), HostedTimetableResponse.serializer())
}
