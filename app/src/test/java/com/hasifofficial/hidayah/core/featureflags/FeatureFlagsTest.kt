package com.hasifofficial.hidayah.core.featureflags

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.featureflags.FeatureFlagResponse
import com.hasifofficial.hidayah.core.networking.FeatureServiceable
import com.hasifofficial.hidayah.core.networking.OfflineFeatureService
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.quran.components.QuickAccessSurahs
import com.hasifofficial.hidayah.features.whatsnew.WhatsNewRelease
import com.hasifofficial.hidayah.features.whatsnew.WhatsNewText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.util.UUID

/** Hands back whatever the test sets, counting requests. */
private class StubFeatureService(json: String) : FeatureServiceable {
    var result: Result<FeatureFlagResponse> = runCatching { response(json) }
    var requestCount = 0
        private set
    /** When set, requests wait for it, so a test can start a second refresh meanwhile. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun getFeatureFlags(): FeatureFlagResponse {
        requestCount += 1
        gate?.await()
        return result.getOrThrow()
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun response(text: String): FeatureFlagResponse = json.decodeFromString(FeatureFlagResponse.serializer(), text)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class FeatureFlagsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var storage: Storage

    @Before
    fun setUp() {
        storage = Storage(context, "FeatureFlagsTest.${UUID.randomUUID()}")
    }

    private fun file(flags: String) = """{ "schemaVersion": 1, "flags": [$flags] }"""

    private fun makeFlags(service: FeatureServiceable) = FeatureFlags(storage, service, appVersion = "2.0")

    @Test
    fun init_should_enableOnlyTheDefaultFeatures_when_nothingDownloadedYet() {
        // Act
        val sut = makeFlags(StubFeatureService(file("")))

        // Assert: Quran, Al-Mathurat and the tracker are on without the config; the rest wait for it.
        assertEquals(listOf(AppFeature.QURAN, AppFeature.MATHURAT, AppFeature.TRACKER), AppFeature.entries.filter(sut::isEnabled))
        assertEquals(
            setOf(AppFeature.TASBIH, AppFeature.QIBLA, AppFeature.RAKAAT, AppFeature.QADA),
            sut.availability.disabled,
        )
    }

    @Test
    fun isEnabled_should_useTheDefault_when_flagHasTheWrongType() = runBlocking {
        // Arrange
        val sut = makeFlags(
            StubFeatureService(
                file(
                    """
                    { "key": "isQuranEnabled", "type": "bool", "value": "no" },
                    { "key": "isQadaFastingEnabled", "type": "bool", "value": 1 }
                    """,
                ),
            ),
        )

        // Act
        sut.refresh()

        // Assert
        assertTrue(sut.isEnabled(AppFeature.QURAN))
        assertFalse(sut.isEnabled(AppFeature.QADA))
    }

    @Test
    fun refresh_should_applyAndSaveTheFile() = runBlocking {
        // Arrange
        val sut = makeFlags(
            StubFeatureService(
                file(
                    """
                    { "key": "isQuranEnabled", "type": "bool", "value": false },
                    { "key": "isQadaFastingEnabled", "type": "bool", "value": true }
                    """,
                ),
            ),
        )

        // Act
        sut.refresh()
        val relaunched = makeFlags(OfflineFeatureService())

        // Assert
        assertFalse(sut.isEnabled(AppFeature.QURAN))
        assertTrue(sut.isEnabled(AppFeature.QADA))
        assertEquals(setOf(AppFeature.QURAN, AppFeature.TASBIH, AppFeature.QIBLA, AppFeature.RAKAAT), sut.availability.disabled)
        assertFalse(relaunched.isEnabled(AppFeature.QURAN))
        assertTrue(relaunched.isEnabled(AppFeature.QADA))
        assertTrue(storage.contains(Storage.Key.featureFlagConfig))
    }

    @Test
    fun refresh_should_keepLastGoodFile_when_downloadFails() = runBlocking {
        // Arrange
        val service = StubFeatureService(file("""{ "key": "isTasbihEnabled", "type": "bool", "value": false }"""))
        val sut = makeFlags(service)
        sut.refresh()

        // Act
        service.result = Result.failure(IOException("offline"))
        sut.refresh()
        service.result = runCatching { StubFeatureService.response("""{ "schemaVersion": 2, "flags": [] }""") }
        sut.refresh()

        // Assert
        assertEquals(3, service.requestCount)
        assertFalse(sut.isEnabled(AppFeature.TASBIH))
        assertFalse(makeFlags(OfflineFeatureService()).isEnabled(AppFeature.TASBIH))
    }

    @Test
    fun refresh_should_turnFeatureBackOn_when_fileChanges() = runBlocking {
        // Arrange
        val service = StubFeatureService(file("""{ "key": "isQuranEnabled", "type": "bool", "value": false }"""))
        val sut = makeFlags(service)
        sut.refresh()

        // Act: the flag is removed, so Quran's default (on) applies again.
        service.result = runCatching { StubFeatureService.response(file("")) }
        sut.refresh()

        // Assert
        assertTrue(sut.isEnabled(AppFeature.QURAN))
    }

    @Test
    fun refresh_should_turnFeatureBackOff_when_flagIsRemoved() = runBlocking {
        // Arrange
        val service = StubFeatureService(file("""{ "key": "isQiblaEnabled", "type": "bool", "value": true }"""))
        val sut = makeFlags(service)
        sut.refresh()

        // Act: Qibla is off without the config.
        service.result = runCatching { StubFeatureService.response(file("")) }
        sut.refresh()

        // Assert
        assertFalse(sut.isEnabled(AppFeature.QIBLA))
    }

    @Test
    fun refresh_should_joinRefreshAlreadyRunning() = runBlocking {
        // Arrange
        val service = StubFeatureService(file("""{ "key": "isQiblaEnabled", "type": "bool", "value": false }"""))
        val gate = CompletableDeferred<Unit>()
        service.gate = gate
        val sut = makeFlags(service)

        // Act
        val first = async { sut.refresh() }
        yield()
        val second = async { sut.awaitFirstRefresh() }
        yield()
        gate.complete(Unit)
        first.await()
        second.await()
        sut.awaitFirstRefresh()

        // Assert
        assertEquals(1, service.requestCount)
        assertFalse(sut.isEnabled(AppFeature.QIBLA))
    }

    @Test
    fun typedReaders_should_returnValue_or_default() = runBlocking {
        // Arrange
        val sut = makeFlags(
            StubFeatureService(
                file(
                    """
                    { "key": "warningDays", "type": "int", "value": 14 },
                    { "key": "holdSeconds", "type": "double", "value": 0.8 },
                    { "key": "message", "type": "string", "value": "Salam" },
                    { "key": "banner", "type": "json", "value": ["a"] }
                    """,
                ),
            ),
        )

        // Act
        sut.refresh()

        // Assert
        assertEquals(14, sut.int("warningDays", default = 30))
        assertEquals(0.8, sut.double("holdSeconds", default = 1.0), 0.0)
        assertEquals(14.0, sut.double("warningDays", default = 1.0), 0.0)
        assertEquals("Salam", sut.string("message", default = ""))
        assertEquals(JsonArray(listOf(JsonPrimitive("a"))), sut.json("banner"))
        assertEquals(30, sut.int("message", default = 30))
        assertEquals("fallback", sut.string("missing", default = "fallback"))
        assertTrue(sut.bool("missing", default = true))
        assertNull(sut.json("message"))
    }

    @Test
    fun flagKey_should_matchTheBackendKeys() {
        // Act
        val keys = AppFeature.entries.map { it.flagKey.name }

        // Assert
        assertEquals(
            listOf(
                "isQuranEnabled",
                "isMathuratEnabled",
                "isTasbihEnabled",
                "isQiblaEnabled",
                "isRakaatTrackerEnabled",
                "isQadaFastingEnabled",
                "isIstiqamahTrackerEnabled",
            ),
            keys,
        )
    }

    @Test
    fun quickAccessSurahNumbers_should_followFlag() = runBlocking {
        // Arrange
        val sut = makeFlags(StubFeatureService(file("""{ "key": "quranQuickAccessSurahs", "type": "json", "value": [36, 67] }""")))
        val before = sut.quickAccessSurahNumbers

        // Act
        sut.refresh()

        // Assert
        assertEquals(QuickAccessSurahs.defaultNumbers, before)
        assertEquals(listOf(36, 67), sut.quickAccessSurahNumbers)
    }

    @Test
    fun whatsNew_should_showTheFallback_when_noFlags() {
        // Arrange
        val sut = makeFlags(OfflineFeatureService())

        // Act
        val release = sut.whatsNew(WhatsNewRelease.current)

        // Assert
        assertEquals(WhatsNewRelease.current, release)
    }

    @Test
    fun whatsNew_should_useConfig_when_present() = runBlocking {
        // Arrange
        val sut = makeFlags(
            StubFeatureService(
                file(
                    """
                    { "key": "androidWhatsNewPagesConfig", "type": "json", "value": {
                      "version": "2.1",
                      "pages": [ { "image": "WhatsNewQada", "title": "Qada", "description": "Track fasts", "position": 1 } ]
                    } }
                    """,
                ),
            ),
        )

        // Act
        sut.refresh()
        val release = sut.whatsNew(WhatsNewRelease.current)

        // Assert
        assertEquals("2.1", release?.version)
        assertEquals(listOf(WhatsNewText.Config("Qada")), release?.features?.map { it.title })
    }

    @Test
    fun whatsNew_should_showTheFallback_when_noConfig() = runBlocking {
        // Arrange
        val sut = makeFlags(StubFeatureService(file("""{ "key": "isQadaFastingEnabled", "type": "bool", "value": false }""")))

        // Act
        sut.refresh()

        // Assert
        assertEquals(WhatsNewRelease.current, sut.whatsNew(WhatsNewRelease.current))
    }

    @Test
    fun whatsNew_should_beNull_when_configHasNoPages() = runBlocking {
        // Arrange
        val sut = makeFlags(
            StubFeatureService(file("""{ "key": "androidWhatsNewPagesConfig", "type": "json", "value": { "version": "2.1", "pages": [] } }""")),
        )

        // Act
        sut.refresh()

        // Assert
        assertNull(sut.whatsNew(WhatsNewRelease.current))
    }

    @Test
    fun whatsNew_should_showTheFallback_when_noConfigPageCanShow() = runBlocking {
        // Arrange
        val sut = makeFlags(
            StubFeatureService(
                file(
                    """
                    { "key": "androidWhatsNewPagesConfig", "type": "json", "value": { "version": "2.1", "pages": [
                      { "image": "WhatsNewWatch", "title": "Watch", "description": "x" },
                      { "image": "WhatsNewQada", "title": "Qada", "description": "x", "os": ["ios"] }
                    ] } }
                    """,
                ),
            ),
        )

        // Act
        sut.refresh()

        // Assert
        assertEquals(WhatsNewRelease.current, sut.whatsNew(WhatsNewRelease.current))
    }

    @Test
    fun refresh_should_readTheBackendFile() = runBlocking {
        // Arrange: a copy of hidayah.hasifofficial.com/experiments/config.json.
        val text = javaClass.classLoader!!.getResource("featureflags/config.json").readText()
        val sut = makeFlags(StubFeatureService(text))

        // Act
        sut.refresh()
        val release = sut.whatsNew(WhatsNewRelease.current)

        // Assert
        assertEquals(FeatureAvailability.ALL, sut.availability)
        assertEquals(listOf(18, 32, 36, 56, 67), sut.quickAccessSurahNumbers)
        assertEquals("2.0", release?.version)
        // Only the Android pages are used; the iOS pages (with the Watch) have their own key.
        assertEquals(
            listOf(
                R.drawable.whats_new_refresh, R.drawable.whats_new_mushaf, R.drawable.whats_new_mathurat,
                R.drawable.whats_new_tasbih, R.drawable.whats_new_tracker, R.drawable.whats_new_widgets,
                R.drawable.whats_new_qibla, R.drawable.whats_new_rakaat, R.drawable.whats_new_qada,
            ),
            release?.features?.map { it.illustration },
        )
    }

    @Test
    fun whatsNew_should_ignoreTheIosPages() = runBlocking {
        // Arrange: only the iOS key is in the file.
        val sut = makeFlags(
            StubFeatureService(file("""{ "key": "iosWhatsNewPagesConfig", "type": "json", "value": { "version": "9.0", "pages": [] } }""")),
        )

        // Act
        sut.refresh()

        // Assert: the bundled release shows.
        assertEquals(WhatsNewRelease.current.version, sut.whatsNew(WhatsNewRelease.current)?.version)
    }
}
