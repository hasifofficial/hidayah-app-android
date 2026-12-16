package com.hasifofficial.hidayah.core.mathurat

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import com.hasifofficial.hidayah.core.persistence.Storage
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.models.prayer.PrayerMoment
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule

/** Morning or evening session of Al-Mathurat. */
enum class MathuratTime(val rawValue: String) {
    MORNING("morning"),
    EVENING("evening");

    @get:StringRes
    val titleRes: Int
        get() = when (this) {
            MORNING -> R.string.mathurat_time_morning
            EVENING -> R.string.mathurat_time_evening
        }

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            MORNING -> R.string.mathurat_label_morning
            EVENING -> R.string.mathurat_label_evening
        }

    /** Icon name, resolved through `SymbolIcon`. */
    val icon: String
        get() = when (this) {
            MORNING -> "sunrise.fill"
            EVENING -> "moon.stars.fill"
        }

    /** The illustration on the reading screen's header card. */
    @get:DrawableRes
    val illustration: Int
        get() = when (this) {
            MORNING -> R.drawable.illustration_mathurat
            EVENING -> R.drawable.illustration_mathurat_evening
        }

    companion object {
        /** Without prayer times, evening starts at 15:00 local time and everything before it, from midnight, is morning. */
        const val EVENING_START_HOUR = 15

        /**
         * Morning runs from Fajr until Asr, and evening from Asr until the next Fajr, by [prayers]
         * when they cover [at]; otherwise by the clock.
         */
        fun current(
            at: LocalDateTime = LocalDateTime.now(),
            prayers: PrayerSchedule? = null,
            zone: ZoneId = ZoneId.systemDefault(),
        ): MathuratTime {
            val instant = at.atZone(zone).toInstant()
            boundaries(prayers, instant).lastOrNull { !it.date.isAfter(instant) }?.let {
                return if (it.prayer == Prayer.FAJR) MORNING else EVENING
            }
            return if (at.hour < EVENING_START_HOUR) MORNING else EVENING
        }

        /** The next moment the time of day changes: the next Fajr or Asr, or without prayer times 15:00 today, or midnight. */
        fun nextChange(
            after: LocalDateTime,
            prayers: PrayerSchedule? = null,
            zone: ZoneId = ZoneId.systemDefault(),
        ): LocalDateTime {
            val instant = after.atZone(zone).toInstant()
            boundaries(prayers, instant).firstOrNull { it.date.isAfter(instant) }?.let {
                return LocalDateTime.ofInstant(it.date, zone)
            }
            val startOfDay = after.toLocalDate().atStartOfDay()
            val eveningStart = startOfDay.plusHours(EVENING_START_HOUR.toLong())
            return if (after.isBefore(eveningStart)) eveningStart else startOfDay.plusDays(1)
        }

        /** The Fajr and Asr times of [prayers], when it has the day of [date]. */
        private fun boundaries(prayers: PrayerSchedule?, date: Instant): List<PrayerMoment> {
            if (prayers == null || prayers.day(date) == null) return emptyList()
            return prayers.moments.filter { it.prayer == Prayer.FAJR || it.prayer == Prayer.ASR }
        }
    }
}

/** The two arrangements of Al-Mathurat the app has: the short Sughra and the long Kubra from the JAKIM booklet. */
enum class MathuratEdition(val rawValue: String) {
    SUGHRA("sughra"),
    KUBRA("kubra");

    /** The file in `assets/mathurat` holding the edition. */
    val path: String get() = "mathurat/$rawValue.json"

    @get:StringRes
    val titleRes: Int
        get() = when (this) {
            SUGHRA -> R.string.mathurat_edition_sughra
            KUBRA -> R.string.mathurat_edition_kubra
        }

    fun save(storage: Storage) = storage.putString(Storage.Key.mathuratEdition, rawValue)

    companion object {
        fun fromRawValue(value: String?): MathuratEdition? = entries.firstOrNull { it.rawValue == value }

        /** The edition the reader picked, Sughra until they pick one. */
        fun saved(storage: Storage): MathuratEdition = fromRawValue(storage.getString(Storage.Key.mathuratEdition)) ?: SUGHRA
    }
}

/** The languages Al-Mathurat is translated into, in the order the picker lists them, the default first. */
enum class MathuratLanguage(val code: String, val nativeName: String) {
    ENGLISH("en", "English"),
    MALAY("ms", "Bahasa Melayu"),
    INDONESIAN("id", "Bahasa Indonesia");

    fun save(storage: Storage) = storage.putString(Storage.Key.mathuratTranslationLanguage, code)

    companion object {
        fun fromCode(code: String?): MathuratLanguage? = entries.firstOrNull { it.code == code }

        /** The translation the reader picked, English until they pick one. */
        fun saved(storage: Storage): MathuratLanguage =
            fromCode(storage.getString(Storage.Key.mathuratTranslationLanguage)) ?: ENGLISH
    }
}

/** One dhikr, du'a or Quran passage of Al-Mathurat. */
data class MathuratEntry(
    /** The source's row id, stable across morning and evening. */
    val id: Int,
    /**
     * The entry's place in the reading order. Morning and evening variants of the same dhikr
     * share it, so it is unique only within a session; deep links use it.
     */
    val order: Int,
    /** The passage's or du'a's name, e.g. "Al-Baqara (255)". */
    val title: String?,
    val repeatCount: Int,
    val reading: Reading,
    val arabic: String,
    val translation: String,
) {
    @Serializable
    enum class Reading {
        @SerialName("morning") MORNING,
        @SerialName("evening") EVENING,
        @SerialName("both") BOTH;

        fun includes(time: MathuratTime): Boolean = when (this) {
            BOTH -> true
            MORNING -> time == MathuratTime.MORNING
            EVENING -> time == MathuratTime.EVENING
        }
    }
}

// Decoding

/**
 * The layout of the files in `assets/mathurat`. A title or translation is one text per language
 * code (`ms`, `en`, `id`), or a single text used for every language.
 */
@Serializable
internal data class MathuratFileDTO(val entries: List<MathuratEntryDTO>) {
    fun entries(time: MathuratTime, language: MathuratLanguage = MathuratLanguage.MALAY): List<MathuratEntry> =
        entries
            .sortedWith(compareBy({ it.order }, { it.id }))
            .map { it.entry(language) }
            .filter { it.reading.includes(time) }
}

/** The text in [language], else the Malay, else any there is. */
internal fun JsonElement.mathuratText(language: MathuratLanguage): String = when (this) {
    is JsonPrimitive -> contentOrNull.orEmpty()
    is JsonObject -> {
        val texts = mapValues { (it.value as? JsonPrimitive)?.contentOrNull.orEmpty() }
        listOf(language.code, MathuratLanguage.MALAY.code).firstNotNullOfOrNull { code -> texts[code]?.takeIf { it.isNotBlank() } }
            ?: texts.keys.sorted().firstOrNull()?.let { texts[it] }.orEmpty()
    }
    else -> ""
}

@Serializable
internal data class MathuratEntryDTO(
    val id: Int,
    val order: Int,
    val title: JsonElement = JsonPrimitive(""),
    @SerialName("repeat") val repeatCount: Int = 1,
    val time: MathuratEntry.Reading,
    val arabic: String,
    val translation: JsonElement,
) {
    fun entry(language: MathuratLanguage): MathuratEntry = MathuratEntry(
        id = id,
        order = order,
        title = title.mathuratText(language).ifEmpty { null },
        repeatCount = maxOf(repeatCount, 1),
        reading = time,
        arabic = arabic,
        translation = translation.mathuratText(language),
    )
}
