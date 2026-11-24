package com.hasifofficial.hidayah.core.mathurat

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDateTime

/** Morning or evening session of Al-Mathurat (iOS `MathuratTime`). */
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

    /** SF Symbol name, resolved through `SymbolIcon`. */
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
        /** Evening starts at 15:00 local time; everything before it, from midnight, is morning. */
        const val EVENING_START_HOUR = 15

        fun current(at: LocalDateTime = LocalDateTime.now()): MathuratTime =
            if (at.hour < EVENING_START_HOUR) MORNING else EVENING

        /** The next moment the time of day changes: 15:00 today, or midnight. */
        fun nextChange(after: LocalDateTime): LocalDateTime {
            val startOfDay = after.toLocalDate().atStartOfDay()
            val eveningStart = startOfDay.plusHours(EVENING_START_HOUR.toLong())
            return if (after.isBefore(eveningStart)) eveningStart else startOfDay.plusDays(1)
        }
    }
}

/** One dhikr, du'a or Quran passage of Al-Mathurat Sughra (iOS `MathuratEntry`). */
data class MathuratEntry(
    /** The source's row id, stable across morning and evening. */
    val id: Int,
    /**
     * The entry's place in the reading order. Morning and evening variants of the same dhikr
     * share it, so it is unique only within a session; deep links use it.
     */
    val order: Int,
    /** Only Quran passages are named in the source, e.g. "Al Baqarah (255)". */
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

/** The layout of `assets/mathurat/sughra.json`. */
@Serializable
internal data class MathuratFileDTO(val entries: List<MathuratEntryDTO>) {
    fun entries(time: MathuratTime): List<MathuratEntry> =
        entries
            .sortedWith(compareBy({ it.order }, { it.id }))
            .map { it.entry }
            .filter { it.reading.includes(time) }
}

@Serializable
internal data class MathuratEntryDTO(
    val id: Int,
    val order: Int,
    val title: String = "",
    @SerialName("repeat") val repeatCount: Int = 1,
    val time: MathuratEntry.Reading,
    val arabic: String,
    val translation: String,
) {
    val entry: MathuratEntry
        get() = MathuratEntry(
            id = id,
            order = order,
            title = title.ifEmpty { null },
            repeatCount = maxOf(repeatCount, 1),
            reading = time,
            arabic = arabic,
            translation = translation,
        )
}
