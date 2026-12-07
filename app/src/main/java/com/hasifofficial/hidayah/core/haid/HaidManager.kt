package com.hasifofficial.hidayah.core.haid

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hasifofficial.hidayah.core.fasting.QadaFastingManager
import com.hasifofficial.hidayah.core.fasting.RamadanCalendar
import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.core.models.haid.HaidNotice
import com.hasifofficial.hidayah.core.models.haid.HaidPeriod
import com.hasifofficial.hidayah.core.models.haid.HaidQadaOffer
import com.hasifofficial.hidayah.core.models.haid.Madhab
import com.hasifofficial.hidayah.core.models.haid.RamadanOverlap
import com.hasifofficial.hidayah.core.persistence.Storage
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

/** Where the Haid & Nifas periods are kept. `HidayahStore` keeps them in the Room database. */
interface HaidStore {
    fun reconnectIfNeeded(): Boolean

    /** Every period, oldest first. */
    fun loadHaidPeriods(): List<HaidPeriod>

    /** Inserts [period], or updates the stored one with the same id. */
    fun saveHaidPeriod(period: HaidPeriod)
    fun deleteHaidPeriod(id: UUID)
}

/**
 * The Haid & Nifas domain facade: the periods she logs, the notices and next-haid estimate that
 * follow from them, the ghusl reminder, and the offer to add Ramadan days to the Qada ledger.
 * One instance per process (in `AppContainer`). Main thread only.
 *
 * Everything stays on the device. Nothing here is logged or reported.
 * Follows the iOS `HaidManager.swift`; keep the two in step.
 */
