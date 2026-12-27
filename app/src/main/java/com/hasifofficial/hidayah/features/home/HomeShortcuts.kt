package com.hasifofficial.hidayah.features.home

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.features.explore.AppFeature

/**
 * The features the user pins as shortcuts on Home, before the "All" tile.
 * Stored as comma-separated [AppFeature.key] values under `Storage.Key.homeShortcuts`.
 */
object HomeShortcuts {
    /** How many shortcuts fit beside the "All" tile on a phone. */
    const val LIMIT = 3

    /** How many can be picked on a wide screen, where fewer than the lower bound would leave the row looking empty. */
    val WIDE_RANGE = 4..6
    val defaults: List<AppFeature> = listOf(AppFeature.QURAN, AppFeature.MATHURAT, AppFeature.TASBIH)

    /**
     * Fills the row on wide screens until the user picks enough for one, in this order. Prayer
     * times and the tracker come last because Today shows them too. Haid is left out: it is
     * private, so it only shows on Home when picked.
     */
    private val extras = listOf(
        AppFeature.QURAN, AppFeature.MATHURAT, AppFeature.TASBIH, AppFeature.HISN, AppFeature.QIBLA,
        AppFeature.RAKAAT, AppFeature.QADA, AppFeature.PRAYER, AppFeature.TRACKER,
    )

    /** The width each tile gets before the row takes one more. */
    private val wideTileWidth = 105.dp
    val tileSpacing = 10.dp

    /**
     * The shortcuts for a row [width] wide, before the "All" tile. A phone shows the first few
     * picked ones.
     */
    fun features(picked: List<AppFeature>, width: Dp, isEnabled: (AppFeature) -> Boolean = { true }): List<AppFeature> {
        val tiles = ((width + tileSpacing) / (wideTileWidth + tileSpacing)).toInt()
        val count = tiles - 1
        if (count <= LIMIT) return picked.filter(isEnabled).take(LIMIT)
        return wideFeatures(picked, isEnabled).take(count)
    }

    /**
     * Every shortcut a wide screen shows: the picked ones, filled up with extras when only a
     * phone's worth is picked.
     */
    fun wideFeatures(picked: List<AppFeature>, isEnabled: (AppFeature) -> Boolean = { true }): List<AppFeature> {
        val shown = picked.filter(isEnabled)
        if (shown.size >= WIDE_RANGE.first) return shown
        return (shown + extras.filter { isEnabled(it) && it !in shown }).take(WIDE_RANGE.last)
    }

    /**
     * The shortcuts in [raw], in order. Unknown or repeated features are dropped (a feature
     * removed in a later version, say), and the result falls back to the defaults when
     * nothing usable is left.
     */
    fun decode(raw: String?): List<AppFeature> {
        val features = mutableListOf<AppFeature>()
        for (value in raw.orEmpty().split(",")) {
            val feature = AppFeature.fromKey(value) ?: continue
            if (feature !in features) features += feature
        }
        val usable = features.take(WIDE_RANGE.last)
        return usable.ifEmpty { defaults }
    }

    fun encode(features: List<AppFeature>): String = features.joinToString(",") { it.key }

    fun load(storage: Storage): List<AppFeature> = decode(storage.getString(Storage.Key.homeShortcuts))

    fun save(storage: Storage, features: List<AppFeature>) = storage.putString(Storage.Key.homeShortcuts, encode(features))
}

/**
 * The saved Home shortcuts as Compose state, updated whenever they change (for example from
 * Settings › Home Shortcuts while Home is behind it).
 */
@Composable
fun rememberHomeShortcuts(storage: Storage): State<List<AppFeature>> {
    val state = remember(storage) { mutableStateOf(HomeShortcuts.load(storage)) }
    DisposableEffect(storage) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == Storage.Key.homeShortcuts.name) state.value = HomeShortcuts.load(storage)
        }
        storage.prefs.registerOnSharedPreferenceChangeListener(listener)
        state.value = HomeShortcuts.load(storage)
        onDispose { storage.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}
