package com.hasifofficial.hidayah.features.rakaat

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.core.rakaat.ProximitySensing
import com.hasifofficial.hidayah.core.rakaat.RakaatCounter
import com.hasifofficial.hidayah.core.rakaat.RakaatEvent
import com.hasifofficial.hidayah.core.rakaat.RakaatPrayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Runs one prayer at a time: the proximity sensor feeds a [RakaatCounter], and the screen shows each rakaat. */
class RakaatViewModel(
    private val sensor: ProximitySensing,
    private val storage: Storage,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {
    enum class Phase { SETUP, PRAYING, FINISHED }

    var prayer: RakaatPrayer by mutableStateOf(RakaatPrayer.fromKey(storage.getString(Storage.Key.rakaatLastPrayer)) ?: RakaatPrayer.Dhuhr)
        private set

    /** Shows a black screen with only the count while you pray, and dims the display. On OLED screens black pixels are off. */
    var usesFocusScreen by mutableStateOf(storage.getBoolean(Storage.Key.rakaatFocusScreen, true))
        private set

    var phase by mutableStateOf(Phase.SETUP)
        private set
    var isSensorAvailable by mutableStateOf(true)
        private set

    /** The latest tashahhud cue, shown on screen until the next rakaat. */
    var isTashahhudPrompt by mutableStateOf(false)
        private set

    private var counter = RakaatCounter(prayer)

    // Mirrors of the counter, so Compose sees changes.
    var completedRakaat by mutableIntStateOf(0)
        private set
    var sujoodInCurrentRakaat by mutableIntStateOf(0)
        private set
    var rakaatCount by mutableIntStateOf(counter.rakaatCount)
        private set

    val progress: Float get() = if (rakaatCount <= 0) 0f else minOf(completedRakaat.toFloat() / rakaatCount, 1f)

    /** The rakaat you are on now, from 1. */
    val currentRakaat: Int get() = minOf(completedRakaat + 1, rakaatCount)

    /** Whether the black focus screen is showing now. */
    val showsFocusScreen: Boolean get() = phase == Phase.PRAYING && usesFocusScreen

    fun selectPrayer(prayer: RakaatPrayer) {
        this.prayer = prayer
        storage.putString(Storage.Key.rakaatLastPrayer, prayer.key)
    }

    fun updateUsesFocusScreen(value: Boolean) {
        usesFocusScreen = value
        storage.putBoolean(Storage.Key.rakaatFocusScreen, value)
    }

    fun start() {
        counter = RakaatCounter(prayer)
        isTashahhudPrompt = false
        sync()
        phase = Phase.PRAYING
        sensor.start { proximityChanged(it) }
        isSensorAvailable = sensor.isAvailable
    }

    /** Ends the session early, for example when you leave the screen. */
    fun stop() {
        if (phase != Phase.PRAYING) return
        sensor.stop()
        phase = Phase.SETUP
    }

    /** Back to choosing a prayer after one is complete. */
    fun done() {
        phase = Phase.SETUP
    }

    fun increment() {
        if (phase != Phase.PRAYING) return
        apply(counter.manualIncrement())
    }

    fun decrement() {
        if (phase != Phase.PRAYING) return
        counter.manualDecrement()
        isTashahhudPrompt = false
        sync()
    }

    fun proximityChanged(isNear: Boolean) {
        if (phase != Phase.PRAYING) return
        apply(counter.proximityChanged(isNear, now()))
        if (!isNear) {
            // Count the sujood once the flicker gap has passed, without waiting for the next sensor change.
            viewModelScope.launch {
                delay(RakaatCounter.FLICKER_GAP_MILLIS + 50)
                advance()
            }
        }
    }

    private fun advance() {
        if (phase != Phase.PRAYING) return
        apply(counter.advance(now()))
    }

    private fun apply(events: List<RakaatEvent>) {
        sync()
        if (events.isEmpty()) return
        if (events.any { it is RakaatEvent.RakaatCompleted }) {
            isTashahhudPrompt = events.any { it is RakaatEvent.Tashahhud }
        }
        // The phone lies face up on the mat, where vibrations can't be felt, so the cues are on screen only.
        if (RakaatEvent.PrayerCompleted in events) {
            sensor.stop()
            phase = Phase.FINISHED
        }
    }

    private fun sync() {
        completedRakaat = counter.completedRakaat
        sujoodInCurrentRakaat = counter.sujoodInCurrentRakaat
        rakaatCount = counter.rakaatCount
    }

    override fun onCleared() {
        sensor.stop()
    }
}
