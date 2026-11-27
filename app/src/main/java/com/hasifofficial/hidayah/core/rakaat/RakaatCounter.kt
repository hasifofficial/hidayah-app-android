package com.hasifofficial.hidayah.core.rakaat

/** Something the counter noticed, in the order it happened. */
sealed interface RakaatEvent {
    /** A sujood was counted; [count] is how many in this rakaat so far. */
    data class SujoodCounted(val count: Int) : RakaatEvent

    /** A rakaat finished; [completed] is how many are done. */
    data class RakaatCompleted(val completed: Int) : RakaatEvent

    /** Time to sit for tashahhud. [isFinal] is true at the last rakaat. */
    data class Tashahhud(val isFinal: Boolean) : RakaatEvent

    data object PrayerCompleted : RakaatEvent
}

/**
 * Counts rakaat from the proximity sensor: the forehead near the phone is a sujood, and the
 * second sujood of a rakaat ends it.
 *
 * It has no timers or platform code, so it can be driven with exact times. The owner feeds it
 * sensor changes and calls [advance] shortly after a "far" so a finished sujood is counted
 * without waiting for the next sensor change. Times are in milliseconds.
 */
class RakaatCounter(val prayer: RakaatPrayer) {
    var completedRakaat = 0
        private set
    var sujoodInCurrentRakaat = 0
        private set

    /** When the current near began, while one is in progress. */
    private var nearStart: Long? = null

    /** When the sensor last went far after a near, until the flicker gap has passed and the sujood is settled. */
    private var pendingEnd: Long? = null

    val rakaatCount: Int get() = prayer.rakaatCount

    val isComplete: Boolean get() = completedRakaat >= rakaatCount

    /** How far through the prayer, from 0 to 1. */
    val progress: Float
        get() = if (rakaatCount <= 0) 0f else minOf(completedRakaat.toFloat() / rakaatCount, 1f)

    /** Feeds one proximity change. Returns what it completed, if anything. */
    fun proximityChanged(isNear: Boolean, timeMillis: Long): List<RakaatEvent> {
        if (isComplete) return emptyList()

        if (isNear) {
            var events = emptyList<RakaatEvent>()
            val end = pendingEnd
            if (end != null) {
                if (timeMillis - end < FLICKER_GAP_MILLIS) {
                    // Back near within the gap: the same sujood goes on.
                    pendingEnd = null
                    return emptyList()
                }
                // The owner didn't advance in time; settle the last one now.
                events = settle()
            }
            if (!isComplete && nearStart == null) nearStart = timeMillis
            return events
        }

        if (nearStart != null && pendingEnd == null) pendingEnd = timeMillis
        return emptyList()
    }

    /** Settles a sujood whose flicker gap has passed by [timeMillis]. */
    fun advance(timeMillis: Long): List<RakaatEvent> {
        val end = pendingEnd ?: return emptyList()
        if (timeMillis - end < FLICKER_GAP_MILLIS) return emptyList()
        return settle()
    }

    /** Counts a whole rakaat by hand, for a tap or a missed sujood. */
    fun manualIncrement(): List<RakaatEvent> {
        if (isComplete) return emptyList()
        clearSujood()
        sujoodInCurrentRakaat = 0
        return completeRakaat()
    }

    /** Takes back one rakaat by hand. A part-done rakaat is cleared first. */
    fun manualDecrement() {
        clearSujood()
        if (sujoodInCurrentRakaat > 0) {
            sujoodInCurrentRakaat = 0
        } else if (completedRakaat > 0) {
            completedRakaat -= 1
        }
    }

    private fun settle(): List<RakaatEvent> {
        val start = nearStart ?: return emptyList()
        val end = pendingEnd ?: return emptyList()
        clearSujood()
        if (end - start < MINIMUM_SUJOOD_MILLIS) return emptyList()

        sujoodInCurrentRakaat += 1
        val events = mutableListOf<RakaatEvent>(RakaatEvent.SujoodCounted(sujoodInCurrentRakaat))
        if (sujoodInCurrentRakaat >= 2) {
            sujoodInCurrentRakaat = 0
            events += completeRakaat()
        }
        return events
    }

    private fun completeRakaat(): List<RakaatEvent> {
        completedRakaat += 1
        val events = mutableListOf<RakaatEvent>(RakaatEvent.RakaatCompleted(completedRakaat))
        val isLast = completedRakaat >= rakaatCount
        if (completedRakaat in prayer.tashahhudRakaat) events += RakaatEvent.Tashahhud(isFinal = isLast)
        if (isLast) events += RakaatEvent.PrayerCompleted
        return events
    }

    private fun clearSujood() {
        nearStart = null
        pendingEnd = null
    }

    companion object {
        /** How long the forehead must stay near for the change to be a sujood and not a hand passing over the phone. */
        const val MINIMUM_SUJOOD_MILLIS = 800L

        /** A "far" shorter than this is the sensor flickering, so it joins the sujood either side of it. */
        const val FLICKER_GAP_MILLIS = 400L
    }
}
