package com.hasifofficial.hidayah.core.rakaat

import com.hasifofficial.hidayah.core.models.prayer.PrayerMoment

/**
 * The prayer the Rakaat counter suggests: the latest of the five to have begun, such as Fajr until
 * Dhuhr. A choice made during a prayer's time stays until the next one begins, even when the
 * counter is closed and opened again.
 *
 * @param latestPrayer null without prayer times, which leaves the choice alone.
 */
class RakaatSuggestion(private val latestPrayer: () -> PrayerMoment?) {
    /** The prayer time the user last made their own choice in. */
    private var chosenDuring: PrayerMoment? = null

    val prayer: RakaatPrayer?
        get() {
            val moment = latestPrayer() ?: return null
            return if (moment == chosenDuring) null else RakaatPrayer.preset(moment.prayer)
        }

    fun userChose() {
        chosenDuring = latestPrayer()
    }
}