class HaidManager(
    private val store: HaidStore,
    private val qada: QadaFastingManager,
    private val storage: Storage,
    private val clock: () -> Clock = { Clock.systemDefaultZone() },
) {
    enum class StartResult { STARTED, ALREADY_ONGOING, IN_FUTURE, OVERLAPS_PERIOD }

    enum class EndResult { ENDED, NOTHING_ONGOING, BEFORE_START, IN_FUTURE }

    enum class SaveResult { SAVED, NOT_FOUND, END_BEFORE_START, IN_FUTURE, OVERLAPS_PERIOD }

    /** Oldest first. */
    var periods by mutableStateOf<List<HaidPeriod>>(emptyList())
        private set

    var madhab by mutableStateOf(Madhab.fromKey(storage.getString(Storage.Key.haidMadhab)) ?: Madhab.DEFAULT)
        private set

    /** Whether she has been through the first-time setup (chosen a madhab). */
    var hasCompletedSetup by mutableStateOf(Madhab.fromKey(storage.getString(Storage.Key.haidMadhab)) != null)
        private set

    init {
        reload()
    }

    fun reload() {
        store.reconnectIfNeeded()
        periods = store.loadHaidPeriods().sortedBy { it.startDate }
    }

    // region Settings

    /** Also completes the first-time setup. */
    fun updateMadhab(madhab: Madhab) {
        this.madhab = madhab
        hasCompletedSetup = true
        storage.putString(Storage.Key.haidMadhab, madhab.key)
    }

    val rules: HaidRules get() = HaidRules.forMadhab(madhab)

    // endregion

    // region Reading

    val today: LocalDate get() = LocalDate.now(clock())

    val ongoingPeriod: HaidPeriod? get() = periods.lastOrNull { it.isOngoing }

    /** The period covering [date], if any. An ongoing period runs to today. */
    fun period(on: LocalDate): HaidPeriod? =
        periods.firstOrNull { !it.startDate.isAfter(on) && !on.isAfter(lastDay(it)) }

    /** Days of bleeding, counting the first and last day. */
    fun lengthInDays(period: HaidPeriod): Int = days(period.startDate, lastDay(period)) + 1

    fun notices(period: HaidPeriod): List<HaidNotice> {
        val previous = periods.lastOrNull { it.startDate.isBefore(period.startDate) && it.id != period.id }
        val cleanDays = previous?.endDate?.let { days(it, period.startDate) - 1 }
        return rules.notices(period, lengthInDays(period), cleanDays, previous?.kind)
    }

    /** When the ongoing haid usually ends, from her past lengths. */
    val expectedEnd: LocalDate? get() = HaidEstimator.expectedEnd(periods, rules, today)

    val estimate: HaidEstimateState get() = HaidEstimator.estimate(periods, rules, today)

    /** Her cycle in numbers, or null until a full cycle is logged. */
    val cycleStats: HaidCycleStats? get() = HaidEstimator.cycleStats(periods)

    // endregion

    // region Logging

    /** Starts a period on [date] (today unless she is logging late). */
    fun start(kind: BleedingKind, date: LocalDate): StartResult {
        val today = today
        if (date.isAfter(today)) return StartResult.IN_FUTURE
        if (ongoingPeriod != null) return StartResult.ALREADY_ONGOING
        if (overlapsAny(date, today, excluding = null)) return StartResult.OVERLAPS_PERIOD

        store.saveHaidPeriod(HaidPeriod(kind = kind, startDate = date))
        reload()
        return StartResult.STARTED
    }

    /** Ends the ongoing period with [date] as its last day of bleeding. */
    fun end(date: LocalDate): EndResult {
        val period = ongoingPeriod ?: return EndResult.NOTHING_ONGOING
        val today = today
        if (date.isAfter(today)) return EndResult.IN_FUTURE
        if (date.isBefore(period.startDate)) return EndResult.BEFORE_START

        // Logged more than a day late: ghusl is long done.
        store.saveHaidPeriod(period.copy(endDate = date, isGhuslAcknowledged = days(date, today) > 1))
        reload()
        return EndResult.ENDED
    }

    /**
     * The latest period, when it has ended but bleeding could still come back as part of it
     * (today is within the madhab maximum).
     */
    val reopenablePeriod: HaidPeriod?
        get() {
            val latest = periods.lastOrNull() ?: return null
            if (latest.isOngoing) return null
            return latest.takeIf { days(it.startDate, today) < rules.maxDays(it.kind) }
        }

    /** "Bleeding came back": makes the latest period ongoing again. */
    fun reopenLatest(): Boolean {
        val period = reopenablePeriod ?: return false
        store.saveHaidPeriod(period.copy(endDate = null, isGhuslAcknowledged = false))
        reload()
        return true
    }

    /** Logs a whole period at once, such as one from last month. An ongoing one (no end) must be the latest. */
    fun add(period: HaidPeriod): SaveResult {
        validated(period)?.let { return it }
        store.saveHaidPeriod(period)
        reload()
        return SaveResult.SAVED
    }

    /** Saves an edited period. */
    fun save(period: HaidPeriod): SaveResult {
        if (periods.none { it.id == period.id }) return SaveResult.NOT_FOUND
        validated(period)?.let { return it }
        store.saveHaidPeriod(period)
        reload()
        return SaveResult.SAVED
    }

    /** Only call this from an explicit, confirmed user action. */
    fun delete(id: UUID) {
        store.deleteHaidPeriod(id)
        reload()
    }

    // endregion

    // region Ghusl

    /** The latest period, once it has ended and until she dismisses the ghusl reminder. */
    val ghuslReminderPeriod: HaidPeriod?
        get() = periods.lastOrNull()?.takeIf { !it.isOngoing && !it.isGhuslAcknowledged }

    fun acknowledgeGhusl() {
        val period = ghuslReminderPeriod ?: return
        store.saveHaidPeriod(period.copy(isGhuslAcknowledged = true))
        reload()
    }

    // endregion

    // region Qada

    /** Ramadan days inside [period], per Hijri year. */
    fun ramadanOverlaps(period: HaidPeriod): List<RamadanOverlap> {
        val counts = sortedMapOf<Int, Int>()
        for (offset in 0 until lengthInDays(period)) {
            val year = RamadanCalendar.ramadanYear(period.startDate.plusDays(offset.toLong())) ?: continue
            counts[year] = (counts[year] ?: 0) + 1
        }
        return counts.map { (year, days) -> RamadanOverlap(year, days) }
    }

    /** Ramadans she hasn't answered yet, once the period has ended or that Ramadan is over. */
    val qadaOffers: List<HaidQadaOffer>
        get() {
            val currentRamadan = RamadanCalendar.ramadanYear(today)
            return periods.flatMap { period ->
                ramadanOverlaps(period)
                    .filter { it.hijriYear !in period.qadaResolvedYears && (!period.isOngoing || it.hijriYear != currentRamadan) }
                    .map { HaidQadaOffer(period.id, period.kind, it.hijriYear, it.days) }
            }
        }

    /** Adds [days] to that Ramadan's days owed (capped at 30 by the ledger) and stops offering it. */
    fun addToQada(offer: HaidQadaOffer, days: Int) {
        qada.reload()
        val owed = qada.ledger.year(offer.hijriYear)?.owedDays ?: 0
        qada.setOwedDays(owed + maxOf(days, 0), offer.hijriYear)
        resolve(offer)
    }

    fun skipQadaOffer(offer: HaidQadaOffer) = resolve(offer)

    // endregion

    // region Helpers

    /** Why [period] can't be saved, or null when it can. */
    private fun validated(period: HaidPeriod): SaveResult? {
        val today = today
        val end = period.endDate ?: today
        if (period.startDate.isAfter(today) || end.isAfter(today)) return SaveResult.IN_FUTURE
        if (period.startDate.isAfter(end)) return SaveResult.END_BEFORE_START
        if (overlapsAny(period.startDate, end, excluding = period.id)) return SaveResult.OVERLAPS_PERIOD
        return null
    }

    private fun lastDay(period: HaidPeriod): LocalDate = period.endDate ?: maxOf(today, period.startDate)

    private fun overlapsAny(start: LocalDate, end: LocalDate, excluding: UUID?): Boolean =
        periods.any { other -> other.id != excluding && !other.startDate.isAfter(end) && !start.isAfter(lastDay(other)) }

    private fun resolve(offer: HaidQadaOffer) {
        val period = periods.firstOrNull { it.id == offer.periodId } ?: return
        if (offer.hijriYear !in period.qadaResolvedYears) {
            store.saveHaidPeriod(period.copy(qadaResolvedYears = period.qadaResolvedYears + offer.hijriYear))
        }
        reload()
    }

    private fun days(from: LocalDate, to: LocalDate): Int = ChronoUnit.DAYS.between(from, to).toInt()

    // endregion
}
