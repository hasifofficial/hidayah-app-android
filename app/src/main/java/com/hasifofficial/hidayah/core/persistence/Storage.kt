package com.hasifofficial.hidayah.core.persistence

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/** Small preferences and flags, backed by SharedPreferences. */
class Storage(context: Context, name: String = "hidayah_preferences") {
    enum class Key {
        selectedRecitation,
        selectedTranslation,
        allowKahfReminder,
        allowTrackerCheerleader,
        trackerCheerState,
        quranArabicFontSize,
        quranShowTranslation,
        quranReadingMode,
        mushafShowsSpread,
        mushafScrollsVertically,
        trackerActiveDayKey,
        trackerStartDayKey,
        trackerDayStartMinutes,
        trackerCategoryOrder,
        homeShortcuts,
        whatsNewLastSeenVersion,
        rakaatLastPrayer,
        rakaatFocusScreen,
        featureFlagConfig,
        prayerSettings,
        prayerTimetable,
        jakimZones,
        prayerNextAlarm,
        prayerExactAlarmDismissed,
        tasbihFreeCountVibrateInterval,
        haidMadhab,
        quranLastRead,
        quranShowNotes,
        quranShowTajweed,
        hisnTranslationLanguage,
        appAppearance,
        mathuratArabicFontSize,
        mathuratShowTranslation,
        mathuratEdition,
        mathuratTranslationLanguage,
        hisnArabicFontSize,
        hisnShowTranslation,
        hasSplitReadingSettings,
        /** In the device-only storage: this phone's ID for the Experiments Portal. */
        deviceId,
        /** In the device-only storage: Settings > Developer shown in a release build. */
        developerMode,
    }

    val prefs: SharedPreferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun contains(key: Key) = prefs.contains(key.name)

    fun getString(key: Key): String? = prefs.getString(key.name, null)
    fun getBoolean(key: Key, default: Boolean): Boolean = prefs.getBoolean(key.name, default)
    fun getInt(key: Key, default: Int): Int = prefs.getInt(key.name, default)
    fun getFloat(key: Key, default: Float): Float = prefs.getFloat(key.name, default)

    fun putString(key: Key, value: String) = prefs.edit { putString(key.name, value) }
    fun putBoolean(key: Key, value: Boolean) = prefs.edit { putBoolean(key.name, value) }
    fun putInt(key: Key, value: Int) = prefs.edit { putInt(key.name, value) }
    fun putFloat(key: Key, value: Float) = prefs.edit { putFloat(key.name, value) }

    fun <T> getObject(key: Key, serializer: KSerializer<T>): T? =
        getString(key)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }

    fun <T> putObject(key: Key, serializer: KSerializer<T>, value: T) =
        putString(key, json.encodeToString(serializer, value))

    fun delete(key: Key) = prefs.edit { remove(key.name) }

    companion object {
        /** Not backed up, so flags like What's New reset on reinstall. Keep in sync with the backup rules XML. */
        const val DEVICE_STATE_FILE = "hidayah_device_state"
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }
    }
}
