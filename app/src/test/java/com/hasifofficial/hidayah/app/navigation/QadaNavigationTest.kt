package com.hasifofficial.hidayah.app.navigation

import android.app.Application
import android.net.Uri
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The ways into Qada fasting: Explore and the `qada` deep link. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class QadaNavigationTest {
    @Test
    fun handleDeepLink_should_openQadaFastingFromExplore() {
        // Arrange
        val router = AppRouter()
        router.selectTab(AppTab.TRACKER)
        router.settingsPresented = true

        // Act
        val handled = DeeplinkManager(router).handleDeepLink(Uri.parse("hidayahapp://inAppDeeplink/qada"))

        // Assert
        assertTrue(handled)
        assertEquals(AppTab.HOME, router.selectedTab)
        assertEquals(listOf(AppRoute.Home, AppRoute.Explore, AppRoute.QadaFasting), router.currentStack.toList())
        assertFalse(router.settingsPresented)
    }

    @Test
    fun entries_should_listQadaBeforeTracker() {
        // Act
        val features = AppFeature.entries

        // Assert
        assertEquals(
            listOf(
                AppFeature.QURAN, AppFeature.MATHURAT, AppFeature.TASBIH, AppFeature.QIBLA,
                AppFeature.RAKAAT, AppFeature.QADA, AppFeature.TRACKER,
            ),
            features,
        )
    }

    @Test
    fun open_should_pushQadaFasting() {
        // Arrange
        val router = AppRouter()
        router.push(AppRoute.Explore)

        // Act
        router.open(AppFeature.QADA)

        // Assert
        assertEquals(listOf(AppRoute.Home, AppRoute.Explore, AppRoute.QadaFasting), router.currentStack.toList())
        assertEquals(R.string.qada_header_title, AppFeature.QADA.titleRes)
        assertEquals(R.drawable.illustration_qada, AppFeature.QADA.illustration)
        assertEquals(AppFeature.QADA, AppFeature.fromKey("qada"))
    }

    @Test
    fun illustrations_should_includeTheQadaMoons() {
        assertEquals(R.drawable.illustration_qada_moon, Illustration.qadaMoon)
        assertEquals(R.drawable.illustration_qada_moon_full, Illustration.qadaMoonFull)
    }
}
