package com.hasifofficial.hidayah.features.rakaat

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hasifofficial.hidayah.core.rakaat.ProximitySensing
import com.hasifofficial.hidayah.core.rakaat.RakaatCounter

/**
 * Lets you try a sujood before praying, to find where the phone has to lie for the proximity
 * sensor to see your face. Nothing is counted.
 */
class RakaatSensorTest(
    private val sensor: ProximitySensing,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) {
    enum class Result {
        /** No sujood tried yet. */
        WAITING,

        /** The face was near long enough to count as a sujood. */
        SEEN,

        /** Something came near, but too briefly to count. */
        TOO_SHORT,
    }

    var result by mutableStateOf(Result.WAITING)
        private set

    /** How many sujood the sensor has seen since the test started. */
    var seenCount by mutableIntStateOf(0)
        private set

    var isAvailable by mutableStateOf(sensor.isAvailable)
        private set

    var isRunning by mutableStateOf(false)
        private set

    /** Plays the haptic for a seen sujood; set by the screen, which holds the `View`. */
    var onSeen: () -> Unit = {}

    private var nearStart: Long? = null

    fun start() {
        if (isRunning) return
        isRunning = true
        result = Result.WAITING
        seenCount = 0
        nearStart = null
        sensor.start { proximityChanged(it) }
        isAvailable = sensor.isAvailable
    }

    fun stop() {
        if (!isRunning) return
        sensor.stop()
        isRunning = false
        nearStart = null
    }

    /**
     * Uses the counter's own minimum, so a sujood seen here is one the counter would count.
     * Flickers aren't merged: a quick test only needs to show the sensor reaches you.
     */
    fun proximityChanged(isNear: Boolean) {
        if (!isRunning) return
        if (isNear) {
            if (nearStart == null) nearStart = now()
            return
        }
        val start = nearStart ?: return
        nearStart = null
        if (now() - start >= RakaatCounter.MINIMUM_SUJOOD_MILLIS) {
            seenCount += 1
            result = Result.SEEN
            onSeen()
        } else {
            result = Result.TOO_SHORT
        }
    }
}
