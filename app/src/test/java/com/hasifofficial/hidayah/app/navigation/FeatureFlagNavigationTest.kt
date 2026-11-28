package com.hasifofficial.hidayah.app.navigation

import android.app.Application
import android.net.Uri
import com.hasifofficial.hidayah.core.featureflags.FeatureAvailability
import com.hasifofficial.hidayah.features.explore.AppFeature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Features turned off by their flag: the router closes their screens and links ignore them. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class FeatureFlagNavigationTest {
    private val router = AppRouter()

    private fun handle(link: String) = DeeplinkManager(router).handleDeepLink(Uri.parse(link))

    // region AppRouter

    @Test
    fun apply_should_closeScreensOfDisabledFeature() {
        // Arrange
        router.push(AppRoute.Explore)
        router.push(AppRoute.QadaFasting)
        router.stacks.getValue(AppTab.READING).add(AppRoute.QuranList)

        // Act
        router.apply(FeatureAvailability(setOf(AppFeature.QADA)))

        // Assert
        assertEquals(listOf(AppRoute.Home, AppRoute.Explore), router.stacks.getValue(AppTab.HOME).toList())
        assertEquals(listOf(AppRoute.Reading, AppRoute.QuranList), router.stacks.getValue(AppTab.READING).toList())
    }

    @Test
    fun apply_should_leaveHiddenTabForHome() {
        // Arrange
        router.selectTab(AppTab.TRACKER)
        router.push(AppRoute.TrackerCalendar)

        // Act
        router.apply(FeatureAvailability(setOf(AppFeature.TRACKER)))

        // Assert
        assertEquals(AppTab.HOME, router.selectedTab)
        assertEquals(listOf(AppRoute.TrackerList), router.stacks.getValue(AppTab.TRACKER).toList())
    }

    @Test
    fun apply_should_closeTrackerSettings_and_mathuratFocus() {
        // Arrange
        router.presentSettings()
        router.pushSettings(SettingsRoute.TrackerSettings)
        router.pushSettings(SettingsRoute.ManageCategories)
        router.openMathurat(focusOrder = 4)

        // Act
        router.apply(FeatureAvailability(setOf(AppFeature.TRACKER, AppFeature.MATHURAT)))

        // Assert
        assertEquals(listOf(SettingsRoute.Settings), router.settingsStack.toList())
        assertTrue(router.settingsPresented)
        assertNull(router.mathuratFocusOrder)
        assertEquals(listOf(AppRoute.Reading), router.stacks.getValue(AppTab.READING).toList())
        // Reading still shows Quran, so the tab stays.
        assertEquals(AppTab.READING, router.selectedTab)
    }

    @Test
    fun open_should_doNothing_when_featureDisabled() {
        // Arrange
        router.apply(FeatureAvailability(setOf(AppFeature.QIBLA, AppFeature.TRACKER)))

        // Act
        router.open(AppFeature.QIBLA)
        router.open(AppFeature.TRACKER)

        // Assert
        assertEquals(AppTab.HOME, router.selectedTab)
        assertEquals(listOf(AppRoute.Home), router.currentStack.toList())
    }

    @Test
    fun apply_should_keepScreens_when_featureTurnedBackOn() {
        // Arrange
        router.apply(FeatureAvailability(setOf(AppFeature.QIBLA)))

        // Act
        router.apply(FeatureAvailability.ALL)
        router.open(AppFeature.QIBLA)

        // Assert
        assertEquals(listOf(AppRoute.Home, AppRoute.Qibla), router.currentStack.toList())
    }

    // endregion

    // region DeeplinkManager

    @Test
    fun handleDeepLink_should_ignoreLink_when_featureDisabled() {
        // Arrange
        router.apply(FeatureAvailability(setOf(AppFeature.QURAN)))
        router.settingsPresented = true

        // Act
        val handled = handle("hidayahapp://inAppDeeplink/quran/18")

        // Assert
        assertFalse(handled)
        assertEquals(AppTab.HOME, router.selectedTab)
        assertEquals(listOf(AppRoute.Reading), router.stacks.getValue(AppTab.READING).toList())
        assertTrue(router.settingsPresented)
    }

    @Test
    fun handleDeepLink_should_openOtherFeatures_when_oneDisabled() {
        // Arrange
        router.apply(FeatureAvailability(setOf(AppFeature.QURAN)))

        // Act
        val handled = handle("hidayahapp://inAppDeeplink/qada")

        // Assert
        assertTrue(handled)
        assertEquals(listOf(AppRoute.Home, AppRoute.Explore, AppRoute.QadaFasting), router.currentStack.toList())
    }

    @Test
    fun deepLinkFeature_should_matchEveryLink() {
        assertEquals(AppFeature.QURAN, DeeplinkManager.DeepLink.Bookmark.feature)
        assertEquals(AppFeature.QURAN, DeeplinkManager.DeepLink.QuranDetail(18, null).feature)
        assertEquals(AppFeature.TRACKER, DeeplinkManager.DeepLink.Tracker.feature)
        assertEquals(AppFeature.MATHURAT, DeeplinkManager.DeepLink.Mathurat(null).feature)
        assertEquals(AppFeature.QIBLA, DeeplinkManager.DeepLink.Qibla.feature)
        assertEquals(AppFeature.QADA, DeeplinkManager.DeepLink.Qada.feature)
    }

    // endregion
}
