package com.hasifofficial.hidayah.core.networking

import com.hasifofficial.hidayah.core.models.prayer.AsrMethod
import com.hasifofficial.hidayah.core.models.prayer.ESolatResponse
import com.hasifofficial.hidayah.core.models.prayer.HighLatitudeRule
import com.hasifofficial.hidayah.core.models.prayer.PrayerTimesResponse
import com.hasifofficial.hidayah.core.models.prayer.zoneIdOf
import com.hasifofficial.hidayah.core.prayer.PrayerAuthority
import kotlinx.serialization.Serializable
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "01-12-2026". */
private val apiDate = DateTimeFormatter.ofPattern("dd-MM-uuuu", Locale.ROOT)

/** What to ask the prayer times API for: [days] days from the day [from] falls on at the place. */
class PrayerTimesQuery(val basis: Basis, from: Instant, days: Int) {
    private val first: LocalDate = from.atZone(zoneIdOf(basis.timeZoneId)).toLocalDate()

    val fromDate: String = first.format(apiDate)
    val toDate: String = first.plusDays(days - 1L).format(apiDate)

    /** Everything that changes the times themselves. Times saved for another basis can't be used. */
    @Serializable
    data class Basis(
        val latitude: Double,
        val longitude: Double,
        val timeZoneId: String,
        val methodId: Int?,
        val asrMethod: AsrMethod,
        val highLatitudeRule: HighLatitudeRule,
        /** JAKIM's zone for the place, for official times; null outside Malaysia. */
        val jakimZone: String? = null,
        /** The `KemenagCity` for the place, for official times; null outside Indonesia. */
        val kemenagCity: String? = null,
        /** Goes up when the same choices are asked for differently, so times saved before are downloaded again. */
        val revision: Int = REVISION,
        /** The `JakimZoneList.version` that [jakimZone] is a code from; null is 1, or no zone. */
        val jakimZoneList: Int? = null,
    ) {
        /** The authority whose times these are: the one chosen, or with Automatic, the country's. */
        val authority: PrayerAuthority?
            get() = if (methodId != null) PrayerAuthority.forMethod(methodId) else PrayerAuthority.forTimeZone(timeZoneId)

        /** Whether these are JAKIM's times, chosen or automatic in Malaysia. */
        val usesJakim: Boolean get() = authority == PrayerAuthority.JAKIM
    }

    val parameters: List<Pair<String, String>>
        get() = buildList {
            add("latitude" to basis.latitude.toString())
            add("longitude" to basis.longitude.toString())
            add("timezonestring" to basis.timeZoneId)
            add("school" to basis.asrMethod.id.toString())
            add("latitudeAdjustmentMethod" to basis.highLatitudeRule.id.toString())
            add("iso8601" to "true")
            if (basis.usesJakim) {
                // JAKIM moved Fajr from 20° to 18° in 2019, but Aladhan's JAKIM method still has
                // 20°, about eight minutes too early.
                add("method" to "99")
                add("methodSettings" to "18,null,18")
            } else {
                // Automatic in Singapore and Indonesia asks for their authority by name, so
                // Aladhan stands in with the same method.
                val methodId = basis.methodId ?: basis.authority?.methodId
                if (methodId != null) add("method" to methodId.toString())
            }
        }

    private companion object {
        const val REVISION = 2
    }
}

sealed class PrayerTimesEndpoints(override val path: String) : Endpoint {
    override val host: String get() = "api.aladhan.com"
    override val headers: Map<String, String> get() = mapOf("Accept" to "application/json")
    override val readTimeoutMillis: Int get() = 20_000

    class GetCalendar(query: PrayerTimesQuery) :
        PrayerTimesEndpoints("/v1/calendar/from/${query.fromDate}/to/${query.toDate}?${formEncode(query.parameters)}")

    /** A couple of days (the API refuses one) with no time zone given, for the one it finds from the coordinates. */
    class GetTimeZone(latitude: Double, longitude: Double, from: LocalDate) : PrayerTimesEndpoints(
        "/v1/calendar/from/${from.format(apiDate)}/to/${from.plusDays(1).format(apiDate)}?" + formEncode(
            listOf("latitude" to latitude.toString(), "longitude" to longitude.toString(), "iso8601" to "true"),
        ),
    )
}

sealed class ESolatEndpoints(override val path: String) : Endpoint {
    override val host: String get() = "www.e-solat.gov.my"
    override val method: String get() = "POST"
    override val headers: Map<String, String> get() = mapOf("Accept" to "application/json")
    override val readTimeoutMillis: Int get() = 20_000

    /** Dates are "2026-12-01", both in the same year. */
    class GetPrayerTimes(zone: String, startDate: String, endDate: String) : ESolatEndpoints(
        "/index.php?" + formEncode(listOf("r" to "esolatApi/takwimsolat", "period" to "duration", "zone" to zone)),
    ) {
        override val formBody: String = formEncode(listOf("datestart" to startDate, "dateend" to endDate))
    }
}

private fun formEncode(items: List<Pair<String, String>>): String =
    items.joinToString("&") { (name, value) -> "$name=${URLEncoder.encode(value, "UTF-8")}" }

interface PrayerTimesServiceable {
    suspend fun getCalendar(query: PrayerTimesQuery): PrayerTimesResponse

    /** The time zone at the coordinates; null when the API doesn't say. */
    suspend fun getTimeZone(latitude: Double, longitude: Double): String?
}

class PrayerTimesService(private val apiClient: ApiClient) : PrayerTimesServiceable {
    override suspend fun getCalendar(query: PrayerTimesQuery): PrayerTimesResponse =
        apiClient.request(PrayerTimesEndpoints.GetCalendar(query), PrayerTimesResponse.serializer())

    override suspend fun getTimeZone(latitude: Double, longitude: Double): String? = apiClient
        .request(PrayerTimesEndpoints.GetTimeZone(latitude, longitude, LocalDate.now()), PrayerTimesResponse.serializer())
        .timeZoneId
}

interface ESolatServiceable {
    /** Dates are "2026-12-01". e-Solat answers within one year only. */
    suspend fun getPrayerTimes(zone: String, startDate: String, endDate: String): ESolatResponse
}

class ESolatService(private val apiClient: ApiClient) : ESolatServiceable {
    override suspend fun getPrayerTimes(zone: String, startDate: String, endDate: String): ESolatResponse =
        apiClient.request(ESolatEndpoints.GetPrayerTimes(zone, startDate, endDate), ESolatResponse.serializer())
}
