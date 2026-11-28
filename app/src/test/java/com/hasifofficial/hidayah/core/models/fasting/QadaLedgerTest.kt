package com.hasifofficial.hidayah.core.models.fasting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class QadaLedgerTest {
    private val day = LocalDate.of(2026, 11, 1)

    @Test
    fun init_should_sortYearsOldestFirstAndFastsNewestFirst() {
        // Arrange
        val older = QadaFast(day, 1445)
        val newer = QadaFast(day.plusDays(1), 1445)

        // Act
        val ledger = QadaLedger(mapOf(1446 to 3, 1445 to 4), listOf(older, newer))

        // Assert
        assertEquals(listOf(1445, 1446), ledger.years.map { it.hijriYear })
        assertEquals(listOf(newer, older), ledger.fasts)
    }

    @Test
    fun init_should_countFastsPerYear() {
        // Arrange
        val fasts = listOf(QadaFast(day, 1445), QadaFast(day, 1445), QadaFast(day, 1446))

        // Act
        val ledger = QadaLedger(mapOf(1445 to 2, 1446 to 6), fasts)

        // Assert
        assertEquals(listOf(2, 1), ledger.years.map { it.madeUpDays })
        assertEquals(listOf(0, 5), ledger.years.map { it.remainingDays })
        assertEquals(listOf(true, false), ledger.years.map { it.isComplete })
    }

    @Test
    fun totals_should_sumAcrossYears() {
        // Arrange
        val fasts = listOf(QadaFast(day, 1445))

        // Act
        val ledger = QadaLedger(mapOf(1445 to 2, 1446 to 6), fasts)

        // Assert
        assertEquals(8, ledger.totalOwed)
        assertEquals(1, ledger.totalMadeUp)
        assertEquals(7, ledger.totalRemaining)
        assertEquals(0.125, ledger.progress, 0.0001)
    }

    @Test
    fun yearForNextFast_should_pickOldestYearStillOwed() {
        // Arrange
        val fasts = listOf(QadaFast(day, 1444))

        // Act
        val ledger = QadaLedger(mapOf(1444 to 1, 1445 to 3, 1446 to 2), fasts)

        // Assert
        assertEquals(1445, ledger.yearForNextFast)
    }

    @Test
    fun yearForNextFast_should_beNullWhenEverythingIsMadeUp() {
        // Arrange
        val fasts = listOf(QadaFast(day, 1445))

        // Act
        val ledger = QadaLedger(mapOf(1445 to 1), fasts)

        // Assert
        assertNull(ledger.yearForNextFast)
        assertEquals(1.0, ledger.progress, 0.0)
    }

    @Test
    fun empty_should_haveNoProgress() {
        // Arrange
        val ledger = QadaLedger.EMPTY

        // Act
        val progress = ledger.progress

        // Assert
        assertEquals(0.0, progress, 0.0)
        assertEquals(0, ledger.totalRemaining)
        assertEquals(0.0, QadaYear(hijriYear = 1445, owedDays = 0, madeUpDays = 0).progress, 0.0)
    }
}
