package com.hasifofficial.hidayah.core.models

import android.content.res.Configuration
import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.persistence.Storage

/** Whether the app follows the device's light or dark setting or keeps to one of them. Kept under `appAppearance`. */
enum class AppAppearance(val storageValue: String, @StringRes val titleRes: Int, val icon: String) {
    SYSTEM("system", R.string.setting_appearance_system, "circle.lefthalf.filled"),
    LIGHT("light", R.string.setting_appearance_light, "sun.max"),
    DARK("dark", R.string.setting_appearance_dark, "moon"),
    ;

    /**
     * The configuration to lay over the device's so the app keeps to this appearance, or null to
     * follow the device.
     */
    fun nightModeOverride(base: Configuration): Configuration? {
        val night = when (this) {
            SYSTEM -> return null
            LIGHT -> Configuration.UI_MODE_NIGHT_NO
            DARK -> Configuration.UI_MODE_NIGHT_YES
        }
        return Configuration().apply {
            uiMode = (base.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        }
    }

    companion object {
        fun stored(storage: Storage): AppAppearance =
            entries.firstOrNull { it.storageValue == storage.getString(Storage.Key.appAppearance) } ?: SYSTEM

        fun save(storage: Storage, appearance: AppAppearance) =
            storage.putString(Storage.Key.appAppearance, appearance.storageValue)
    }
}
