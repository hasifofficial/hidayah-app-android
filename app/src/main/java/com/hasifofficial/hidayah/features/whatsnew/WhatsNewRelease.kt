package com.hasifofficial.hidayah.features.whatsnew

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.compositionLocalOf
import com.hasifofficial.hidayah.BuildConfig
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.featureflags.FeatureFlagConfig
import com.hasifofficial.hidayah.core.featureflags.numberOrNull
import com.hasifofficial.hidayah.core.featureflags.toWholeInt
import com.hasifofficial.hidayah.core.persistence.Storage
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** A page's title or description. */
sealed interface WhatsNewText {
    data class Resource(@StringRes val id: Int) : WhatsNewText

    /** From the config: the text itself. */
    data class Config(val value: String) : WhatsNewText
}

data class WhatsNewFeature(
    /**
     * Light and dark versions live in drawable-nodpi and drawable-night-nodpi. Null for a config
     * page that only has an image URL.
     */
    @DrawableRes val illustration: Int?,
    val title: WhatsNewText,
    val body: WhatsNewText,
    /** The illustration hosted by the backend, from the config's `imageUrl`. Preferred over [illustration] once it has loaded. */
    val imageUrl: String? = null,
    /** The dark theme version, from `imageUrlDark`. [imageUrl] is used in the dark theme too when it's missing. */
    val darkImageUrl: String? = null,
) {
    /** The hosted illustration to show, if there is one. */
    fun imageUrl(isDark: Boolean): String? = if (isDark) darkImageUrl ?: imageUrl else imageUrl

    constructor(
        @DrawableRes illustration: Int,
        @StringRes titleRes: Int,
        @StringRes bodyRes: Int,
    ) : this(illustration, WhatsNewText.Resource(titleRes), WhatsNewText.Resource(bodyRes))
}

/**
 * A release's What's New pages. Shown once on launch until seen, and
 * from Settings at any time.
 */
