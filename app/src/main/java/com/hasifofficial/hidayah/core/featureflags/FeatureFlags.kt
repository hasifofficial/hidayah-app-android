package com.hasifofficial.hidayah.core.featureflags

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hasifofficial.hidayah.BuildConfig
import com.hasifofficial.hidayah.core.models.featureflags.FeatureFlagResponse
import com.hasifofficial.hidayah.core.networking.FeatureServiceable
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.quran.components.QuickAccessSurahs
import com.hasifofficial.hidayah.features.whatsnew.WhatsNewRelease
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.serialization.json.JsonElement

/** The flag keys the app reads. Keys in the file that aren't listed here are kept but unused. */
@Suppress("EnumEntryName")
enum class FeatureFlagKey {
    isQuranEnabled,
    isMathuratEnabled,
    isHisnulMuslimEnabled,
    isTasbihEnabled,
    isQiblaEnabled,
    isRakaatTrackerEnabled,
    isQadaFastingEnabled,
    isHaidTrackerEnabled,
    isIstiqamahTrackerEnabled,
    isPrayerTimeEnabled,

    /** Whether the Qibla screen shows its AR button. Off unless the file turns it on; the Qibla flag must be on too. */
    isQiblaAREnabled,

    /** json: the surah numbers in Quran Quick Access, in order, such as `[18, 36, 67]`. `[]` hides the section. */
    quranQuickAccessSurahs,

    /**
     * json: the Android What's New screen, `{ "version": "2.1", "pages": [ { "image", "title",
     * "description", "position", "os" } ] }`. Replaces the bundled pages; `"pages": []` shows no What's New.
     * It has its own key because Android and iOS releases are versioned separately.
     */
    androidWhatsNewPagesConfig,
}

/**
 * The remote feature flags, read from the backend on launch and whenever the app comes back to
 * the foreground.
 *
 * Until the first download finishes it uses the last good file saved on the device; with neither,
 * every flag has its built-in default, so the app works offline. A file that can't be read is
 * ignored and the saved one stays. Turning a feature off only hides it: its data is kept.
 *
 * [values] is Compose snapshot state, so everything read from it recomposes when a download
 * changes it. Main thread only.
 */
class FeatureFlags(
    private val storage: Storage,
    private val service: FeatureServiceable,
    private val appVersion: String = BuildConfig.VERSION_NAME,
) {
    var values by mutableStateOf(loadSaved())
        private set

    private var refreshing: CompletableDeferred<Unit>? = null
    private var hasRefreshed = false

    private fun loadSaved(): Map<String, FeatureFlagValue> {
        val saved = storage.getObject(Storage.Key.featureFlagConfig, FeatureFlagResponse.serializer()) ?: return emptyMap()
        return runCatching { FeatureFlagConfig.resolve(saved, appVersion).flags }.getOrDefault(emptyMap())
    }

    // region Reading

    /** Whether a main feature should show: its flag, or the feature's built-in default when the file doesn't set it. */
    fun isEnabled(feature: AppFeature): Boolean = bool(feature.flagKey.name, default = feature.isEnabledByDefault)

    /** The features the file turns off. */
    val availability: FeatureAvailability
        get() = FeatureAvailability(AppFeature.entries.filterNot(::isEnabled).toSet())

    fun bool(key: String, default: Boolean): Boolean = (values[key] as? FeatureFlagValue.Bool)?.value ?: default

    fun int(key: String, default: Int): Int = (values[key] as? FeatureFlagValue.IntValue)?.value ?: default

    /** Int flags are read as doubles too, so `1` works where `1.0` is meant. */
    fun double(key: String, default: Double): Double = when (val value = values[key]) {
        is FeatureFlagValue.DoubleValue -> value.value
        is FeatureFlagValue.IntValue -> value.value.toDouble()
        else -> default
    }

    fun string(key: String, default: String): String = (values[key] as? FeatureFlagValue.StringValue)?.value ?: default

    fun json(key: String): JsonElement? = (values[key] as? FeatureFlagValue.Json)?.value

    /** The What's New screen to show: the one in the config when it has one, else [fallback]. Null when it has no pages. */
    fun whatsNew(fallback: WhatsNewRelease?): WhatsNewRelease? {
        val release = WhatsNewRelease.fromConfig(json(FeatureFlagKey.androidWhatsNewPagesConfig.name)) ?: fallback
        return release?.takeIf { it.features.isNotEmpty() }
    }

    /** Whether the Qibla screen offers the AR view. */
    val isQiblaAREnabled: Boolean
        get() = bool(FeatureFlagKey.isQiblaAREnabled.name, default = false)

    /** The surahs Quran Quick Access shows, in order. */
    val quickAccessSurahNumbers: List<Int>
        get() = QuickAccessSurahs.numbers(json(FeatureFlagKey.quranQuickAccessSurahs.name))

    // endregion

    // region Refreshing

    /** Downloads the file and applies it. A refresh already running is joined instead of starting another. */
    suspend fun refresh() {
        refreshing?.let {
            it.await()
            return
        }
        val done = CompletableDeferred<Unit>()
        refreshing = done
        try {
            download()
        } finally {
            hasRefreshed = true
            refreshing = null
            done.complete(Unit)
        }
    }

    /**
     * Waits for this process's first download, joining or starting it; returns at once after
     * that, so a recreated activity doesn't download again.
     */
    suspend fun awaitFirstRefresh() {
        if (!hasRefreshed) refresh()
    }

    private suspend fun download() {
        val response: FeatureFlagResponse
        val config: FeatureFlagConfig
        try {
            response = service.getFeatureFlags()
            config = FeatureFlagConfig.resolve(response, appVersion)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        storage.putObject(Storage.Key.featureFlagConfig, FeatureFlagResponse.serializer(), response)
        if (values != config.flags) values = config.flags
    }

    // endregion
}

/** The flag that shows or hides this feature everywhere in the app. */
val AppFeature.flagKey: FeatureFlagKey
    get() = when (this) {
        AppFeature.QURAN -> FeatureFlagKey.isQuranEnabled
        AppFeature.MATHURAT -> FeatureFlagKey.isMathuratEnabled
        AppFeature.HISN -> FeatureFlagKey.isHisnulMuslimEnabled
        AppFeature.TASBIH -> FeatureFlagKey.isTasbihEnabled
        AppFeature.QIBLA -> FeatureFlagKey.isQiblaEnabled
        AppFeature.RAKAAT -> FeatureFlagKey.isRakaatTrackerEnabled
        AppFeature.QADA -> FeatureFlagKey.isQadaFastingEnabled
        AppFeature.HAID -> FeatureFlagKey.isHaidTrackerEnabled
        AppFeature.PRAYER -> FeatureFlagKey.isPrayerTimeEnabled
        AppFeature.TRACKER -> FeatureFlagKey.isIstiqamahTrackerEnabled
    }

/**
 * Whether the feature shows when the config doesn't set its flag (key missing or the wrong type, or
 * no config downloaded yet). Quran, Al-Mathurat and the Istiqamah Tracker are on without the config;
 * Haid & Nifas and Hisnul Muslim stay hidden until the config turns them on.
 */
val AppFeature.isEnabledByDefault: Boolean
    get() = when (this) {
        AppFeature.QURAN, AppFeature.MATHURAT, AppFeature.TRACKER -> true
        AppFeature.HISN, AppFeature.PRAYER, AppFeature.TASBIH, AppFeature.QIBLA, AppFeature.RAKAAT, AppFeature.QADA, AppFeature.HAID -> false
    }
