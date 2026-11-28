package com.hasifofficial.hidayah.core.models.fasting

import java.time.LocalDate
import java.util.UUID

/*
 * The Qada fasting ledger: Ramadan days owed per Hijri year, and the makeup fasts kept
 * against them.
 */

/** One makeup fast on [date], counted against the Ramadan of [hijriYear]. */
data class QadaFast(
    val date: LocalDate,
    val hijriYear: Int,
    val id: UUID = UUID.randomUUID(),
)

/** The days owed for one Ramadan and how many have been made up. */
data class QadaYear(
    val hijriYear: Int,
    val owedDays: Int,
    val madeUpDays: Int,
) {
    val remainingDays: Int get() = maxOf(owedDays - madeUpDays, 0)

    val isComplete: Boolean get() = remainingDays == 0

    val progress: Double
        get() = if (owedDays <= 0) 0.0 else minOf(madeUpDays.toDouble() / owedDays, 1.0)

    companion object {
        /** A Ramadan has at most 30 days. */
        const val MAX_OWED_DAYS = 30
    }
}

/** Everything the Qada screen shows, derived from the stored rows. */
class QadaLedger(owedDays: Map<Int, Int>, fasts: List<QadaFast>) {
    /** Oldest Ramadan first. */
    val years: List<QadaYear>

    /** Newest fast first. */
    val fasts: List<QadaFast> = fasts.sortedByDescending { it.date }

    init {
        val madeUp = fasts.groupingBy { it.hijriYear }.eachCount()
        years = owedDays.keys.sorted().map { year ->
            QadaYear(hijriYear = year, owedDays = owedDays[year] ?: 0, madeUpDays = madeUp[year] ?: 0)
        }
    }

    val totalOwed: Int get() = years.sumOf { it.owedDays }

    val totalMadeUp: Int get() = years.sumOf { minOf(it.madeUpDays, it.owedDays) }

    val totalRemaining: Int get() = years.sumOf { it.remainingDays }

    val progress: Double get() = if (totalOwed <= 0) 0.0 else totalMadeUp.toDouble() / totalOwed

    /**
     * The oldest Ramadan with days still owed: a new fast counts against it, so the earliest
     * debts are cleared first.
     */
    val yearForNextFast: Int? get() = years.firstOrNull { !it.isComplete }?.hijriYear

    fun year(hijriYear: Int): QadaYear? = years.firstOrNull { it.hijriYear == hijriYear }

    override fun equals(other: Any?): Boolean = other is QadaLedger && years == other.years && fasts == other.fasts

    override fun hashCode(): Int = 31 * years.hashCode() + fasts.hashCode()

    override fun toString(): String = "QadaLedger(years=$years, fasts=$fasts)"

    companion object {
        val EMPTY = QadaLedger(emptyMap(), emptyList())
    }
}
