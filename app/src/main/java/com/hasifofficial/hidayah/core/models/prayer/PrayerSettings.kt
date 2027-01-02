package com.hasifofficial.hidayah.core.models.prayer

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.prayer.JakimZoneList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.roundToLong

/** Where the prayer times are for. Make one with [PrayerPlace.at]. */
@Serializable
data class PrayerPlace(
    val name: String,
    /** "Selangor, Malaysia", to tell search results apart. */
    val region: String? = null,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
) {
    companion object {
        /** A place with its coordinates rounded (see [rounded]). */
        fun at(name: String, region: String? = null, latitude: Double, longitude: Double, timeZoneId: String) =
            PrayerPlace(name, region, rounded(latitude), rounded(longitude), timeZoneId)

        /**
         * A coordinate to about a kilometre: close enough for prayer times, without telling the
         * prayer times service exactly where the user is.
         */
        fun rounded(coordinate: Double): Double = (coordinate * 100).roundToLong() / 100.0
    }
}

/** How the place is chosen. */
@Serializable
enum class PrayerPlaceMode {
    /** Follows the device. */
    @SerialName("automatic") AUTOMATIC,

    /** A place the user picked. */
    @SerialName("manual") MANUAL,
}

/** When Asr begins. [id] is the API's `school`. */
@Serializable
enum class AsrMethod(val id: Int, @StringRes val titleRes: Int) {
    /** Shafi'i, Maliki and Hanbali. */
    @SerialName("standard") STANDARD(0, R.string.prayer_asr_standard),
    @SerialName("hanafi") HANAFI(1, R.string.prayer_asr_hanafi),
}

/**
 * How Fajr and Isha are found where the night is too short for twilight to end. [id] is the
 * API's `latitudeAdjustmentMethod`.
 */
@Serializable
enum class HighLatitudeRule(val id: Int, @StringRes val titleRes: Int) {
    @SerialName("middleOfNight") MIDDLE_OF_NIGHT(1, R.string.prayer_latitude_middle),
    @SerialName("seventhOfNight") SEVENTH_OF_NIGHT(2, R.string.prayer_latitude_seventh),
    @SerialName("angleBased") ANGLE_BASED(3, R.string.prayer_latitude_angle),
}

/** An authority's way of working out prayer times, as the Aladhan API numbers them. The names are the authorities' own, so they aren't localized. */
data class PrayerCalculationMethod(val id: Int, val name: String) {
    companion object {
        const val JAKIM_ID = 17
        const val MUIS_ID = 11
        const val KEMENAG_ID = 20

        val all = listOf(
            PrayerCalculationMethod(JAKIM_ID, "Jabatan Kemajuan Islam Malaysia (JAKIM)"),
            PrayerCalculationMethod(MUIS_ID, "Majlis Ugama Islam Singapura"),
            PrayerCalculationMethod(KEMENAG_ID, "Kementerian Agama Republik Indonesia"),
            PrayerCalculationMethod(3, "Muslim World League"),
            PrayerCalculationMethod(4, "Umm Al-Qura University, Makkah"),
            PrayerCalculationMethod(5, "Egyptian General Authority of Survey"),
            PrayerCalculationMethod(1, "University of Islamic Sciences, Karachi"),
            PrayerCalculationMethod(2, "Islamic Society of North America"),
            PrayerCalculationMethod(15, "Moonsighting Committee Worldwide"),
            PrayerCalculationMethod(8, "Gulf Region"),
            PrayerCalculationMethod(16, "Dubai"),
            PrayerCalculationMethod(9, "Kuwait"),
            PrayerCalculationMethod(10, "Qatar"),
            PrayerCalculationMethod(23, "Ministry of Awqaf, Jordan"),
            PrayerCalculationMethod(13, "Diyanet İşleri Başkanlığı, Turkey"),
            PrayerCalculationMethod(18, "Tunisia"),
            PrayerCalculationMethod(19, "Algeria"),
            PrayerCalculationMethod(21, "Morocco"),
            PrayerCalculationMethod(12, "Union Organization Islamic de France"),
            PrayerCalculationMethod(22, "Comunidade Islamica de Lisboa"),
            PrayerCalculationMethod(14, "Spiritual Administration of Muslims of Russia"),
            PrayerCalculationMethod(7, "Institute of Geophysics, University of Tehran"),
            PrayerCalculationMethod(0, "Shia Ithna-Ashari, Leva Institute, Qum"),
        )

        fun name(id: Int): String? = all.firstOrNull { it.id == id }?.name
    }
}

/**
 * What plays when a prayer begins.
 *
 * The recordings are the azan's opening, which every prayer shares. To add one, put
 * `azan_<name>.m4a` in `res/raw` (and `azan_<name>_fajr.m4a` beside it if Fajr's differs) and name
 * them here. Android fixes a notification channel's sound when the channel is created, so never
 * change the recording behind a [key] that has shipped: give it a new key.
 */
