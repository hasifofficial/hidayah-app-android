package com.hasifofficial.hidayah.core.prayer

import com.hasifofficial.hidayah.core.models.prayer.AsrMethod
import com.hasifofficial.hidayah.core.models.prayer.ESolatResponse
import com.hasifofficial.hidayah.core.models.prayer.PrayerDay
import com.hasifofficial.hidayah.core.models.prayer.PrayerTimesSource
import com.hasifofficial.hidayah.core.models.prayer.zoneIdOf
import com.hasifofficial.hidayah.core.networking.ESolatServiceable
import com.hasifofficial.hidayah.core.networking.HostedTimetable
import com.hasifofficial.hidayah.core.networking.HostedTimetableServiceable
import com.hasifofficial.hidayah.core.networking.PrayerTimesQuery
import com.hasifofficial.hidayah.core.networking.PrayerTimesServiceable
import com.hasifofficial.hidayah.core.networking.RequestError
import com.hasifofficial.hidayah.core.networking.RequestException
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.ZoneId

/**
 * Downloads a run of days: the authority's official times where there is one (JAKIM from e-Solat
 * in Malaysia; MUIS in Singapore and Kemenag in Indonesia from the app's server), Aladhan's
 * everywhere else and for anything the official source can't give.
 */
class PrayerTimetableLoader(
    private val aladhan: PrayerTimesServiceable,
    private val eSolat: ESolatServiceable,
    private val hosted: HostedTimetableServiceable,
) {
    /** @param isFallback Aladhan stood in for the official source, so it's worth asking it again soon. */
    class Result(
        val days: List<PrayerDay>,
        val source: PrayerTimesSource,
        val methodName: String?,
        val isFallback: Boolean,
    )

    /** Where official times for a basis come from. */
    private sealed interface Official {
        data class ESolat(val zone: String) : Official
        data class Hosted(val timetable: HostedTimetable) : Official
    }

    suspend fun load(basis: PrayerTimesQuery.Basis, from: Instant, days: Int): Result {
        val authority = basis.authority
        val source = authority?.let { official(basis, it) } ?: return loadAladhan(basis, from, days, isFallback = false)

        val official = when (source) {
            is Official.ESolat -> eSolatDays(source.zone, from, days)
            is Official.Hosted -> hostedDays(source.timetable, zoneIdOf(basis.timeZoneId), from, days)
        }
        if (official.isEmpty()) return loadAladhan(basis, from, days, isFallback = true)

        var result = official
        val takesAsr = basis.asrMethod == AsrMethod.HANAFI
        if (official.size < days || takesAsr) {
            // Aladhan fills the days the official source is missing, and gives the Hanafi Asr,
            // which none of them publish.
            val other = orNull { loadAladhan(basis, from, days, isFallback = false).days }.orEmpty()
            result = merge(official, other, takesAsr)
        }
        return Result(
            days = result,
            source = authority.source,
            methodName = authority.methodName,
            isFallback = official.size < minOf(days, ENOUGH_OFFICIAL_DAYS),
        )
    }

    private suspend fun loadAladhan(basis: PrayerTimesQuery.Basis, from: Instant, days: Int, isFallback: Boolean): Result {
        val response = aladhan.getCalendar(PrayerTimesQuery(basis, from, days))
        if (response.data.isNullOrEmpty()) throw RequestException(RequestError.DECODE)
        return Result(
            days = response.days,
            source = PrayerTimesSource.ALADHAN,
            // A custom method is all Aladhan knows JAKIM's angles by, and the authority's own
            // name reads better than Aladhan's.
            methodName = basis.authority?.methodName ?: response.methodName,
            isFallback = isFallback,
        )
    }

    /** Null when there are none, such as a method chosen outside its country. */
    private fun official(basis: PrayerTimesQuery.Basis, authority: PrayerAuthority): Official? = when (authority) {
        PrayerAuthority.JAKIM -> basis.jakimZone?.let(Official::ESolat)
        // MUIS's timetable is for Singapore alone.
        PrayerAuthority.MUIS ->
            if (PrayerAuthority.coversSingapore(basis.timeZoneId)) Official.Hosted(HostedTimetable.Singapore) else null
        PrayerAuthority.KEMENAG -> basis.kemenagCity?.let { Official.Hosted(HostedTimetable.Indonesia(it)) }
    }

    /** Whatever e-Solat has, asked for a year at a time. Empty when it can't be reached. */
    private suspend fun eSolatDays(zone: String, from: Instant, days: Int): List<PrayerDay> {
        val result = mutableListOf<PrayerDay>()
        for ((start, end) in rangesByYear(from, days, ESolatResponse.ZONE)) {
            result += orNull { eSolat.getPrayerTimes(zone, start, end) }?.days ?: break
        }
        return result
    }

    /**
     * The run's days from the server's yearly files. A year that isn't up is skipped, so the
     * other year's days still count; Aladhan fills the gap.
     */
    private suspend fun hostedDays(timetable: HostedTimetable, zone: ZoneId, from: Instant, days: Int): List<PrayerDay> {
        val result = mutableListOf<PrayerDay>()
        for ((start, end) in rangesByYear(from, days, zone)) {
            val year = start.take(4).toInt()
            val response = orNull { hosted.getTimetable(timetable, year) } ?: continue
            result += response.days(timetable.source).filter { it.dayKey in start..end }
        }
        return result
    }

    /**
     * The run split at the new year, since e-Solat answers within one year only and the server
     * keeps a file per year. Dates are "2026-12-01", in [zone] (Malaysian time for e-Solat).
     */
    private fun rangesByYear(from: Instant, days: Int, zone: ZoneId): List<Pair<String, String>> {
        val first = from.atZone(zone).toLocalDate()
        return (0L until days).map(first::plusDays)
            .groupBy { it.year }
            .values
            .map { it.first().toString() to it.last().toString() }
    }

    private fun merge(official: List<PrayerDay>, other: List<PrayerDay>, takesAsr: Boolean): List<PrayerDay> {
        val byKey = other.associateBy { it.dayKey }.toMutableMap()
        for (day in official) {
            val asr = if (takesAsr) byKey[day.dayKey]?.asr else null
            byKey[day.dayKey] = if (asr != null) day.copy(asr = asr) else day
        }
        return byKey.values.sortedBy { it.dayKey }
    }

    private suspend fun <T> orNull(request: suspend () -> T): T? = try {
        request()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private companion object {
        /** Authorities publish their next year late. With this many official days in hand the rest can wait for the usual refresh. */
        const val ENOUGH_OFFICIAL_DAYS = 16
    }
}
