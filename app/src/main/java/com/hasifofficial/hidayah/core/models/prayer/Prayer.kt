package com.hasifofficial.hidayah.core.models.prayer

import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The times of day the prayer times feature shows, in order. */
@Serializable
enum class Prayer(@StringRes val nameRes: Int) {
    @SerialName("fajr") FAJR(R.string.prayer_name_fajr),

    /** The end of Fajr. Shown in the list, but it isn't a prayer. */
    @SerialName("sunrise") SUNRISE(R.string.prayer_name_sunrise),

    /** The start of the sunnah Dhuha time, once the sun is a spear's height up. */
    @SerialName("israk") ISRAK(R.string.prayer_name_israk),
    @SerialName("dhuha") DHUHA(R.string.prayer_name_dhuha),
    @SerialName("dhuhr") DHUHR(R.string.prayer_name_dhuhr),
    @SerialName("asr") ASR(R.string.prayer_name_asr),
    @SerialName("maghrib") MAGHRIB(R.string.prayer_name_maghrib),
    @SerialName("isha") ISHA(R.string.prayer_name_isha);

    val isObligatory: Boolean get() = this in obligatory
    val isSunnah: Boolean get() = this in sunnah

    /** Everything but sunrise can notify. */
    val canNotify: Boolean get() = isObligatory || isSunnah

    companion object {
        /** The five daily prayers. */
        val obligatory = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)

        /** Sunnah prayers, which only notify when asked to. */
        val sunnah = listOf(ISRAK, DHUHA)

        /** Times the user can hide; the five prayers always show. */
        val optional = listOf(SUNRISE, ISRAK, DHUHA)
    }
}
