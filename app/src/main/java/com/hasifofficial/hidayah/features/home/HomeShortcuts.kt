package com.hasifofficial.hidayah.features.home

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.features.explore.AppFeature

/**
 * The features the user pins as shortcuts on Home, before the "All" tile (iOS `HomeShortcuts`).
 * Stored as comma-separated [AppFeature.key] values under `Storage.Key.homeShortcuts`.
 */
object HomeShortcuts {
    /** How many shortcuts fit beside the "All" tile. */
    const val LIMIT = 3
    val defaults: List<AppFeature> = listOf(AppFeature.QURAN, AppFeature.MATHURAT, AppFeature.TASBIH)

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
        val usable = features.take(LIMIT)
        return usable.ifEmpty { defaults }
    }

    fun encode(features: List<AppFeature>): String = features.joinToString(",") { it.key }

    fun load(storage: Storage): List<AppFeature> = decode(storage.getString(Storage.Key.homeShortcuts))

    fun save(storage: Storage, features: List<AppFeature>) = storage.putString(Storage.Key.homeShortcuts, encode(features))
}

/**
 * The saved Home shortcuts as Compose state, updated whenever they change (for example from
 * Settings › Home Shortcuts while Home is behind it), like iOS `@AppStorage`.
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
