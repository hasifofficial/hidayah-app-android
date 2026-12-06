package com.hasifofficial.hidayah.core.fasting

import java.time.DateTimeException
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

/**
 * Hijri date questions the Qada tracker asks, answered with the Umm al-Qura calendar
 * (java.time's Hijrah chronology). Its table covers 1300–1600 AH; dates outside it give null.
 */
object RamadanCalendar {
    const val RAMADAN_MONTH = 9

    fun hijriYear(date: LocalDate): Int = HijrahDate.from(date).get(ChronoField.YEAR)

    /** The Hijri year when [date] is in Ramadan, otherwise null (also outside the calendar's table). */
    fun ramadanYear(date: LocalDate): Int? = try {
        val hijri = HijrahDate.from(date)
        if (hijri.get(ChronoField.MONTH_OF_YEAR) == RAMADAN_MONTH) hijri.get(ChronoField.YEAR) else null
    } catch (_: DateTimeException) {
        null
    }

    /** The most recent Ramadan that has started by [date]: this Hijri year's once Ramadan begins, otherwise last year's. */
    fun latestRamadanYear(asOf: LocalDate): Int {
        val hijri = HijrahDate.from(asOf)
        val year = hijri.get(ChronoField.YEAR)
        return if (hijri.get(ChronoField.MONTH_OF_YEAR) >= RAMADAN_MONTH) year else year - 1
    }

    /** The first day of the next Ramadan that begins after [date]. */
    fun nextRamadanStart(after: LocalDate): LocalDate? = try {
        LocalDate.from(HijrahDate.of(latestRamadanYear(after) + 1, RAMADAN_MONTH, 1))
    } catch (_: DateTimeException) {
        null
    }

    /** Whole days from [date] to the start of the next Ramadan. */
    fun daysUntilNextRamadan(from: LocalDate): Int? =
        nextRamadanStart(from)?.let { ChronoUnit.DAYS.between(from, it).toInt() }
}
