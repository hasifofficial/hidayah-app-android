package com.hasifofficial.hidayah.core.networking

import android.os.Build
import com.hasifofficial.hidayah.BuildConfig
import com.hasifofficial.hidayah.core.models.featureflags.FeatureFlagResponse

/** Hidayah in the Experiments Portal (experiments.hasifofficial.com), which serves the feature flags. */
object ExperimentsPortal {
    const val HOST = "experiments.hasifofficial.com"

    /** The portal app that debug builds read, so flags can be tried there first. */
    const val STAGING_CLIENT_ID = "hx_yf9k4jahyw"

    /** The portal app that release builds (Play testing tracks and the Play Store) read. */
    const val PRODUCTION_CLIENT_ID = "hx_dvqq9qetqn"

    /** Which portal app this build reads, for Settings > Developer. */
    val environmentName: String get() = if (BuildConfig.DEBUG) "Staging" else "Production"

    /** This build's client ID. */
    val clientId: String get() = if (BuildConfig.DEBUG) STAGING_CLIENT_ID else PRODUCTION_CLIENT_ID

    private val sendableVersion = Regex("^\\d{1,6}(\\.\\d{1,6}){0,3}$")

    /**
     * The portal answers 400 to a malformed version, which would cost the app its flags, so a
     * version is only sent when it is plain numbers such as "1.1.0" or "14".
     */
    fun isSendableVersion(version: String): Boolean = sendableVersion.matches(version)
}

sealed class FeatureFlagEndpoints(override val host: String, override val path: String) : Endpoint {
    override val headers: Map<String, String> get() = mapOf("Accept" to "application/json")

    /**
     * Always asks the server, so a change in the portal is picked up on the next refresh instead of
     * whenever the HTTP cache expires. Short timeouts, since What's New waits for it on launch.
     */
    override val useCaches: Boolean get() = false
    override val connectTimeoutMillis: Int get() = 10_000
    override val readTimeoutMillis: Int get() = 10_000

    /**
     * The portal picks each flag's value for this platform, app version, OS version and device (its
     * targeting rules), so the app gets the values that apply. Versions it would reject are left out.
     */
    class GetFeatureFlags(
        appVersion: String,
        osVersion: String,
        deviceId: String? = null,
        clientId: String = ExperimentsPortal.clientId,
    ) : FeatureFlagEndpoints(
        host = ExperimentsPortal.HOST,
        path = portalPath(clientId, appVersion, osVersion, deviceId),
    )

    companion object {
        fun portalPath(clientId: String, appVersion: String, osVersion: String, deviceId: String? = null): String {
            val query = buildList {
                add("platform=android")
                if (ExperimentsPortal.isSendableVersion(appVersion)) add("app_version=$appVersion")
                if (ExperimentsPortal.isSendableVersion(osVersion)) add("os_version=$osVersion")
                if (!deviceId.isNullOrEmpty()) add("device_id=" + java.net.URLEncoder.encode(deviceId, "UTF-8"))
            }
            return "/api/v1/clients/$clientId/flags?" + query.joinToString("&")
        }
    }
}

interface FeatureServiceable {
    suspend fun getFeatureFlags(): FeatureFlagResponse
}

class FeatureService(
    private val apiClient: ApiClient,
    private val appVersion: String = BuildConfig.VERSION_NAME,
    private val osVersion: String = Build.VERSION.RELEASE ?: "",
    private val deviceId: String? = null,
) : FeatureServiceable {
    override suspend fun getFeatureFlags(): FeatureFlagResponse =
        apiClient.request(FeatureFlagEndpoints.GetFeatureFlags(appVersion, osVersion, deviceId), FeatureFlagResponse.serializer())
}

/** Never downloads anything, so the feature flags stay on what is saved (or their defaults). */
class OfflineFeatureService : FeatureServiceable {
    override suspend fun getFeatureFlags(): FeatureFlagResponse = throw RequestException(RequestError.NO_RESPONSE)
}
