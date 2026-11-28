package com.hasifofficial.hidayah.core.networking

import android.app.Application
import com.hasifofficial.hidayah.core.models.featureflags.FeatureFlagResponse
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/** Answers every request with [body], keeping what was asked. */
private class StubConnection(url: URL, private val body: String, private val code: Int = 200) : HttpURLConnection(url) {
    override fun connect() = Unit
    override fun disconnect() = Unit
    override fun usingProxy() = false
    override fun getResponseCode() = code
    override fun getInputStream(): InputStream = body.byteInputStream()
}

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class FeatureServiceTest {
    private var connection: StubConnection? = null

    private fun makeService(body: String, code: Int = 200) = FeatureService(
        ApiClient { url -> StubConnection(url, body, code).also { connection = it } },
    )

    @Test
    fun getFeatureFlags_should_requestConfigFile_withoutHTTPCache() = runBlocking {
        // Arrange
        val sut = makeService(
            """{"schemaVersion":1,"updatedAt":"2026-11-28T00:00:00Z","flags":[{"key":"isQuranEnabled","type":"bool","value":true}]}""",
        )

        // Act
        val response = sut.getFeatureFlags()

        // Assert
        val request = connection!!
        assertEquals("https://hidayah.hasifofficial.com/experiments/config.json", request.url.toString())
        assertEquals("GET", request.requestMethod)
        assertFalse(request.useCaches)
        assertEquals(10_000, request.connectTimeout)
        assertEquals(10_000, request.readTimeout)
        assertEquals("application/json", request.getRequestProperty("Accept"))
        assertEquals(1, response.schemaVersion)
        assertEquals(listOf(FeatureFlagResponse.Flag("isQuranEnabled", "bool", JsonPrimitive(true))), response.flags)
    }

    @Test
    fun getFeatureFlags_should_readOptionalFields() = runBlocking {
        // Arrange
        val sut = makeService(
            """{"schemaVersion":1,"flags":[{"key":"isQadaFastingEnabled","type":"bool","value":true,"minVersion":{"android":"2.1"},"platforms":{"ios":{"value":false}}}]}""",
        )

        // Act
        val flag = sut.getFeatureFlags().flags.first()

        // Assert
        assertEquals(mapOf("android" to "2.1"), flag.minVersion)
        assertEquals(mapOf("ios" to FeatureFlagResponse.PlatformOverride(JsonPrimitive(false))), flag.platforms)
    }

    @Test
    fun getFeatureFlags_should_throw_when_responseIsNotTheFile() = runBlocking {
        // Arrange
        val sut = makeService("<html>Not found</html>")

        // Act & Assert
        try {
            sut.getFeatureFlags()
            fail("Expected an error")
        } catch (e: RequestException) {
            assertEquals(RequestError.DECODE, e.error)
        }
    }

    @Test
    fun getFeatureFlags_should_throw_when_fileIsMissing() = runBlocking {
        // Arrange
        val sut = makeService("Not found", code = 404)

        // Act & Assert
        try {
            sut.getFeatureFlags()
            fail("Expected an error")
        } catch (e: RequestException) {
            assertEquals(RequestError.UNEXPECTED_STATUS_CODE, e.error)
        }
    }
}
