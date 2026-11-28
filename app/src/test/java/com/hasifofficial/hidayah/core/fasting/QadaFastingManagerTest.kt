package com.hasifofficial.hidayah.core.fasting

import com.hasifofficial.hidayah.core.fasting.QadaFastingManager.LogResult
import com.hasifofficial.hidayah.support.InMemoryQadaStore
import com.hasifofficial.hidayah.support.TestClock
import com.hasifofficial.hidayah.support.hijriDate
import com.hasifofficial.hidayah.support.makeQadaManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class QadaFastingManagerTest {
    private lateinit var store: InMemoryQadaStore
    private lateinit var clock: TestClock
    private lateinit var sut: QadaFastingManager

    @Before
    fun setUp() {
        store = InMemoryQadaStore()
        // 15 Shawwal 1447: Ramadan 1447 has just ended.
        clock = TestClock(hijriDate(1447, 10, 15))
        sut = makeQadaManager(store, clock)
    }

    private val today get() = clock.date

    // region Years

    @Test
    fun setOwedDays_should_addYearAndPersistIt() {
        // Act
        sut.setOwedDays(6, 1447)

        // Assert
        assertEquals(listOf(6), sut.ledger.years.map { it.owedDays })
        assertEquals(listOf(1447), store.loadQadaLedger().years.map { it.hijriYear })
    }

    @Test
    fun setOwedDays_should_capAtThirtyDays() {
        // Act
        sut.setOwedDays(45, 1447)

        // Assert
        assertEquals(30, sut.ledger.year(1447)?.owedDays)
    }

    @Test
    fun setOwedDays_should_notGoBelowDaysAlreadyMadeUp() {
        // Arrange
        sut.setOwedDays(5, 1447)
        sut.logFast(today)
        sut.logFast(today.minusDays(1))

        // Act
        sut.setOwedDays(1, 1447)

        // Assert
        assertEquals(2, sut.ledger.year(1447)?.owedDays)
    }

    @Test
    fun setOwedDays_should_removeYear_when_setToZeroWithNoFasts() {
        // Arrange
        sut.setOwedDays(3, 1447)

        // Act
        sut.setOwedDays(0, 1447)

        // Assert
        assertTrue(sut.ledger.years.isEmpty())
    }

    @Test
    fun removeYear_should_deleteItsFasts() {
        // Arrange
        sut.setOwedDays(3, 1446)
        sut.setOwedDays(3, 1447)
        sut.logFast(today)

        // Act
        sut.removeYear(1446)

        // Assert
        assertEquals(listOf(1447), sut.ledger.years.map { it.hijriYear })
        assertTrue(sut.ledger.fasts.isEmpty())
    }

    @Test
    fun availableYears_should_leaveOutTrackedYears() {
        // Arrange
        sut.setOwedDays(2, 1446)

        // Act
        val years = sut.availableYears(lookingBack = 4)

        // Assert
        assertEquals(listOf(1447, 1445, 1444), years)
    }

    @Test
    fun latestRamadanYear_should_followTheClock() {
        // Arrange
        clock.date = hijriDate(1448, 6, 8)

        // Act
        val latest = sut.latestRamadanYear

        // Assert
        assertEquals(1447, latest)
        assertEquals(1448, sut.nextRamadanYear)
        assertNotNull(sut.daysUntilNextRamadan)
    }

    // endregion

    // region Fasts

    @Test
    fun logFast_should_countAgainstOldestYearOwed() {
        // Arrange
        sut.setOwedDays(1, 1446)
        sut.setOwedDays(4, 1447)

        // Act
        val first = sut.logFast(today)
        val second = sut.logFast(today.minusDays(1))

        // Assert
        assertEquals(LogResult.Logged(1446), first)
        assertEquals(LogResult.Logged(1447), second)
        assertEquals(3, sut.ledger.totalRemaining)
        assertTrue(sut.hasLoggedToday)
    }

    @Test
    fun logFast_should_refuseSecondFastOnSameDay() {
        // Arrange
        sut.setOwedDays(4, 1447)
        sut.logFast(today)

        // Act
        val result = sut.logFast(today)

        // Assert
        assertEquals(LogResult.AlreadyLogged, result)
        assertEquals(1, sut.ledger.fasts.size)
    }

    @Test
    fun logFast_should_refuseFutureDay() {
        // Arrange
        sut.setOwedDays(4, 1447)

        // Act
        val result = sut.logFast(today.plusDays(2))

        // Assert
        assertEquals(LogResult.InFuture, result)
        assertTrue(sut.ledger.fasts.isEmpty())
    }

    @Test
    fun logFast_should_refuse_when_nothingIsOwed() {
        // Arrange
        sut.setOwedDays(1, 1447)
        sut.logFast(today)

        // Act
        val result = sut.logFast(today.minusDays(1))

        // Assert
        assertEquals(LogResult.NothingOwed, result)
    }

    @Test
    fun logFast_should_storeTheDay() {
        // Arrange
        sut.setOwedDays(1, 1447)

        // Act
        sut.logFast(today)

        // Assert
        assertEquals(today, sut.ledger.fasts.first().date)
    }

    @Test
    fun deleteFast_should_giveTheDayBack() {
        // Arrange
        sut.setOwedDays(2, 1447)
        sut.logFast(today)
        val id = sut.ledger.fasts[0].id

        // Act
        sut.deleteFast(id)

        // Assert
        assertEquals(2, sut.ledger.totalRemaining)
        assertFalse(sut.hasLoggedToday)
    }

    @Test
    fun init_should_loadSavedLedger() {
        // Arrange
        sut.setOwedDays(3, 1447)
        sut.logFast(today)

        // Act
        val reloaded = makeQadaManager(store, clock)

        // Assert
        assertEquals(sut.ledger, reloaded.ledger)
    }

    // endregion
}
