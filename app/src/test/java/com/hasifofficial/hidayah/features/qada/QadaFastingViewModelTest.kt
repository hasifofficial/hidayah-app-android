package com.hasifofficial.hidayah.features.qada

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hasifofficial.hidayah.core.fasting.QadaFastingManager
import com.hasifofficial.hidayah.core.models.fasting.QadaYear
import com.hasifofficial.hidayah.support.InMemoryQadaStore
import com.hasifofficial.hidayah.support.TestClock
import com.hasifofficial.hidayah.support.hijriDate
import com.hasifofficial.hidayah.support.makeQadaManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "en")
class QadaFastingViewModelTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var store: InMemoryQadaStore
    private lateinit var clock: TestClock
    private lateinit var manager: QadaFastingManager
    private lateinit var sut: QadaFastingViewModel

    @Before
    fun setUp() {
        store = InMemoryQadaStore()
        clock = TestClock(hijriDate(1447, 10, 15))
        manager = makeQadaManager(store, clock)
        sut = QadaFastingViewModel(manager, context, locale = { Locale.ENGLISH })
    }

    private val today get() = clock.date

    @Test
    fun isEmpty_should_beTrue_when_noYearsAdded() {
        // Act
        val isEmpty = sut.isEmpty

        // Assert
        assertTrue(isEmpty)
        assertFalse(sut.isAllMadeUp)
        assertFalse(sut.canLogFast)
    }

    @Test
    fun summaryText_should_describeProgress() {
        // Arrange
        manager.setOwedDays(4, 1447)
        manager.logFast(today)

        // Assert
        assertEquals("1 of 4 made up", sut.summaryText)
        assertEquals("3", sut.remainingCount)
    }

    @Test
    fun logFast_should_returnErrorForDuplicateDay() {
        // Arrange
        manager.setOwedDays(4, 1447)
        sut.logFast(today)

        // Act
        val error = sut.logFast(today)

        // Assert
        assertEquals("You've already logged a fast on this day.", error)
    }

    @Test
    fun logFast_should_returnErrorForFutureDay() {
        // Arrange
        manager.setOwedDays(4, 1447)

        // Act
        val error = sut.logFast(today.plusDays(3))

        // Assert
        assertEquals("You can't log a fast for a day that hasn't come yet.", error)
    }

    @Test
    fun confirmFastRemoval_should_deletePendingFast() {
        // Arrange
        manager.setOwedDays(2, 1447)
        manager.logFast(today)
        sut.fastPendingRemoval = sut.ledger.fasts.first()

        // Act
        sut.confirmFastRemoval()

        // Assert
        assertTrue(sut.ledger.fasts.isEmpty())
        assertNull(sut.fastPendingRemoval)
    }

    @Test
    fun deadline_should_nameNextRamadan() {
        // Arrange
        clock.date = hijriDate(1448, 9, 1).minusDays(1)

        // Act
        val deadline = sut.deadline

        // Assert
        assertEquals(QadaFastingViewModel.Deadline("Ramadan 1448 begins", "tomorrow"), deadline)
    }

    @Test
    fun deadline_should_countDays_when_ramadanIsWeeksAway() {
        // Arrange
        clock.date = hijriDate(1448, 9, 1).minusDays(72)

        // Act
        val deadline = sut.deadline

        // Assert
        assertEquals("in 72 days", deadline?.countdown)
    }

    @Test
    fun formatting_should_useLocalizedText() {
        // Arrange
        val year = QadaYear(hijriYear = 1446, owedDays = 5, madeUpDays = 2)

        // Assert
        assertEquals("Ramadan 1446", sut.yearTitle(1446))
        assertEquals("2 of 5 made up", sut.yearDetail(year))
        assertEquals("Complete", sut.yearDetail(QadaYear(hijriYear = 1446, owedDays = 2, madeUpDays = 2)))
        assertEquals("1 day", QadaFastingViewModel.daysText(context, 1))
        assertEquals("6 days", QadaFastingViewModel.daysText(context, 6))
    }

    @Test
    fun addableYears_should_excludeTrackedYears() {
        // Arrange
        manager.setOwedDays(3, 1447)

        // Act
        val years = sut.addableYears

        // Assert
        assertEquals(1446, years.first())
        assertFalse(years.contains(1447))
        assertTrue(sut.canAddYear)
    }

    @Test
    fun logFast_should_celebrateWithToast() {
        // Arrange
        manager.setOwedDays(3, 1447)

        // Act
        sut.logFast(today)

        // Assert
        assertEquals(1, sut.celebration)
        assertEquals("Taqabbal Allahu minna wa minkum", sut.toast)
    }

    @Test
    fun logFast_should_celebrateCompletion_when_lastDayIsMadeUp() {
        // Arrange
        manager.setOwedDays(1, 1447)

        // Act
        sut.logFast(today)

        // Assert
        assertEquals("Every fast made up. Alhamdulillah!", sut.toast)
        assertEquals("All made up, alhamdulillah", sut.heroSummary)
        assertEquals(1.0, sut.moonPhase, 0.0)
    }

    @Test
    fun logFast_should_notCelebrate_when_refused() {
        // Arrange
        manager.setOwedDays(1, 1447)

        // Act
        sut.logFast(today.plusDays(1))

        // Assert
        assertEquals(0, sut.celebration)
        assertNull(sut.toast)
    }

    @Test
    fun moonPhase_should_followProgress() {
        // Arrange
        manager.setOwedDays(2, 1446)
        manager.setOwedDays(2, 1447)
        manager.logFast(today)

        // Assert
        assertEquals(0.25, sut.moonPhase, 0.0001)
        assertEquals(1446, sut.nextYear)
    }

    @Test
    fun remainingLabel_should_beSingular_when_oneDayLeft() {
        // Arrange
        manager.setOwedDays(2, 1447)
        manager.logFast(today)

        // Assert
        assertEquals("day left", sut.remainingLabel)
    }

    @Test
    fun fastSections_should_groupByMonthNewestFirst() {
        // Arrange
        clock.date = LocalDate.of(2026, 11, 20)
        manager.setOwedDays(5, 1447)
        manager.logFast(LocalDate.of(2026, 11, 3))
        manager.logFast(LocalDate.of(2026, 10, 28))
        manager.logFast(LocalDate.of(2026, 11, 1))

        // Act
        val sections = sut.fastSections

        // Assert
        assertEquals(listOf("November 2026", "October 2026"), sections.map { it.title })
        assertEquals(listOf(2, 1), sections.map { it.fasts.size })
        assertEquals("3", sut.dayBadge(sections[0].fasts[0]).day)
        assertEquals("Tue", sut.dayBadge(sections[0].fasts[0]).weekday)
    }

    @Test
    fun showsAddMenu_should_hide_when_ledgerIsEmpty() {
        // Act
        val shows = sut.showsAddMenu

        // Assert
        assertFalse(shows)
    }

    @Test
    fun showsAddMenu_should_offerBothActions_when_daysAreOwed() {
        // Arrange
        manager.setOwedDays(3, 1447)

        // Assert
        assertTrue(sut.showsAddMenu)
        assertTrue(sut.canLogFast)
        assertTrue(sut.canAddYear)
    }

    @Test
    fun canLogFast_should_beFalse_when_everythingIsMadeUp() {
        // Arrange
        manager.setOwedDays(1, 1447)
        manager.logFast(today)

        // Assert
        assertFalse(sut.canLogFast)
        assertTrue(sut.showsAddMenu)
    }

    @Test
    fun suggestedLogDate_should_beToday_until_todayIsLogged() {
        // Arrange
        manager.setOwedDays(3, 1447)

        // Assert
        assertEquals(today, sut.suggestedLogDate)

        // Act
        manager.logFast(today)

        // Assert
        assertEquals(today.minusDays(1), sut.suggestedLogDate)
    }
}
