package com.hasifofficial.hidayah.core.prayer

import com.hasifofficial.hidayah.core.models.prayer.AsrMethod
import com.hasifofficial.hidayah.core.models.prayer.ESolatResponse
import com.hasifofficial.hidayah.core.models.prayer.PrayerCalculationMethod
import com.hasifofficial.hidayah.core.models.prayer.PrayerDay
import com.hasifofficial.hidayah.core.models.prayer.PrayerTimesSource
import com.hasifofficial.hidayah.core.networking.ESolatServiceable
import com.hasifofficial.hidayah.core.networking.PrayerTimesQuery
import com.hasifofficial.hidayah.core.networking.PrayerTimesServiceable
import com.hasifofficial.hidayah.core.networking.RequestError
import com.hasifofficial.hidayah.core.networking.RequestException
import kotlinx.coroutines.CancellationException
import java.time.Instant

/**
 * Downloads a run of days: JAKIM's official times from e-Solat in Malaysia, Aladhan's everywhere
 * else and for anything e-Solat can't give.
 */
class PrayerTimetableLoader(private val aladhan: PrayerTimesServiceable, private val eSolat: ESolatServiceable) {
    /** @param isFallback Aladhan stood in for e-Solat, so it's worth asking e-Solat again soon. */
    class Result(
        val days: List<PrayerDay>,
        val source: PrayerTimesSource,
        val methodName: String?,
        val isFallback: Boolean,
    )

    suspend fun load(basis: PrayerTimesQuery.Basis, from: Instant, days: Int): Result {
        val zone = basis.jakimZone
        if (!basis.usesJakim || zone == null) return loadAladhan(basis, from, days, isFallback = false)

        val official = officialDays(zone, from, days)
        if (official.isEmpty()) return loadAladhan(basis, from, days, isFallback = true)

        var result = official
        val takesAsr = basis.asrMethod == AsrMethod.HANAFI
        if (official.size < days || takesAsr) {
            // Aladhan fills the days e-Solat is missing, and gives the Hanafi Asr, which JAKIM doesn't publish.
            val other = orNull { loadAladhan(basis, from, days, isFallback = false).days }.orEmpty()
            result = merge(official, other, takesAsr)
        }
        return Result(
            days = result,
            source = PrayerTimesSource.E_SOLAT,
            methodName = PrayerCalculationMethod.name(PrayerCalculationMethod.JAKIM_ID),
            isFallback = official.size < minOf(days, ENOUGH_OFFICIAL_DAYS),
        )
    }

    private suspend fun loadAladhan(basis: PrayerTimesQuery.Basis, from: Instant, days: Int, isFallback: Boolean): Result {
        val response = aladhan.getCalendar(PrayerTimesQuery(basis, from, days))
        if (response.data.isNullOrEmpty()) throw RequestException(RequestError.DECODE)
        return Result(
            days = response.days,
            source = PrayerTimesSource.ALADHAN,
            // A custom method is all Aladhan knows JAKIM's angles by.
            methodName = if (basis.usesJakim) PrayerCalculationMethod.name(PrayerCalculationMethod.JAKIM_ID) else response.methodName,
            isFallback = isFallback,
        )
    }

    /** Whatever e-Solat has, asked for a year at a time. Empty when it can't be reached. */
    private suspend fun officialDays(zone: String, from: Instant, days: Int): List<PrayerDay> {
        val result = mutableListOf<PrayerDay>()
        for ((start, end) in rangesByYear(from, days)) {
            result += orNull { eSolat.getPrayerTimes(zone, start, end) }?.days ?: break
        }
        return result
    }

    /** The run split at the new year, since e-Solat answers within one year only. Dates are "2026-12-01", in Malaysian time. */
    private fun rangesByYear(from: Instant, days: Int): List<Pair<String, String>> {
        val first = from.atZone(ESolatResponse.ZONE).toLocalDate()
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
        /** JAKIM publishes some zones' next year late. With this many official days in hand the rest can wait for the usual refresh. */
        const val ENOUGH_OFFICIAL_DAYS = 16
    }
}
