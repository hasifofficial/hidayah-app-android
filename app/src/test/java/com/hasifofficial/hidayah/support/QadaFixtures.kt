package com.hasifofficial.hidayah.support

import com.hasifofficial.hidayah.core.fasting.QadaFastingManager
import com.hasifofficial.hidayah.core.fasting.QadaStore
import com.hasifofficial.hidayah.core.models.fasting.QadaFast
import com.hasifofficial.hidayah.core.models.fasting.QadaLedger
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.chrono.HijrahDate
import java.util.UUID

/** The Gregorian day of an Umm al-Qura date. */
fun hijriDate(year: Int, month: Int, day: Int): LocalDate = LocalDate.from(HijrahDate.of(year, month, day))

/** A clock fixed at midday UTC on [date], moved by setting [date]. */
class TestClock(var date: LocalDate) {
    fun clock(): Clock = Clock.fixed(date.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
}

/** Keeps the ledger in memory, as the Room store would. */
class InMemoryQadaStore : QadaStore {
    val owedDays = linkedMapOf<Int, Int>()
    val fasts = mutableListOf<QadaFast>()

    override fun reconnectIfNeeded() = true
    override fun loadQadaLedger() = QadaLedger(owedDays.toMap(), fasts.toList())
    override fun saveQadaYear(hijriYear: Int, owedDays: Int) {
        this.owedDays[hijriYear] = owedDays
    }
    override fun deleteQadaYear(hijriYear: Int) {
        owedDays.remove(hijriYear)
        fasts.removeAll { it.hijriYear == hijriYear }
    }
    override fun insertQadaFast(fast: QadaFast) {
        fasts += fast
    }
    override fun deleteQadaFast(id: UUID) {
        fasts.removeAll { it.id == id }
    }
}

fun makeQadaManager(store: QadaStore = InMemoryQadaStore(), clock: TestClock) =
    QadaFastingManager(store, clock = clock::clock)
