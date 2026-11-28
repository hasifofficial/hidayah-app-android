package com.hasifofficial.hidayah.features.settings.homeshortcuts

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hasifofficial.hidayah.core.featureflags.FeatureAvailability
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.home.HomeShortcuts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** Home shortcuts while the feature flags turn some features off. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class HomeShortcutsViewModelTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var storage: Storage

    @Before
    fun setUp() {
        storage = Storage(context, "HomeShortcutsViewModelTest.${UUID.randomUUID()}")
    }

    @Test
    fun init_should_hideDisabledFeatures() {
        // Arrange
        val availability = FeatureAvailability(setOf(AppFeature.MATHURAT, AppFeature.QADA))

        // Act
        val vm = HomeShortcutsViewModel(storage, availability)

        // Assert
        assertEquals(listOf(AppFeature.QURAN, AppFeature.TASBIH), vm.selected)
        assertEquals(listOf(AppFeature.QIBLA, AppFeature.RAKAAT, AppFeature.TRACKER), vm.available)
        assertTrue(vm.isDefault)
    }

    @Test
    fun save_should_keepDisabledShortcut_forWhenItReturns() {
        // Arrange
        val vm = HomeShortcutsViewModel(storage, FeatureAvailability(setOf(AppFeature.MATHURAT)))

        // Act
        vm.add(AppFeature.QIBLA)

        // Assert
        assertEquals(listOf(AppFeature.QURAN, AppFeature.TASBIH, AppFeature.QIBLA), HomeShortcuts.load(storage))
        assertEquals("quran,tasbih,qibla,mathurat", storage.getString(Storage.Key.homeShortcuts))
    }

    @Test
    fun resetToDefault_should_saveEveryDefault_including_disabledOnes() {
        // Arrange
        HomeShortcuts.save(storage, listOf(AppFeature.QIBLA))
        val vm = HomeShortcutsViewModel(storage, FeatureAvailability(setOf(AppFeature.TASBIH)))

        // Act
        vm.resetToDefault()

        // Assert
        assertEquals(listOf(AppFeature.QURAN, AppFeature.MATHURAT), vm.selected)
        assertEquals(HomeShortcuts.defaults, HomeShortcuts.load(storage))
    }
}
