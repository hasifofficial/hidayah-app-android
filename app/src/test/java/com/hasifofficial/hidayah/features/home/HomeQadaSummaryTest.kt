package com.hasifofficial.hidayah.features.home

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hasifofficial.hidayah.features.home.components.HomeQadaSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "en")
class HomeQadaSummaryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun message_should_countFastsLeft_when_noneMadeUpYet() {
        // Act
        val message = HomeQadaSummary.message(context, remaining = 6, madeUp = 0, owed = 6)

        // Assert
        assertEquals("6 fasts left to make up", message)
    }

    @Test
    fun message_should_addProgress_when_someMadeUp() {
        // Act
        val message = HomeQadaSummary.message(context, remaining = 3, madeUp = 5, owed = 8)

        // Assert
        assertEquals("3 fasts left to make up · 5 of 8 done", message)
    }

    @Test
    fun message_should_beSingular_when_oneFastLeft() {
        // Act
        val message = HomeQadaSummary.message(context, remaining = 1, madeUp = 4, owed = 5)

        // Assert
        assertEquals("1 fast left to make up · 4 of 5 done", message)
    }

    @Test
    fun deadline_should_countDaysUntilRamadan() {
        assertEquals("Ramadan in 72 days", HomeQadaSummary.deadline(context, 72))
        assertEquals("Ramadan starts tomorrow", HomeQadaSummary.deadline(context, 1))
        assertEquals("Ramadan starts today", HomeQadaSummary.deadline(context, 0))
    }

    @Test
    fun isDeadlineNear_should_beTrue_inRamadansLastMonth() {
        assertTrue(HomeQadaSummary.isDeadlineNear(30))
        assertTrue(HomeQadaSummary.isDeadlineNear(5))
        assertFalse(HomeQadaSummary.isDeadlineNear(31))
    }
}
