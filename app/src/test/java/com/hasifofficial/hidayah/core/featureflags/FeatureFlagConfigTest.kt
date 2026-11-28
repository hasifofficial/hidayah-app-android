package com.hasifofficial.hidayah.core.featureflags

import com.hasifofficial.hidayah.core.models.featureflags.FeatureFlagResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FeatureFlagConfigTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    private fun decode(text: String, appVersion: String = "2.0"): FeatureFlagConfig =
        FeatureFlagConfig.resolve(json.decodeFromString(FeatureFlagResponse.serializer(), text), appVersion)

    private fun file(flags: String, schemaVersion: Int = 1) =
        """{ "schemaVersion": $schemaVersion, "updatedAt": "2026-11-28T00:00:00Z", "flags": [$flags] }"""

    @Test
    fun resolve_should_readTheBackendFile() {
        // Arrange
        val text = file(
            """
            { "key": "isQuranEnabled", "type": "bool", "value": true },
            { "key": "isQadaFastingEnabled", "type": "bool", "value": false }
            """,
        )

        // Act
        val config = decode(text)

        // Assert
        assertEquals("2026-11-28T00:00:00Z", config.updatedAt)
        assertEquals(
            mapOf("isQuranEnabled" to FeatureFlagValue.Bool(true), "isQadaFastingEnabled" to FeatureFlagValue.Bool(false)),
            config.flags,
        )
    }

    @Test
    fun resolve_should_readEveryType() {
        // Arrange
        val text = file(
            """
            { "key": "warningDays", "type": "int", "value": 30 },
            { "key": "holdSeconds", "type": "double", "value": 0.8 },
            { "key": "message", "type": "string", "value": "Salam" },
            { "key": "banner", "type": "json", "value": { "title": "Hi", "items": [1, true, null] } }
            """,
        )

        // Act
        val config = decode(text)

        // Assert
        assertEquals(FeatureFlagValue.IntValue(30), config.flags["warningDays"])
        assertEquals(FeatureFlagValue.DoubleValue(0.8), config.flags["holdSeconds"])
        assertEquals(FeatureFlagValue.StringValue("Salam"), config.flags["message"])
        val banner = (config.flags["banner"] as FeatureFlagValue.Json).value as JsonObject
        assertEquals(JsonPrimitive("Hi"), banner["title"])
        val items = banner["items"] as JsonArray
        assertEquals(1.0, items[0].numberOrNull())
        assertEquals("true", (items[1] as JsonPrimitive).content)
        assertEquals(JsonNull, items[2])
    }

    @Test
    fun resolve_should_dropFlag_when_valueDoesNotMatchType() {
        // Arrange
        val text = file(
            """
            { "key": "isQuranEnabled", "type": "bool", "value": "false" },
            { "key": "warningDays", "type": "int", "value": 2.5 },
            { "key": "isTasbihEnabled", "type": "bool", "value": 1 },
            { "key": "holdSeconds", "type": "double", "value": "0.8" },
            { "key": "message", "type": "string", "value": 5 }
            """,
        )

        // Act
        val config = decode(text)

        // Assert
        assertTrue(config.flags.isEmpty())
    }

    @Test
    fun resolve_should_dropFlag_when_typeIsUnknown() {
        // Arrange
        val text = file(
            """
            { "key": "startsAt", "type": "date", "value": "2027-01-01" },
            { "key": "isQiblaEnabled", "type": "bool", "value": false }
            """,
        )

        // Act
        val config = decode(text)

        // Assert
        assertEquals(mapOf("isQiblaEnabled" to FeatureFlagValue.Bool(false)), config.flags)
    }

    @Test
    fun resolve_should_dropFlag_when_appIsOlderThanMinVersion() {
        // Arrange
        val text = file(
            """
            { "key": "isQadaFastingEnabled", "type": "bool", "value": false, "minVersion": { "android": "2.1" } },
            { "key": "isQiblaEnabled", "type": "bool", "value": false, "minVersion": { "android": "2.0", "ios": "9.0" } }
            """,
        )

        // Act
        val config = decode(text, appVersion = "2.0")

        // Assert
        assertNull(config.flags["isQadaFastingEnabled"])
        assertEquals(FeatureFlagValue.Bool(false), config.flags["isQiblaEnabled"])
    }

    @Test
    fun resolve_should_useAndroidOverride_and_ignoreOtherPlatforms() {
        // Arrange
        val text = file(
            """
            { "key": "isQuranEnabled", "type": "bool", "value": true, "platforms": { "android": { "value": false } } },
            { "key": "isTasbihEnabled", "type": "bool", "value": true, "platforms": { "ios": { "value": false } } }
            """,
        )

        // Act
        val config = decode(text)

        // Assert
        assertEquals(FeatureFlagValue.Bool(false), config.flags["isQuranEnabled"])
        assertEquals(FeatureFlagValue.Bool(true), config.flags["isTasbihEnabled"])
    }

    @Test
    fun resolve_should_ignoreExtraFields() {
        // Arrange
        val text = file("""{ "key": "isQuranEnabled", "type": "bool", "value": false, "description": "Quran", "owner": "admin" }""")

        // Act
        val config = decode(text)

        // Assert
        assertEquals(mapOf("isQuranEnabled" to FeatureFlagValue.Bool(false)), config.flags)
    }

    @Test
    fun resolve_should_rejectFile_when_keyRepeats() {
        // Arrange
        val text = file(
            """
            { "key": "isQuranEnabled", "type": "bool", "value": true },
            { "key": "isQuranEnabled", "type": "bool", "value": false }
            """,
        )

        // Act & Assert
        try {
            decode(text)
            fail("Expected the file to be rejected")
        } catch (e: FeatureFlagConfig.ResolveFailure) {
            assertEquals(FeatureFlagConfig.ResolveFailure.DuplicateKey("isQuranEnabled"), e)
        }
    }

    @Test
    fun resolve_should_rejectFile_when_schemaIsNewer() {
        // Arrange
        val text = file("", schemaVersion = 2)

        // Act & Assert
        try {
            decode(text)
            fail("Expected the file to be rejected")
        } catch (e: FeatureFlagConfig.ResolveFailure) {
            assertEquals(FeatureFlagConfig.ResolveFailure.UnsupportedSchema(2), e)
        }
    }

    @Test
    fun appVersionCompare_should_compareEachPart() {
        assertTrue(AppVersion.compare("2.0", "2.1") < 0)
        assertTrue(AppVersion.compare("2.10", "2.9") > 0)
        assertEquals(0, AppVersion.compare("2", "2.0.0"))
        assertTrue(AppVersion.compare("2.0.1", "2.0") > 0)
    }
}
