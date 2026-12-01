package com.hasifofficial.hidayah.core.rakaat

import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.Prayer

/** A prayer the rakaat counter can follow, with how many rakaat it has. */
sealed interface RakaatPrayer {
    data object Fajr : RakaatPrayer
    data object Dhuhr : RakaatPrayer
    data object Asr : RakaatPrayer
    data object Maghrib : RakaatPrayer
    data object Isha : RakaatPrayer

    /** Any number of rakaat, clamped to [CUSTOM_RANGE], for sunnah, witir and other prayers. */
    data class Custom(val rakaat: Int) : RakaatPrayer

    val rakaatCount: Int
        get() = when (this) {
            Fajr -> 2
            Maghrib -> 3
            Dhuhr, Asr, Isha -> 4
            is Custom -> rakaat.coerceIn(CUSTOM_RANGE)
        }

    /** The rakaat after which you sit for tashahhud: the second (when the prayer is longer) and the last. */
    val tashahhudRakaat: List<Int>
        get() = rakaatCount.let { if (it >= 3) listOf(2, it) else listOf(it) }

    val isCustom: Boolean get() = this is Custom

    /** The prayer this counts; null for Custom. */
    val prayerTime: Prayer?
        get() = when (this) {
            Fajr -> Prayer.FAJR
            Dhuhr -> Prayer.DHUHR
            Asr -> Prayer.ASR
            Maghrib -> Prayer.MAGHRIB
            Isha -> Prayer.ISHA
            is Custom -> null
        }

    @get:StringRes
    val nameRes: Int
        get() = when (this) {
            Fajr -> R.string.rakaat_prayer_fajr
            Dhuhr -> R.string.rakaat_prayer_dhuhr
            Asr -> R.string.rakaat_prayer_asr
            Maghrib -> R.string.rakaat_prayer_maghrib
            Isha -> R.string.rakaat_prayer_isha
            is Custom -> R.string.rakaat_prayer_custom
        }

    /** How it's saved: the prayer's name, or `custom:<rakaat>`. */
    val key: String
        get() = when (this) {
            Fajr -> "fajr"
            Dhuhr -> "dhuhr"
            Asr -> "asr"
            Maghrib -> "maghrib"
            Isha -> "isha"
            is Custom -> "custom:$rakaat"
        }

    companion object {
        val CUSTOM_RANGE = 1..12

        /** The choices offered in the picker, in order. Custom is offered separately with its own stepper. */
        val presets: List<RakaatPrayer> = listOf(Fajr, Dhuhr, Asr, Maghrib, Isha)

        /** The choice for one of the five prayers; null for any other time. */
        fun preset(prayer: Prayer): RakaatPrayer? = presets.firstOrNull { it.prayerTime == prayer }

        fun fromKey(key: String?): RakaatPrayer? {
            if (key == null) return null
            presets.firstOrNull { it.key == key }?.let { return it }
            return key.removePrefix("custom:").takeIf { key.startsWith("custom:") }?.toIntOrNull()?.let { Custom(it.coerceIn(CUSTOM_RANGE)) }
        }
    }
}
