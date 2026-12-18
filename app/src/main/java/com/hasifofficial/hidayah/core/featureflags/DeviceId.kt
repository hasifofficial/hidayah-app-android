package com.hasifofficial.hidayah.core.featureflags

import com.hasifofficial.hidayah.BuildConfig
import com.hasifofficial.hidayah.core.persistence.Storage
import java.util.UUID

/**
 * This phone's ID for the Experiments Portal, so a flag's targeting rules can whitelist testers'
 * phones. A random ID made on first use and kept in the device-only storage, which is never backed
 * up, so a restore can't give two phones the same ID. It changes when the app is reinstalled or its
 * data is cleared. Shown in Settings > Developer, to copy into a whitelist.
 */
object DeviceId {
    fun get(deviceStorage: Storage): String =
        deviceStorage.getString(Storage.Key.deviceId)
            ?: UUID.randomUUID().toString().also { deviceStorage.putString(Storage.Key.deviceId, it) }
}

/**
 * The hidden Developer section in Settings: always shown in debug builds; in release builds,
 * tapping the version 10 times shows or hides it.
 */
object DeveloperMode {
    const val TAPS_TO_TOGGLE = 10

    /** Taps further apart than this start the count again. */
    const val MAX_TAP_GAP_MILLIS = 1_500L

    val isAlwaysOn: Boolean get() = BuildConfig.DEBUG

    fun isOn(deviceStorage: Storage): Boolean = deviceStorage.getBoolean(Storage.Key.developerMode, false)

    fun set(deviceStorage: Storage, on: Boolean) = deviceStorage.putBoolean(Storage.Key.developerMode, on)
}
