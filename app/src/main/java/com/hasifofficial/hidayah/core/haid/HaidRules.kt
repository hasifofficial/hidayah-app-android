package com.hasifofficial.hidayah.core.haid

import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.core.models.haid.HaidNotice
import com.hasifofficial.hidayah.core.models.haid.HaidPeriod
import com.hasifofficial.hidayah.core.models.haid.Madhab

/**
 * Per-madhab limits for haid and nifas, used only to show notices. To be checked by someone with
 * fiqh knowledge before release. Same table as the iOS `HaidRules.swift`.
 */
data class HaidRules(
    /** The shortest haid, in days. Zero when the madhab sets none. */
    val haidMinDays: Int,
    val haidMaxDays: Int,
    val nifasMaxDays: Int,
    /** The fewest clean days between two haid. */
    val minPurityDays: Int,
) {
    fun maxDays(kind: BleedingKind): Int = when (kind) {
        BleedingKind.HAID -> haidMaxDays
        BleedingKind.NIFAS -> nifasMaxDays
    }

    /**
     * The notices for [period], given its length in days (counting both its first and last day)
     * and the period before it, if any.
     */
    fun notices(
        period: HaidPeriod,
        lengthInDays: Int,
        cleanDaysSincePrevious: Int?,
        previousKind: BleedingKind?,
    ): List<HaidNotice> {
        val notices = mutableListOf<HaidNotice>()
        val maxDays = maxDays(period.kind)

        if (lengthInDays > maxDays) {
            notices += HaidNotice.LongerThanMaximum(period.kind, maxDays)
        }
        if (period.kind == BleedingKind.HAID && !period.isOngoing && lengthInDays < haidMinDays) {
            notices += HaidNotice.ShorterThanMinimum(haidMinDays)
        }
        if (period.kind == BleedingKind.HAID &&
            previousKind == BleedingKind.HAID &&
            cleanDaysSincePrevious != null &&
            cleanDaysSincePrevious < minPurityDays
        ) {
            notices += HaidNotice.PurityShorterThanMinimum(minPurityDays)
        }
        return notices
    }

    companion object {
        fun forMadhab(madhab: Madhab): HaidRules = when (madhab) {
            Madhab.SHAFII -> HaidRules(haidMinDays = 1, haidMaxDays = 15, nifasMaxDays = 60, minPurityDays = 15)
            Madhab.HANAFI -> HaidRules(haidMinDays = 3, haidMaxDays = 10, nifasMaxDays = 40, minPurityDays = 15)
            Madhab.MALIKI -> HaidRules(haidMinDays = 0, haidMaxDays = 15, nifasMaxDays = 60, minPurityDays = 15)
            Madhab.HANBALI -> HaidRules(haidMinDays = 1, haidMaxDays = 15, nifasMaxDays = 40, minPurityDays = 13)
        }
    }
}
