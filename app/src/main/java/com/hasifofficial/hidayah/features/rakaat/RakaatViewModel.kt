package com.hasifofficial.hidayah.features.rakaat

import android.content.SharedPreferences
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
import com.hasifofficial.hidayah.core.rakaat.RakaatSuggestion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Runs one prayer at a time: the proximity sensor feeds a [RakaatCounter], and the screen shows each rakaat. */
class RakaatViewModel(
    private val sensor: ProximitySensing,
    private val storage: Storage,
    private val suggestion: RakaatSuggestion,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {
    enum class Phase { SETUP, PRAYING, FINISHED }

    var prayer: RakaatPrayer by mutableStateOf(RakaatPrayer.fromKey(storage.getString(Storage.Key.rakaatLastPrayer)) ?: RakaatPrayer.Dhuhr)
        private set

    /** Fades the counting screen to black with only the count while you pray, and dims the display. On OLED screens black pixels are off. */
    var usesFocusScreen by mutableStateOf(storage.getBoolean(Storage.Key.rakaatFocusScreen, true))
        private set

    /** Keeps [usesFocusScreen] in step when Settings changes the same setting. */
    private val focusListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key != Storage.Key.rakaatFocusScreen.name) return@OnSharedPreferenceChangeListener
        val value = storage.getBoolean(Storage.Key.rakaatFocusScreen, true)
        if (value != usesFocusScreen) updateUsesFocusScreen(value)
    }

    init {
        storage.prefs.registerOnSharedPreferenceChangeListener(focusListener)
    }

    var phase by mutableStateOf(Phase.SETUP)
        private set
    var isSensorAvailable by mutableStateOf(true)
        private set

    /** The latest tashahhud cue, shown on screen until the next rakaat. */
    var isTashahhudPrompt by mutableStateOf(false)
        private set

    /** True once the counting screen has faded to black. */
    var isScreenDark by mutableStateOf(false)
        private set

    /** The fade to black waiting to happen, if any. */
    private var fadeJob: Job? = null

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

    /** Whether focus mode has faded the counting screen to black now. */
    val showsFocusScreen: Boolean get() = phase == Phase.PRAYING && usesFocusScreen && isScreenDark

    fun selectPrayer(prayer: RakaatPrayer) {
        this.prayer = prayer
        storage.putString(Storage.Key.rakaatLastPrayer, prayer.key)
        suggestion.userChose()
    }

    /**
     * Chooses the prayer whose time it is, while nothing is being counted. It isn't remembered as
     * the user's choice, so without prayer times the screen opens on what was last chosen.
     */
    fun suggestCurrentPrayer() {
        if (phase != Phase.SETUP) return
        prayer = suggestion.prayer ?: return
    }

    fun updateUsesFocusScreen(value: Boolean) {
        usesFocusScreen = value
        storage.putBoolean(Storage.Key.rakaatFocusScreen, value)
        if (phase != Phase.PRAYING) return
        if (value) scheduleFade(FADE_DELAY_MILLIS) else cancelFade()
    }

    fun start() {
        counter = RakaatCounter(prayer)
        isTashahhudPrompt = false
        sync()
        phase = Phase.PRAYING
        sensor.start { proximityChanged(it) }
        isSensorAvailable = sensor.isAvailable
        isScreenDark = false
        if (usesFocusScreen) scheduleFade(FADE_DELAY_MILLIS)
    }

    /** Brings back the counting screen, then fades to black again after a while. Call it when you touch the screen. */
    fun wakeScreen() {
        if (phase != Phase.PRAYING || !usesFocusScreen) return
        isScreenDark = false
        scheduleFade(WAKE_MILLIS)
    }

    /** Ends the session early, for example when you leave the screen. */
    fun stop() {
        if (phase != Phase.PRAYING) return
        sensor.stop()
        cancelFade()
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
            cancelFade()
            phase = Phase.FINISHED
        }
    }

    private fun scheduleFade(delayMillis: Long) {
        fadeJob?.cancel()
        fadeJob = viewModelScope.launch {
            delay(delayMillis)
            if (phase == Phase.PRAYING && usesFocusScreen) isScreenDark = true
        }
    }

    /** Back to the normal screen, with no fade pending. */
    private fun cancelFade() {
        fadeJob?.cancel()
        fadeJob = null
        isScreenDark = false
    }

    private fun sync() {
        completedRakaat = counter.completedRakaat
        sujoodInCurrentRakaat = counter.sujoodInCurrentRakaat
        rakaatCount = counter.rakaatCount
    }

    override fun onCleared() {
        storage.prefs.unregisterOnSharedPreferenceChangeListener(focusListener)
        sensor.stop()
    }

    companion object {
        /** How long the counting screen shows before it fades to black, so you can see the prayer has started. */
        const val FADE_DELAY_MILLIS = 3_000L

        /** How long the counting screen stays after you wake it. */
        const val WAKE_MILLIS = 8_000L
    }
}