@Serializable
enum class AzanSound(
    val key: String,
    @StringRes val titleRes: Int,
    val isRecording: Boolean,
    @RawRes private val recording: Int? = null,
    @RawRes private val fajrRecording: Int? = null,
) {
    /** The phone's notification sound. */
    @SerialName("system") SYSTEM("system", R.string.prayer_azan_system, isRecording = false),
    @SerialName("silent") SILENT("silent", R.string.prayer_azan_silent, isRecording = false),
    @SerialName("mishary1") MISHARY_1("mishary1", R.string.prayer_azan_mishary1, isRecording = true, recording = R.raw.azan_mishary1),
    @SerialName("mishary2") MISHARY_2("mishary2", R.string.prayer_azan_mishary2, isRecording = true, recording = R.raw.azan_mishary2),
    @SerialName("mishary3") MISHARY_3("mishary3", R.string.prayer_azan_mishary3, isRecording = true, recording = R.raw.azan_mishary3),
    @SerialName("nafees") NAFEES("nafees", R.string.prayer_azan_nafees, isRecording = true, recording = R.raw.azan_nafees),
    @SerialName("ozcan") OZCAN("ozcan", R.string.prayer_azan_ozcan, isRecording = true, recording = R.raw.azan_ozcan),
    @SerialName("zahrani") ZAHRANI("zahrani", R.string.prayer_azan_zahrani, isRecording = true, recording = R.raw.azan_zahrani);

    val isAvailable: Boolean get() = !isRecording || recording != null

    /** Whether Fajr has its own recording. */
    val hasFajrRecording: Boolean get() = fajrRecording != null

    /** The recording for [prayer]: Fajr's own when there is one, else the usual one. */
    @RawRes
    fun recording(prayer: Prayer): Int? = if (prayer == Prayer.FAJR) fajrRecording ?: recording else recording
}

/** The user's prayer time choices. */
@Serializable
data class PrayerSettings(
    val placeMode: PrayerPlaceMode? = null,
    /** Null until the user sets a place up. */
    val place: PrayerPlace? = null,
    /** The API's method id; null lets the API pick the authority nearest to the place. */
    val methodId: Int? = null,
    /** The JAKIM zone the user chose; null finds it from the place. */
    val jakimZone: String? = null,
    /** The [JakimZoneList.version] that [jakimZone] is a code from; null is 1, before JAKIM reassigned its codes. */
    val jakimZoneList: Int? = null,
    /** The Kemenag city the user chose; null finds it from the place. */
    val kemenagCity: String? = null,
    val asrMethod: AsrMethod = AsrMethod.STANDARD,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED,
    /** Minutes added to a time. Zeroes are left out. */
    val adjustments: Map<Prayer, Int> = emptyMap(),
    /** The [Prayer.optional] times the user hides. */
    val hiddenTimes: Set<Prayer> = emptySet(),
    val notificationsEnabled: Boolean = true,
    /** The obligatory prayers that don't notify. */
    val mutedPrayers: Set<Prayer> = emptySet(),
    /** The sunnah prayers that do notify. Off to begin with. */
    val notifyingSunnah: Set<Prayer> = emptySet(),
    /** Minutes before each prayer for an extra reminder; 0 is off. */
    val reminderMinutes: Int = 0,
    val azanSound: AzanSound = AzanSound.SYSTEM,
    val messageTone: PrayerMessageTone = PrayerMessageTone.SIMPLE,
    /**
     * Whether the user has been through the prayer times setup (notifications, azan, wording and
     * which sunnah times show). Settings saved before the setup existed don't have it, so people
     * who update see the setup once too, with their choices already picked.
     */
    val hasCompletedSetup: Boolean = false,
) {
    /** With a chosen zone moved to its code in [list]: SWK08 was Kuching before JAKIM gave it to Sibu. */
    fun adopting(list: JakimZoneList): PrayerSettings {
        if (jakimZone == null || jakimZoneList == list.version) return this
        return copy(jakimZone = list.current(jakimZone, jakimZoneList ?: 1, place), jakimZoneList = list.version)
    }

    fun adjustment(prayer: Prayer): Int = adjustments[prayer] ?: 0

    fun withAdjustment(prayer: Prayer, minutes: Int): PrayerSettings {
        val clamped = minutes.coerceIn(ADJUSTMENT_RANGE)
        return copy(adjustments = if (clamped == 0) adjustments - prayer else adjustments + (prayer to clamped))
    }

    fun isHidden(prayer: Prayer): Boolean = prayer in Prayer.optional && prayer in hiddenTimes

    fun withHidden(prayer: Prayer, hidden: Boolean): PrayerSettings = when {
        prayer !in Prayer.optional -> this
        hidden -> copy(hiddenTimes = hiddenTimes + prayer)
        else -> copy(hiddenTimes = hiddenTimes - prayer)
    }

    /** The times to show, in order. */
    val visiblePrayers: List<Prayer> get() = Prayer.entries.filterNot(::isHidden)

    fun notifies(prayer: Prayer): Boolean =
        if (prayer.isSunnah) !isHidden(prayer) && prayer in notifyingSunnah
        else prayer.isObligatory && prayer !in mutedPrayers

    fun withNotifies(prayer: Prayer, notifies: Boolean): PrayerSettings = when {
        prayer.isSunnah -> copy(notifyingSunnah = if (notifies) notifyingSunnah + prayer else notifyingSunnah - prayer)
        else -> copy(mutedPrayers = if (notifies) mutedPrayers - prayer else mutedPrayers + prayer)
    }

    companion object {
        val ADJUSTMENT_RANGE = -30..30
        val REMINDER_CHOICES = listOf(0, 5, 10, 15, 30)
    }
}
