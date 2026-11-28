package com.hasifofficial.hidayah.core.featureflags

import com.hasifofficial.hidayah.app.navigation.AppRoute
import com.hasifofficial.hidayah.app.navigation.AppTab
import com.hasifofficial.hidayah.app.navigation.SettingsRoute
import com.hasifofficial.hidayah.features.explore.AppFeature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class FeatureAvailabilityTest {
    @Test
    fun all_should_showEveryTabAndFeature() {
        // Arrange
        val sut = FeatureAvailability.ALL

        // Act & Assert
        assertEquals(AppTab.entries, sut.visibleTabs)
        assertEquals(AppFeature.entries, sut.exploreFeatures)
    }

    @Test
    fun visibleTabs_should_hideTracker_when_trackerOff() {
        // Arrange
        val sut = FeatureAvailability(setOf(AppFeature.TRACKER))

        // Act & Assert
        assertEquals(listOf(AppTab.HOME, AppTab.READING, AppTab.SEARCH), sut.visibleTabs)
        assertFalse(AppFeature.TRACKER in sut.exploreFeatures)
    }

    @Test
    fun visibleTabs_should_keepReading_when_onlyQuranOff() {
        // Arrange
        val sut = FeatureAvailability(setOf(AppFeature.QURAN))

        // Act & Assert
        assertEquals(AppTab.entries, sut.visibleTabs)
    }

    @Test
    fun visibleTabs_should_hideReadingAndSearch_when_quranAndMathuratOff() {
        // Arrange
        val sut = FeatureAvailability(setOf(AppFeature.QURAN, AppFeature.MATHURAT))

        // Act & Assert
        assertEquals(listOf(AppTab.HOME, AppTab.TRACKER), sut.visibleTabs)
    }

    @Test
    fun allowedPrefix_should_cutPathAtFirstDisabledScreen() {
        // Arrange
        val sut = FeatureAvailability(setOf(AppFeature.QADA))
        val path = listOf(AppRoute.Home, AppRoute.Explore, AppRoute.QadaFasting, AppRoute.Qibla)

        // Act
        val allowed = sut.allowedPrefix(path)

        // Assert
        assertEquals(listOf(AppRoute.Home, AppRoute.Explore), allowed)
    }

    @Test
    fun routeFeature_should_groupQuranAndTrackerScreens() {
        assertNull(AppRoute.Explore.feature)
        assertNull(AppRoute.TrackerList.feature)
        assertEquals(AppFeature.QURAN, AppRoute.BookmarkList.feature)
        assertEquals(AppFeature.QURAN, AppRoute.SurahDetail(1, null, null).feature)
        assertEquals(AppFeature.TRACKER, AppRoute.TrackerDay("2026-11-28").feature)
        assertEquals(AppFeature.QADA, AppRoute.QadaFasting.feature)
        assertEquals(AppFeature.RAKAAT, AppRoute.Rakaat.feature)
        assertEquals(AppFeature.TRACKER, SettingsRoute.ManageCategories.feature)
        assertNull(SettingsRoute.HomeShortcuts.feature)
    }
}
