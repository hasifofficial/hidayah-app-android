package com.hasifofficial.hidayah.core.models.haid

import java.time.LocalDate
import java.util.UUID

/*
 * Haid (menstruation) and nifas (postpartum bleeding) as the Haid & Nifas screen logs them.
 * Kept on the device only. Follows the iOS `HaidPeriod.swift`; keep the two in step.
 */

enum class BleedingKind(val key: String) {
    HAID("haid"),
    NIFAS("nifas");

    companion object {
        fun fromKey(key: String): BleedingKind? = entries.firstOrNull { it.key == key }
    }
}

/**
 * The school whose limits the app uses for notices. It never changes what she logged; it only
 * decides which notices show.
 */
enum class Madhab(val key: String) {
    SHAFII("shafii"),
    HANAFI("hanafi"),
    MALIKI("maliki"),
    HANBALI("hanbali");

    companion object {
        val DEFAULT = SHAFII

        fun fromKey(key: String?): Madhab? = entries.firstOrNull { it.key == key }
    }
}

/**
 * One stretch of bleeding. A period that stopped and came back within the madhab maximum is
 * kept as one period.
 */
data class HaidPeriod(
    val kind: BleedingKind,
    val startDate: LocalDate,
    /** The last day of bleeding, inclusive. Null while it is ongoing. */
    val endDate: LocalDate? = null,
    /** Ramadans whose Qada offer she has answered (added or skipped), so it is never offered again. */
    val qadaResolvedYears: List<Int> = emptyList(),
    /** Whether she has dismissed the ghusl reminder for this period. */
    val isGhuslAcknowledged: Boolean = false,
    val id: UUID = UUID.randomUUID(),
) {
    val isOngoing: Boolean get() = endDate == null
}

/** Ramadan days that fell inside a period. */
data class RamadanOverlap(val hijriYear: Int, val days: Int)

/** An offer to add Ramadan days from a period to the Qada ledger. */
data class HaidQadaOffer(
    val periodId: UUID,
    val kind: BleedingKind,
    val hijriYear: Int,
    val days: Int,
) {
    val id: String get() = "$periodId-$hijriYear"
}

/**
 * Something about a period that falls outside her madhab's limits. Shown as a gentle note with
 * a suggestion to ask a scholar; nothing changes.
 */
sealed interface HaidNotice {
    /** A haid that ended sooner than the minimum. */
    data class ShorterThanMinimum(val days: Int) : HaidNotice

    /** Bleeding past the madhab's maximum for its kind. */
    data class LongerThanMaximum(val kind: BleedingKind, val days: Int) : HaidNotice

    /** A haid that began before the minimum clean days after the previous one. */
    data class PurityShorterThanMinimum(val days: Int) : HaidNotice
}
