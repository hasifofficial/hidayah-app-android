package com.hasifofficial.hidayah.core.featureflags

import com.hasifofficial.hidayah.core.models.featureflags.FeatureFlagResponse
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/** A flag's value, already checked against the type the file declares. */
sealed interface FeatureFlagValue {
    data class Bool(val value: Boolean) : FeatureFlagValue
    data class IntValue(val value: Int) : FeatureFlagValue
    data class DoubleValue(val value: Double) : FeatureFlagValue
    data class StringValue(val value: String) : FeatureFlagValue
    data class Json(val value: JsonElement) : FeatureFlagValue
}

/**
 * The flags from a [FeatureFlagResponse] that apply to this app on Android.
 *
 * A flag is left out, so the app's built-in default applies, when its type is unknown, its value
 * doesn't match its type, or this app is older than its `minVersion.android`. A file with a newer
 * schema or a repeated key is rejected whole, so the last good copy stays in use.
 */
data class FeatureFlagConfig(
    val updatedAt: String?,
    val flags: Map<String, FeatureFlagValue>,
) {
    sealed class ResolveFailure(message: String) : Exception(message) {
        data class UnsupportedSchema(val version: Int) : ResolveFailure("Unsupported schema $version")
        data class DuplicateKey(val key: String) : ResolveFailure("Repeated key $key")
    }

    companion object {
        /** The newest `schemaVersion` this app understands. */
        const val SUPPORTED_SCHEMA_VERSION = 1

        /** The platform name the file uses for this app in `minVersion`, `platforms` and `os`. */
        const val PLATFORM = "android"

        /** Checks [response], keeping the flags that apply to [appVersion] (such as "1.0.0") on Android. */
        fun resolve(response: FeatureFlagResponse, appVersion: String): FeatureFlagConfig {
            if (response.schemaVersion > SUPPORTED_SCHEMA_VERSION) {
                throw ResolveFailure.UnsupportedSchema(response.schemaVersion)
            }

            val flags = mutableMapOf<String, FeatureFlagValue>()
            val seenKeys = mutableSetOf<String>()
            for (flag in response.flags) {
                if (!seenKeys.add(flag.key)) throw ResolveFailure.DuplicateKey(flag.key)

                val minVersion = flag.minVersion?.get(PLATFORM)
                if (minVersion != null && AppVersion.compare(appVersion, minVersion) < 0) continue

                val raw = flag.platforms?.get(PLATFORM)?.value ?: flag.value
                typedValue(raw, flag.type)?.let { flags[flag.key] = it }
            }
            return FeatureFlagConfig(response.updatedAt, flags)
        }

        private fun typedValue(raw: JsonElement, type: String): FeatureFlagValue? = when (type) {
            "bool" -> (raw as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull?.let(FeatureFlagValue::Bool)
            "int" -> raw.numberOrNull()?.toWholeInt()?.let(FeatureFlagValue::IntValue)
            "double" -> raw.numberOrNull()?.let(FeatureFlagValue::DoubleValue)
            "string" -> (raw as? JsonPrimitive)?.takeIf { it.isString }?.content?.let(FeatureFlagValue::StringValue)
            "json" -> FeatureFlagValue.Json(raw)
            else -> null
        }
    }
}

/** A JSON number as a double; null for strings, booleans, null and anything else. */
fun JsonElement.numberOrNull(): Double? {
    val primitive = this as? JsonPrimitive ?: return null
    if (primitive is JsonNull || primitive.isString) return null
    return primitive.content.toDoubleOrNull()
}

/** The whole number this double holds exactly, if it fits in an Int; null for 2.5. */
fun Double.toWholeInt(): Int? {
    if (isNaN() || isInfinite() || this != Math.floor(this)) return null
    if (this < Int.MIN_VALUE || this > Int.MAX_VALUE) return null
    return toInt()
}

/** Dotted version numbers such as "1.0" or "1.0.3". */
object AppVersion {
    /**
     * Compares part by part, so "2.10" is newer than "2.9" and "2" equals "2.0". Parts that
     * aren't numbers count as 0. Negative when [lhs] is older, positive when newer.
     */
    fun compare(lhs: String, rhs: String): Int {
        val left = parts(lhs)
        val right = parts(rhs)
        for (index in 0 until maxOf(left.size, right.size)) {
            val l = left.getOrElse(index) { 0 }
            val r = right.getOrElse(index) { 0 }
            if (l != r) return l.compareTo(r)
        }
        return 0
    }

    private fun parts(version: String): List<Int> = version.split(".").map { it.toIntOrNull() ?: 0 }
}
