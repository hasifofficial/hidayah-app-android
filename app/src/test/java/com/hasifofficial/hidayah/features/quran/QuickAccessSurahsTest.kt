package com.hasifofficial.hidayah.features.quran

import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.features.quran.components.QuickAccessSurahs
import com.hasifofficial.hidayah.features.quran.components.quickAccessSurahs
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickAccessSurahsTest {
    private fun json(text: String): JsonElement = Json.parseToJsonElement(text)

    @Test
    fun numbers_should_useDefaults_when_flagMissing() {
        // Act
        val numbers = QuickAccessSurahs.numbers(null)

        // Assert
        assertEquals(listOf(18, 32, 36, 56, 67), numbers)
    }

    @Test
    fun numbers_should_useDefaults_when_flagIsNotAList() {
        // Act
        val numbers = QuickAccessSurahs.numbers(json("""{ "surahs": [1] }"""))

        // Assert
        assertEquals(QuickAccessSurahs.defaultNumbers, numbers)
    }

    @Test
    fun numbers_should_keepOrderFromFlag() {
        // Act
        val numbers = QuickAccessSurahs.numbers(json("[67, 1, 18]"))

        // Assert
        assertEquals(listOf(67, 1, 18), numbers)
    }

    @Test
    fun numbers_should_skipInvalidEntries() {
        // Act
        val numbers = QuickAccessSurahs.numbers(json("""[0, 115, 2.5, "36", 36, 36, null, true]"""))

        // Assert
        assertEquals(listOf(36), numbers)
    }

    @Test
    fun numbers_should_beEmpty_when_flagIsEmptyList() {
        // Act
        val numbers = QuickAccessSurahs.numbers(JsonArray(emptyList()))

        // Assert
        assertTrue(numbers.isEmpty())
    }

    @Test
    fun quickAccessSurahs_should_pickSurahsInGivenOrder() {
        // Arrange
        val surahs = listOf(1, 18, 36, 67).map { SurahListResponse(number = it, englishName = "Surah $it") }

        // Act
        val picked = surahs.quickAccessSurahs(listOf(67, 2, 18))

        // Assert
        assertEquals(listOf(67, 18), picked.map { it.number })
    }
}