data class WhatsNewRelease(
    /** Compared with what the reader last saw, so each release shows once. */
    val version: String,
    val features: List<WhatsNewFeature>,
) {
    fun isUnseen(storage: Storage): Boolean = storage.getString(Storage.Key.whatsNewLastSeenVersion) != version

    fun markSeen(storage: Storage) = storage.putString(Storage.Key.whatsNewLastSeenVersion, version)

    companion object {
        /**
         * Shown when the config has no usable `androidWhatsNewPagesConfig`: one general
         * "performance and bug fixes" page, once per app version.
         */
        val current = WhatsNewRelease(
            version = BuildConfig.VERSION_NAME,
            features = listOf(
                WhatsNewFeature(R.drawable.whats_new_performance, R.string.whats_new_performance_title, R.string.whats_new_performance_body),
            ),
        )

        /**
         * The release described by the `androidWhatsNewPagesConfig` feature flag:
         *
         * ```
         * { "version": "2.1",
         *   "pages": [ { "image": "WhatsNewQada",
         *                "imageUrl": "https://…/whatsnew_qada_light.png",
         *                "imageUrlDark": "https://…/whatsnew_qada_dark.png",
         *                "title": "…", "description": "…",
         *                "position": 1, "os": ["android"] } ] }
         * ```
         *
         * Null, so the fallback page is used, when the flag is missing, isn't an object, has no
         * `version` or `pages`, or lists pages none of which can show. `"pages": []` is kept as an
         * empty release: no What's New. Pages are sorted by `position` (pages without one go last, in
         * file order). `os` (an array, or one string) limits a page to those platforms; without it
         * the page shows everywhere. A page is also skipped when it is missing its title or description,
         * or has no image it can show: neither an `image` in this build (see [WhatsNewImages]) nor an
         * https `imageUrl`.
         *
         * `imageUrl` and `imageUrlDark` are optional and newer than `image`. Builds before them read
         * only `image`, so keep `image` on pages whose illustration is bundled; a page with only
         * `imageUrl` is skipped by those builds.
         */
        fun fromConfig(
            config: JsonElement?,
            imageFor: (String) -> Int? = WhatsNewImages::drawable,
        ): WhatsNewRelease? {
            val root = config as? JsonObject ?: return null
            val version = root["version"].stringOrNull()?.takeIf { it.isNotEmpty() } ?: return null
            val items = root["pages"] as? JsonArray ?: return null

            val pages = items.mapIndexedNotNull { offset, item ->
                val page = item as? JsonObject ?: return@mapIndexedNotNull null
                val title = page["title"].stringOrNull()?.takeIf { it.isNotEmpty() } ?: return@mapIndexedNotNull null
                val description = page["description"].stringOrNull() ?: return@mapIndexedNotNull null
                if (!isForThisPlatform(page["os"])) return@mapIndexedNotNull null

                val illustration = page["image"].stringOrNull()?.let(imageFor)
                val imageUrl = hostedImageUrl(page["imageUrl"])
                if (illustration == null && imageUrl == null) return@mapIndexedNotNull null

                val position = page["position"]?.numberOrNull()?.toWholeInt() ?: Int.MAX_VALUE
                val feature = WhatsNewFeature(
                    illustration = illustration,
                    title = WhatsNewText.Config(title),
                    body = WhatsNewText.Config(description),
                    imageUrl = imageUrl,
                    darkImageUrl = imageUrl?.let { hostedImageUrl(page["imageUrlDark"]) },
                )
                Triple(position, offset, feature)
            }

            if (pages.isEmpty() && items.isNotEmpty()) return null

            return WhatsNewRelease(
                version = version,
                features = pages.sortedWith(compareBy({ it.first }, { it.second })).map { it.third },
            )
        }

        /**
         * Whether a page's `os` value includes Android. Missing means every platform; a value that
         * isn't a string or list of strings matches none.
         */
        private fun isForThisPlatform(os: JsonElement?): Boolean = when (os) {
            null, JsonNull -> true
            is JsonPrimitive -> os.isString && os.content.equals(FeatureFlagConfig.PLATFORM, ignoreCase = true)
            is JsonArray -> os.any { it.stringOrNull()?.equals(FeatureFlagConfig.PLATFORM, ignoreCase = true) == true }
            else -> false
        }

        /** An https URL from the config, or null. */
        internal fun hostedImageUrl(value: JsonElement?): String? {
            val raw = value.stringOrNull()?.trim() ?: return null
            val uri = runCatching { java.net.URI(raw) }.getOrNull() ?: return null
            return raw.takeIf { uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrEmpty() }
        }

        private fun JsonElement?.stringOrNull(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content
    }
}

/**
 * The What's New illustrations bundled in the app. The pages' art is hosted (each config page's
 * `imageUrl`); only the fallback release's page and the placeholder shown while hosted art loads
 * are bundled. Names are matched with an explicit `when`, so resource shrinking keeps working; a
 * name not listed gives null, and the page then needs an `imageUrl` to show.
 */
object WhatsNewImages {
    /** Shown while a page's hosted illustration loads, or if it fails: a phone with skeleton content. */
    @DrawableRes
    val placeholder: Int = R.drawable.whats_new_placeholder

    /**
     * The drawable for [name], given as the drawable name (`whats_new_performance`) or the shared
     * asset name (`WhatsNewPerformance`).
     */
    @DrawableRes
    fun drawable(name: String): Int? = when (resourceName(name)) {
        "whats_new_performance" -> R.drawable.whats_new_performance
        else -> null
    }

    /** "WhatsNewQada" to "whats_new_qada"; names already in that form are kept. */
    private fun resourceName(name: String): String =
        if ('_' in name || name.none(Char::isUpperCase)) {
            name.lowercase()
        } else {
            buildString {
                name.forEachIndexed { index, char ->
                    if (char.isUpperCase() && index > 0) append('_')
                    append(char.lowercaseChar())
                }
            }
        }
}

/** The What's New release Settings offers, as the feature flags allow it; null hides the row. `RootScreen` provides it. */
val LocalWhatsNewRelease = compositionLocalOf<WhatsNewRelease?> { WhatsNewRelease.current }
