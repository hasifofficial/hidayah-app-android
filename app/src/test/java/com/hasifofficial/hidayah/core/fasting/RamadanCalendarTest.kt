package com.hasifofficial.hidayah.core.fasting

import com.hasifofficial.hidayah.support.hijriDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RamadanCalendarTest {
    private val sut = RamadanCalendar

    @Test
    fun latestRamadanYear_should_beLastYear_when_ramadanHasNotStarted() {
        // Arrange
        val date = hijriDate(1447, 8, 15)

        // Act
        val year = sut.latestRamadanYear(date)

        // Assert
        assertEquals(1446, year)
    }

    @Test
    fun latestRamadanYear_should_beThisYear_when_ramadanHasStarted() {
        // Arrange
        val date = hijriDate(1447, 9, 1)

        // Act
        val year = sut.latestRamadanYear(date)

        // Assert
        assertEquals(1447, year)
        assertEquals(1447, sut.latestRamadanYear(hijriDate(1447, 12, 20)))
    }

    @Test
    fun nextRamadanStart_should_beNextYearsRamadan_when_duringRamadan() {
        // Arrange
        val date = hijriDate(1447, 9, 10)

        // Act
        val start = sut.nextRamadanStart(date)

        // Assert
        assertEquals(hijriDate(1448, 9, 1), start)
    }

    @Test
    fun daysUntilNextRamadan_should_countWholeDays() {
        // Arrange
        val date = hijriDate(1448, 9, 1).minusDays(10)

        // Act
        val days = sut.daysUntilNextRamadan(date)

        // Assert
        assertEquals(10, days)
    }

    @Test
    fun hijriYear_should_followUmmAlQura() {
        // Arrange: 1 Ramadan 1447 is 18 February 2026 on Umm al-Qura.
        val date = LocalDate.of(2026, 2, 18)

        // Act
        val year = sut.hijriYear(date)

        // Assert
        assertEquals(1447, year)
        assertEquals(date, sut.nextRamadanStart(date.minusDays(1)))
    }

    @Test
    fun nextRamadanStart_should_beNull_pastTheEndOfTheTable() {
        // Arrange: the Umm al-Qura table ends in 1600 AH.
        val date = hijriDate(1600, 10, 1)

        // Act
        val start = sut.nextRamadanStart(date)

        // Assert
        assertNull(start)
        assertNull(sut.daysUntilNextRamadan(date))
    }
}
