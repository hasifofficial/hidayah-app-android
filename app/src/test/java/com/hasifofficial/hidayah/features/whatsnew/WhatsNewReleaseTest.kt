package com.hasifofficial.hidayah.features.whatsnew

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hasifofficial.hidayah.BuildConfig
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.persistence.Storage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class WhatsNewReleaseTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun config(text: String): JsonElement = Json.parseToJsonElement(text)

    private fun release(text: String): WhatsNewRelease =
        WhatsNewRelease.fromConfig(config(text)) ?: error("Expected a release from $text")

    private val WhatsNewRelease.titles: List<String>
        get() = features.map { (it.title as WhatsNewText.Config).value }

    @Test
    fun current_should_beOnePerformancePage_versionedWithTheApp() {
        // Act
        val release = WhatsNewRelease.current

        // Assert
        assertEquals(BuildConfig.VERSION_NAME, release.version)
        assertEquals(listOf(R.drawable.whats_new_performance), release.features.map { it.illustration })
        assertEquals(WhatsNewText.Resource(R.string.whats_new_performance_title), release.features.single().title)
    }

    @Test
    fun fromConfig_should_beNull_when_noPageCanShow() {
        assertNull(
            WhatsNewRelease.fromConfig(
                config("""{ "version": "2.1", "pages": [ { "image": "WhatsNewWatch", "title": "Watch", "description": "x" } ] }"""),
            ),
        )
    }

    @Test
    fun fromConfig_should_keepAnEmptyRelease_when_pagesIsEmpty() {
        assertEquals(emptyList<WhatsNewFeature>(), WhatsNewRelease.fromConfig(config("""{ "version": "2.1", "pages": [] }"""))?.features)
    }

    @Test
    fun fromConfig_should_readVersionAndPagesSortedByPosition() {
        // Act
        val release = release(
            """
            { "version": "2.1", "pages": [
              { "image": "WhatsNewMushaf", "title": "B", "description": "Second", "position": 2 },
              { "image": "WhatsNewQada", "title": "No position", "description": "Last" },
              { "image": "WhatsNewQibla", "title": "A", "description": "First", "position": 1 }
            ] }
            """,
        )

        // Assert
        assertEquals("2.1", release.version)
        assertEquals(listOf("A", "B", "No position"), release.titles)
        assertEquals(WhatsNewText.Config("First"), release.features.first().body)
        assertEquals(R.drawable.whats_new_qibla, release.features.first().illustration)
    }

    @Test
    fun fromConfig_should_skipIncompletePages() {
        // Act
        val release = release(
            """
            { "version": "2.1", "pages": [
              { "title": "No image", "description": "x" },
              { "image": "WhatsNewFromAFutureVersion", "title": "Unknown image", "description": "x" },
              { "image": "WhatsNewWatch", "title": "Other platform's image", "description": "x" },
              { "image": "WhatsNewQada", "description": "No title" },
              { "image": "WhatsNewQada", "title": "No description" },
              "not a page",
              { "image": "WhatsNewQada", "title": "Kept", "description": "ok", "position": "1" }
            ] }
            """,
        )

        // Assert
        assertEquals(listOf("Kept"), release.titles)
    }

    @Test
    fun fromConfig_should_beNull_when_versionOrPagesMissing() {
        assertNull(WhatsNewRelease.fromConfig(null))
        assertNull(WhatsNewRelease.fromConfig(JsonArray(emptyList())))
        assertNull(WhatsNewRelease.fromConfig(config("""{ "pages": [] }""")))
        assertNull(WhatsNewRelease.fromConfig(config("""{ "version": "", "pages": [] }""")))
        assertNull(WhatsNewRelease.fromConfig(config("""{ "version": "2.1" }""")))
    }

    @Test
    fun fromConfig_should_beShownOncePerVersion() {
        // Arrange
        val storage = Storage(context, "WhatsNewReleaseTest.${UUID.randomUUID()}")
        val first = release("""{ "version": "2.1", "pages": [] }""")
        val next = release("""{ "version": "2.2", "pages": [] }""")

        // Act
        first.markSeen(storage)

        // Assert
        assertFalse(first.isUnseen(storage))
        assertTrue(next.isUnseen(storage))
    }

    @Test
    fun fromConfig_should_keepOnlyPagesForAndroid() {
        // Act
        val release = release(
            """
            { "version": "2.1", "pages": [
              { "image": "WhatsNewQada", "title": "iOS text", "description": "x", "position": 1, "os": ["ios"] },
              { "image": "WhatsNewQada", "title": "Android text", "description": "x", "position": 1, "os": ["android"] },
              { "image": "WhatsNewQibla", "title": "Both", "description": "x", "position": 2, "os": ["iOS", "Android"] },
              { "image": "WhatsNewMushaf", "title": "Everywhere", "description": "x", "position": 3 },
              { "image": "WhatsNewTasbih", "title": "Single string", "description": "x", "position": 4, "os": "android" },
              { "image": "WhatsNewRakaat", "title": "Bad os", "description": "x", "position": 5, "os": 1 },
              { "image": "WhatsNewTracker", "title": "Null os", "description": "x", "position": 6, "os": null }
            ] }
            """,
        )

        // Assert
        assertEquals(listOf("Android text", "Both", "Everywhere", "Single string", "Null os"), release.titles)
    }

    @Test
    fun images_should_acceptSharedAndDrawableNames() {
        assertEquals(R.drawable.whats_new_qada, WhatsNewImages.drawable("WhatsNewQada"))
        assertEquals(R.drawable.whats_new_refresh, WhatsNewImages.drawable("whats_new_refresh"))
        assertEquals(R.drawable.whats_new_widgets, WhatsNewImages.drawable("WhatsNewWidgets"))
        assertNull(WhatsNewImages.drawable("WhatsNewWatch"))
        assertNull(WhatsNewImages.drawable("illustration_quran"))
    }

    @Test
    fun stringResource_should_resolveWhatsNewKeysOnly() {
        assertEquals(R.string.whats_new_qada_title, whatsNewStringResource("whats_new_qada_title"))
        assertNull(whatsNewStringResource("Make Up Missed Fasts"))
    }
}
