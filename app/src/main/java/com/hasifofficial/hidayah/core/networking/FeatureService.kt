package com.hasifofficial.hidayah.core.networking

import com.hasifofficial.hidayah.BuildConfig
import com.hasifofficial.hidayah.core.models.featureflags.FeatureFlagResponse

sealed class FeatureFlagEndpoints(override val path: String) : Endpoint {
    override val host: String get() = "hidayah.hasifofficial.com"
    override val headers: Map<String, String> get() = mapOf("Accept" to "application/json")

    /**
     * Always asks the server, so a change in the file is picked up on the next refresh instead of
     * whenever the HTTP cache expires. Short timeouts, since What's New waits for it on launch.
     */
    override val useCaches: Boolean get() = false
    override val connectTimeoutMillis: Int get() = 10_000
    override val readTimeoutMillis: Int get() = 10_000

    /**
     * Debug builds read the staging file, so flags can be tried there first; release builds
     * (Play testing tracks and the Play Store) read the live one.
     */
    data object GetFeatureFlags : FeatureFlagEndpoints(
        if (BuildConfig.DEBUG) "/experiments/staging/config.json" else "/experiments/config.json",
    )
}

interface FeatureServiceable {
    suspend fun getFeatureFlags(): FeatureFlagResponse
}

class FeatureService(private val apiClient: ApiClient) : FeatureServiceable {
    override suspend fun getFeatureFlags(): FeatureFlagResponse =
        apiClient.request(FeatureFlagEndpoints.GetFeatureFlags, FeatureFlagResponse.serializer())
}

/** Never downloads anything, so the feature flags stay on what is saved (or their defaults). */
class OfflineFeatureService : FeatureServiceable {
    override suspend fun getFeatureFlags(): FeatureFlagResponse = throw RequestException(RequestError.NO_RESPONSE)
}
