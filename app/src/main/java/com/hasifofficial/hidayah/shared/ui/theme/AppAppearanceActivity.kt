package com.hasifofficial.hidayah.shared.ui.theme

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.view.ContextThemeWrapper
import com.hasifofficial.hidayah.HidayahApplication
import com.hasifofficial.hidayah.core.models.AppAppearance
import com.hasifofficial.hidayah.core.persistence.Storage

/**
 * Keeps an activity to the chosen [AppAppearance]: call [applyTo] from `attachBaseContext`, after
 * `super`, so its resources, Compose, dialogs and the system bars all see the chosen light or dark
 * mode, and [observe] in `onCreate` so a new choice recreates it. Overriding the activity's
 * configuration, rather than only Compose's colours, lets Follow Device go back to the device
 * setting and keeps `values-night` resources in step.
 */
object AppAppearanceActivity {
    fun applyTo(activity: ContextThemeWrapper, base: Context) {
        val storage = (base.applicationContext as? HidayahApplication ?: return).container.storage
        AppAppearance.stored(storage).nightModeOverride(base.resources.configuration)?.let {
            activity.applyOverrideConfiguration(it)
        }
    }

    /** Recreates [activity] when the appearance changes; returns the listener to [stopObserving] with. */
    fun observe(activity: Activity, storage: Storage): SharedPreferences.OnSharedPreferenceChangeListener {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == Storage.Key.appAppearance.name) activity.recreate()
        }
        storage.prefs.registerOnSharedPreferenceChangeListener(listener)
        return listener
    }

    fun stopObserving(storage: Storage, listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        storage.prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }
}
