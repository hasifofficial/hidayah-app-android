package com.hasifofficial.hidayah.core.models.featureflags

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * The feature flag file as the backend serves it:
 *
 * ```
 * {
 *   "schemaVersion": 1,
 *   "updatedAt": "2026-11-28T00:00:00Z",
 *   "flags": [
 *     { "key": "isQuranEnabled", "type": "bool", "value": true },
 *     { "key": "isQadaFastingEnabled", "type": "bool", "value": true,
 *       "minVersion": { "android": "1.1" },
 *       "platforms": { "ios": { "value": false } } }
 *   ]
 * }
 * ```
 *
 * `FeatureFlagConfig` checks it and keeps the flags that apply here. Fields the app doesn't know
 * are ignored.
 */
@Serializable
data class FeatureFlagResponse(
    val schemaVersion: Int,
    val updatedAt: String? = null,
    val flags: List<Flag>,
) {
    @Serializable
    data class Flag(
        val key: String,
        /** bool, int, double, string or json. */
        val type: String,
        /** Any JSON value, checked against [type] later. */
        val value: JsonElement,
        /** The oldest app version, per platform, the flag applies to. */
        val minVersion: Map<String, String>? = null,
        /** Per-platform values that replace [value]. */
        val platforms: Map<String, PlatformOverride>? = null,
    )

    @Serializable
    data class PlatformOverride(val value: JsonElement)
}
