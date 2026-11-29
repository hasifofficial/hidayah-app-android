package com.hasifofficial.hidayah.core.fasting

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hasifofficial.hidayah.core.models.fasting.QadaFast
import com.hasifofficial.hidayah.core.models.fasting.QadaLedger
import com.hasifofficial.hidayah.core.models.fasting.QadaYear
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

/** Where the Qada ledger is kept. `HidayahStore` keeps it in the Room database. */
interface QadaStore {
    fun reconnectIfNeeded(): Boolean
    fun loadQadaLedger(): QadaLedger
    /** Adds the Ramadan or changes its days owed. */
    fun saveQadaYear(hijriYear: Int, owedDays: Int)
    /** Removes a Ramadan and every fast counted against it. */
    fun deleteQadaYear(hijriYear: Int)
    fun insertQadaFast(fast: QadaFast)
    fun deleteQadaFast(id: UUID)
}

/**
 * The Qada fasting domain facade: Ramadan days owed per Hijri year, and the makeup fasts kept
 * against them. One instance per process (in `AppContainer`), shared by the Qada screen and Home.
 */
class QadaFastingManager(
    private val store: QadaStore,
    private val clock: () -> Clock = { Clock.systemDefaultZone() },
) {
    sealed interface LogResult {
        data class Logged(val hijriYear: Int) : LogResult
        /** Every Ramadan is fully made up. */
        data object NothingOwed : LogResult
        /** A fast is already logged on that day. */
        data object AlreadyLogged : LogResult
        data object InFuture : LogResult
    }

    var ledger by mutableStateOf(QadaLedger.EMPTY)
        private set

    /** Bumped each time a fast is logged, so the Qada screen can celebrate one logged from Log a Fast. */
    var fastsLogged by mutableIntStateOf(0)
        private set

    init {
        reload()
    }

    fun reload() {
        store.reconnectIfNeeded()
        ledger = store.loadQadaLedger()
    }

    // region Dates

    val today: LocalDate get() = LocalDate.now(clock())

    /** The newest Ramadan days can be owed for. */
    val latestRamadanYear: Int get() = RamadanCalendar.latestRamadanYear(today)

    val nextRamadanYear: Int get() = latestRamadanYear + 1

    val daysUntilNextRamadan: Int? get() = RamadanCalendar.daysUntilNextRamadan(today)

    /** Past Ramadans not on the ledger yet, newest first. */
    fun availableYears(lookingBack: Int = 30): List<Int> {
        val tracked = ledger.years.map { it.hijriYear }.toSet()
        val latest = latestRamadanYear
        return (0 until lookingBack).map { latest - it }.filter { it !in tracked }
    }

    // endregion

    // region Years

    /**
     * Sets the days owed for a Ramadan, adding it if new. The count is kept between the days
     * already made up and 30, so logged fasts are never orphaned. Setting zero on a year with no
     * fasts removes it.
     */
    fun setOwedDays(days: Int, hijriYear: Int) {
        val existing = ledger.year(hijriYear)
        val clamped = days.coerceAtLeast(existing?.madeUpDays ?: 0).coerceAtMost(QadaYear.MAX_OWED_DAYS)
        if (clamped == 0) {
            if (existing != null) store.deleteQadaYear(hijriYear)
        } else {
            store.saveQadaYear(hijriYear, clamped)
        }
        reload()
    }

    /** Removes a Ramadan and the fasts counted against it. Only call this from an explicit, confirmed user action. */
    fun removeYear(hijriYear: Int) {
        store.deleteQadaYear(hijriYear)
        reload()
    }

    // endregion

    // region Fasts

    fun hasFast(on: LocalDate): Boolean = ledger.fasts.any { it.date == on }

    val hasLoggedToday: Boolean get() = hasFast(today)

    /** Logs a makeup fast on [date], counting it against the oldest Ramadan still owed. */
    fun logFast(date: LocalDate): LogResult {
        if (date.isAfter(today)) return LogResult.InFuture
        if (hasFast(date)) return LogResult.AlreadyLogged
        val year = ledger.yearForNextFast ?: return LogResult.NothingOwed
        store.insertQadaFast(QadaFast(date = date, hijriYear = year))
        reload()
        fastsLogged += 1
        return LogResult.Logged(year)
    }

    fun deleteFast(id: UUID) {
        store.deleteQadaFast(id)
        reload()
    }

    // endregion
}
