package com.hasifofficial.hidayah.features.whatsnew

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.compositionLocalOf
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.featureflags.FeatureAvailability
import com.hasifofficial.hidayah.core.featureflags.FeatureFlagConfig
import com.hasifofficial.hidayah.core.featureflags.numberOrNull
import com.hasifofficial.hidayah.core.featureflags.toWholeInt
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.features.explore.AppFeature
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** A page's title or description. */
sealed interface WhatsNewText {
    data class Resource(@StringRes val id: Int) : WhatsNewText

    /** From the config: the text itself, or the name of one of the app's `whats_new_` strings. */
    data class Config(val value: String) : WhatsNewText
}

data class WhatsNewFeature(
    /** Light and dark versions live in drawable-nodpi and drawable-night-nodpi. */
    @DrawableRes val illustration: Int,
    val title: WhatsNewText,
    val body: WhatsNewText,
    /** The main feature the page shows. The page hides while that feature is turned off. */
    val feature: AppFeature? = null,
) {
    constructor(
        @DrawableRes illustration: Int,
        @StringRes titleRes: Int,
        @StringRes bodyRes: Int,
        feature: AppFeature? = null,
    ) : this(illustration, WhatsNewText.Resource(titleRes), WhatsNewText.Resource(bodyRes), feature)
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

    /** This release without the pages of features that are turned off. */
    fun filtered(availability: FeatureAvailability): WhatsNewRelease =
        copy(features = features.filter { page -> page.feature?.let(availability::isEnabled) ?: true })

    companion object {
        val current = WhatsNewRelease(
            version = "1.0",
            features = listOf(
                WhatsNewFeature(R.drawable.whats_new_refresh, R.string.whats_new_android_title, R.string.whats_new_android_body),
                WhatsNewFeature(R.drawable.whats_new_mushaf, R.string.whats_new_mushaf_title, R.string.whats_new_mushaf_body, AppFeature.QURAN),
                WhatsNewFeature(R.drawable.whats_new_mathurat, R.string.whats_new_mathurat_title, R.string.whats_new_mathurat_body, AppFeature.MATHURAT),
                WhatsNewFeature(R.drawable.whats_new_tasbih, R.string.whats_new_tasbih_title, R.string.whats_new_tasbih_body, AppFeature.TASBIH),
                WhatsNewFeature(R.drawable.whats_new_tracker, R.string.whats_new_tracker_title, R.string.whats_new_tracker_body, AppFeature.TRACKER),
                WhatsNewFeature(R.drawable.whats_new_widgets, R.string.whats_new_widgets_title, R.string.whats_new_widgets_body),
                WhatsNewFeature(R.drawable.whats_new_qibla, R.string.whats_new_qibla_title, R.string.whats_new_qibla_body, AppFeature.QIBLA),
                WhatsNewFeature(R.drawable.whats_new_rakaat, R.string.whats_new_rakaat_title, R.string.whats_new_rakaat_body, AppFeature.RAKAAT),
                WhatsNewFeature(R.drawable.whats_new_qada, R.string.whats_new_qada_title, R.string.whats_new_qada_body, AppFeature.QADA),
            ),
        )

        /**
         * The release described by the `whatsNewPagesConfig` feature flag:
         *
         * ```
         * { "version": "2.1",
         *   "pages": [ { "image": "WhatsNewQada", "title": "…", "description": "…",
         *                "position": 1, "os": ["android"] } ] }
         * ```
         *
         * Null when the flag is missing, isn't an object, or has no `version` or `pages`, so the
         * bundled release is used. Pages are sorted by `position` (pages without one go last, in
         * file order). `os` (an array, or one string) limits a page to those platforms; without it
         * the page shows everywhere. A page is also skipped when it is missing its image, title or
         * description, or when its image isn't in this build (see [WhatsNewImages]).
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
                val illustration = page["image"].stringOrNull()?.let(imageFor) ?: return@mapIndexedNotNull null
                val title = page["title"].stringOrNull()?.takeIf { it.isNotEmpty() } ?: return@mapIndexedNotNull null
                val description = page["description"].stringOrNull() ?: return@mapIndexedNotNull null
                if (!isForThisPlatform(page["os"])) return@mapIndexedNotNull null

                val position = page["position"]?.numberOrNull()?.toWholeInt() ?: Int.MAX_VALUE
                Triple(position, offset, WhatsNewFeature(illustration, WhatsNewText.Config(title), WhatsNewText.Config(description)))
            }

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

        private fun JsonElement?.stringOrNull(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content
    }
}

/**
 * The illustrations a What's New config can name. Names are matched with an explicit `when`, so
 * resource shrinking keeps working; a name not listed (an illustration only another platform or a
 * later version has) skips its page.
 */
object WhatsNewImages {
    /**
     * The drawable for [name], given as the drawable name (`whats_new_qada`) or the shared asset
     * name (`WhatsNewQada`).
     */
    @DrawableRes
    fun drawable(name: String): Int? = when (resourceName(name)) {
        "whats_new_refresh" -> R.drawable.whats_new_refresh
        "whats_new_mushaf" -> R.drawable.whats_new_mushaf
        "whats_new_mathurat" -> R.drawable.whats_new_mathurat
        "whats_new_tasbih" -> R.drawable.whats_new_tasbih
        "whats_new_tracker" -> R.drawable.whats_new_tracker
        "whats_new_widgets" -> R.drawable.whats_new_widgets
        "whats_new_qibla" -> R.drawable.whats_new_qibla
        "whats_new_rakaat" -> R.drawable.whats_new_rakaat
        "whats_new_qada" -> R.drawable.whats_new_qada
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

/**
 * The string resource a config text names, when it is one of the app's What's New strings; null
 * means the text is shown as it is. An explicit `when`, never `getIdentifier`.
 */
@StringRes
fun whatsNewStringResource(name: String): Int? = when (name) {
    "whats_new_android_title" -> R.string.whats_new_android_title
    "whats_new_android_body" -> R.string.whats_new_android_body
    "whats_new_mushaf_title" -> R.string.whats_new_mushaf_title
    "whats_new_mushaf_body" -> R.string.whats_new_mushaf_body
    "whats_new_mathurat_title" -> R.string.whats_new_mathurat_title
    "whats_new_mathurat_body" -> R.string.whats_new_mathurat_body
    "whats_new_tasbih_title" -> R.string.whats_new_tasbih_title
    "whats_new_tasbih_body" -> R.string.whats_new_tasbih_body
    "whats_new_tracker_title" -> R.string.whats_new_tracker_title
    "whats_new_tracker_body" -> R.string.whats_new_tracker_body
    "whats_new_widgets_title" -> R.string.whats_new_widgets_title
    "whats_new_widgets_body" -> R.string.whats_new_widgets_body
    "whats_new_qibla_title" -> R.string.whats_new_qibla_title
    "whats_new_qibla_body" -> R.string.whats_new_qibla_body
    "whats_new_rakaat_title" -> R.string.whats_new_rakaat_title
    "whats_new_rakaat_body" -> R.string.whats_new_rakaat_body
    "whats_new_qada_title" -> R.string.whats_new_qada_title
    "whats_new_qada_body" -> R.string.whats_new_qada_body
    else -> null
}

/** The What's New release Settings offers, as the feature flags allow it; null hides the row. `RootScreen` provides it. */
val LocalWhatsNewRelease = compositionLocalOf<WhatsNewRelease?> { WhatsNewRelease.current }
