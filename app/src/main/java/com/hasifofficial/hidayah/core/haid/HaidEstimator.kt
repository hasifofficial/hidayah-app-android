package com.hasifofficial.hidayah.core.haid

import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.core.models.haid.HaidPeriod
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/*
 * A simple estimate of when the next haid may start, from the cycles she has logged. No ovulation
 * or fertile windows. Follows the iOS `HaidEstimator.swift`; keep the two in step.
 */

data class HaidEstimate(
    /** The most likely first day. */
    val expectedStart: LocalDate,
    /** The window shown: a few days either side of [expectedStart]. */
    val windowStart: LocalDate,
    val windowEnd: LocalDate,
    /** Average days from one haid's start to the next. */
    val cycleLength: Int,
    /** Average length of a haid, in days. */
    val periodLength: Int,
    /** How many cycles the averages came from. */
    val cyclesUsed: Int,
    /** Days since the window ended with no haid logged. Zero until then. */
    val daysLate: Int,
)

/** Her cycle in numbers, from the haid logged since the last nifas. */
data class HaidCycleStats(
    /** Average days from one haid's start to the next. */
    val cycleLength: Int,
    /** Average length of a finished haid, in days. */
    val periodLength: Int,
    val shortestCycle: Int,
    val longestCycle: Int,
    /** How many cycles the numbers came from. */
    val cyclesUsed: Int,
) {
    /** Whether her cycles vary by more than a week. Only meaningful with two or more cycles. */
    val isIrregular: Boolean get() = longestCycle - shortestCycle > HaidEstimator.IRREGULAR_SPREAD_DAYS
}

sealed interface HaidEstimateState {
    data class Available(val estimate: HaidEstimate) : HaidEstimateState

    /** Fewer haid logged than an estimate needs. */
    data class NeedsMorePeriods(val remaining: Int) : HaidEstimateState

    /** After nifas, until enough haid are logged again. */
    data class PausedAfterNifas(val remaining: Int) : HaidEstimateState

    data object Ongoing : HaidEstimateState

    /** The last haid was so long ago that the estimate would mean nothing. */
    data object Stale : HaidEstimateState
}

object HaidEstimator {
    /** Haid needed before an estimate shows (one full cycle between them). */
    const val PERIODS_NEEDED = 2

    /** Cycles averaged, newest first. */
    const val CYCLES_AVERAGED = 6

    /** Cycles outside this are left out: usually a missed log. */
    val plausibleCycleDays = 21..45
    const val NARROW_MARGIN = 2L
    const val WIDE_MARGIN = 4L

    /** Cycles varying by more than this get the wide margin. */
    const val IRREGULAR_SPREAD_DAYS = 7

    /** No estimate once this many cycles have passed with nothing logged. */
    const val STALE_AFTER_CYCLES = 3

    fun estimate(periods: List<HaidPeriod>, rules: HaidRules, today: LocalDate): HaidEstimateState {
        val sorted = periods.sortedBy { it.startDate }
        if (sorted.lastOrNull()?.isOngoing == true) return HaidEstimateState.Ongoing

        val lastNifasIndex = sorted.indexOfLast { it.kind == BleedingKind.NIFAS }
        val haid = haidSinceLastNifas(sorted)

        val last = haid.lastOrNull()
        val lastEnd = last?.endDate
        if (haid.size < PERIODS_NEEDED || last == null || lastEnd == null) {
            val remaining = PERIODS_NEEDED - haid.size
            return if (lastNifasIndex < 0) {
                HaidEstimateState.NeedsMorePeriods(remaining)
            } else {
                HaidEstimateState.PausedAfterNifas(remaining)
            }
        }

        val stats = cycleStats(sorted) ?: return HaidEstimateState.NeedsMorePeriods(1)
        val cycleLength = stats.cycleLength

        if (days(last.startDate, today) > cycleLength * STALE_AFTER_CYCLES) return HaidEstimateState.Stale

        val margin = if (stats.isIrregular) WIDE_MARGIN else NARROW_MARGIN

        // The next haid can't begin before the minimum clean days have passed.
        val earliest = lastEnd.plusDays(rules.minPurityDays + 1L)
        val expected = maxOf(last.startDate.plusDays(cycleLength.toLong()), earliest)
        val windowStart = maxOf(expected.minusDays(margin), earliest)
        val windowEnd = expected.plusDays(margin)

        return HaidEstimateState.Available(
            HaidEstimate(
                expectedStart = expected,
                windowStart = windowStart,
                windowEnd = windowEnd,
                cycleLength = cycleLength,
                periodLength = stats.periodLength,
                cyclesUsed = stats.cyclesUsed,
                daysLate = maxOf(days(windowEnd, today), 0),
            ),
        )
    }

    /**
     * Averages and range of her recent cycles, from the haid since the last nifas. An ongoing haid
     * counts as the start of a cycle. Null until there is one plausible cycle.
     */
    fun cycleStats(periods: List<HaidPeriod>): HaidCycleStats? {
        val haid = haidSinceLastNifas(periods.sortedBy { it.startDate })

        val gaps = haid.zipWithNext { a, b -> days(a.startDate, b.startDate) }
            .filter { it in plausibleCycleDays }
            .takeLast(CYCLES_AVERAGED)
        val lengths = haid.mapNotNull { period -> period.endDate?.let { days(period.startDate, it) + 1 } }
            .takeLast(CYCLES_AVERAGED)
        if (gaps.isEmpty() || lengths.isEmpty()) return null

        return HaidCycleStats(
            cycleLength = roundedAverage(gaps),
            periodLength = roundedAverage(lengths),
            shortestCycle = gaps.min(),
            longestCycle = gaps.max(),
            cyclesUsed = gaps.size,
        )
    }

    /**
     * The day an ongoing haid usually ends: its first day plus her average length, from the
     * finished haid since the last nifas. Null for nifas, with no finished haid to go by, or once
     * that day has passed.
     */
    fun expectedEnd(periods: List<HaidPeriod>, rules: HaidRules, today: LocalDate): LocalDate? {
        val sorted = periods.sortedBy { it.startDate }
        val ongoing = sorted.lastOrNull() ?: return null
        if (!ongoing.isOngoing || ongoing.kind != BleedingKind.HAID) return null

        val lastNifasIndex = sorted.indexOfLast { it.kind == BleedingKind.NIFAS }
        val lengths = sorted.drop(lastNifasIndex + 1)
            .filter { it.kind == BleedingKind.HAID }
            .mapNotNull { period -> period.endDate?.let { days(period.startDate, it) + 1 } }
            .takeLast(CYCLES_AVERAGED)
        if (lengths.isEmpty()) return null

        val length = minOf(roundedAverage(lengths), rules.haidMaxDays)
        val end = ongoing.startDate.plusDays(length - 1L)
        return if (end.isBefore(today)) null else end
    }

    /** The haid after the last nifas, oldest first, from sorted periods. */
    private fun haidSinceLastNifas(sorted: List<HaidPeriod>): List<HaidPeriod> {
        val lastNifasIndex = sorted.indexOfLast { it.kind == BleedingKind.NIFAS }
        return sorted.drop(lastNifasIndex + 1).filter { it.kind == BleedingKind.HAID }
    }

    private fun days(from: LocalDate, to: LocalDate): Int = ChronoUnit.DAYS.between(from, to).toInt()

    private fun roundedAverage(values: List<Int>): Int =
        if (values.isEmpty()) 0 else (values.sum().toDouble() / values.size).roundToInt()
}
