package com.hasifofficial.hidayah.features.tasbih

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.shared.ui.components.sharedViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class TasbihPhrase(@StringRes val nameRes: Int, val arabic: String)

/** The haptic an action should play; the screen plays it through `AppHaptics`. */
enum class TasbihHaptic {
    TAP,
    SELECTION,
    SUCCESS,

    /** A round reaching 33, or free count reaching a multiple of `vibrateInterval`. */
    VIBRATE,
}

/**
 * The digital tasbih: 33 of each phrase, then the next, with a
 * completion prompt after the third. App-wide, so the count survives leaving the screen.
 */
class TasbihViewModel(private val storage: Storage? = null) : ViewModel() {
    companion object {
        /** Quick picks offered for the free-count vibration. Any other positive number can be typed in. */
        val VIBRATE_INTERVAL_PRESETS = listOf(33, 99, 100, 1000)
        const val MAX_VIBRATE_INTERVAL = 100_000
    }

    val target = 33
    val phrases = listOf(
        TasbihPhrase(R.string.tasbih_phrase_1_title, "سُبْحَانَ ٱللَّٰهِ"),
        TasbihPhrase(R.string.tasbih_phrase_2_title, "ٱلْحَمْدُ لِلَّٰهِ"),
        TasbihPhrase(R.string.tasbih_phrase_3_title, "ٱللَّٰهُ أَكْبَرُ"),
    )

    var phraseIndex by mutableIntStateOf(0)
        private set
    var count by mutableIntStateOf(0)
        private set
    var freeCount by mutableIntStateOf(0)
        private set
    var isFreeCount by mutableStateOf(false)
        private set
    var isCompleting by mutableStateOf(false)
        private set
    var showCompletion by mutableStateOf(false)
        private set

    /**
     * In free count, vibrate each time the count reaches a multiple of this number.
     * `null` turns the vibration off. Saved straight away and kept across Start Again.
     */
    var vibrateInterval by mutableStateOf(
        storage?.getInt(Storage.Key.tasbihFreeCountVibrateInterval, 0)?.takeIf { it > 0 },
    )
        private set

    /** The numbers listed in the vibrate menu, smallest first: the presets plus the saved custom number. */
    val vibrateIntervalOptions: List<Int>
        get() = (VIBRATE_INTERVAL_PRESETS + listOfNotNull(vibrateInterval)).distinct().sorted()

    private var completionJob: Job? = null

    val currentPhrase: TasbihPhrase get() = phrases[phraseIndex]

    val progress: Double
        get() = if (target <= 0) 0.0 else minOf(count.toDouble() / target, 1.0)

    val displayedCount: Int get() = if (isFreeCount) freeCount else count

    val canDecrement: Boolean get() = displayedCount > 0 && !isCompleting

    fun toggleFreeCount() {
        isFreeCount = !isFreeCount
    }

    /** Sets the free-count vibration; `null`, zero or less turns it off. */
    fun updateVibrateInterval(interval: Int?) {
        val value = interval?.takeIf { it > 0 }?.coerceAtMost(MAX_VIBRATE_INTERVAL)
        if (value == vibrateInterval) return
        vibrateInterval = value
        storage?.putInt(Storage.Key.tasbihFreeCountVibrateInterval, value ?: 0)
    }

    fun increment(): TasbihHaptic? {
        if (isCompleting) return null
        if (isFreeCount) {
            freeCount += 1
            // Reaching the vibrate interval plays the same vibration as finishing a round.
            val interval = vibrateInterval
            return if (interval != null && freeCount % interval == 0) TasbihHaptic.VIBRATE else TasbihHaptic.TAP
        }
        count += 1
        if (count < target) return TasbihHaptic.TAP
        completeRound()
        return TasbihHaptic.VIBRATE
    }

    fun decrement(): TasbihHaptic? {
        if (!canDecrement) return null
        if (isFreeCount) freeCount -= 1 else count -= 1
        return TasbihHaptic.TAP
    }

    fun selectPhrase(index: Int): TasbihHaptic? {
        if (isCompleting || index == phraseIndex) return null
        phraseIndex = index
        count = 0
        return TasbihHaptic.SELECTION
    }

    fun resetCurrent(): TasbihHaptic? {
        if (isCompleting) return null
        if (isFreeCount) freeCount = 0 else count = 0
        return TasbihHaptic.TAP
    }

    fun startAgain(): TasbihHaptic {
        completionJob?.cancel()
        count = 0
        freeCount = 0
        phraseIndex = 0
        isFreeCount = false
        showCompletion = false
        isCompleting = false
        return TasbihHaptic.SUCCESS
    }

    private fun completeRound() {
        isCompleting = true
        completionJob = viewModelScope.launch {
            if (phraseIndex == phrases.lastIndex) {
                delay(500)
                showCompletion = true
                return@launch
            }
            delay(750)
            count = 0
            phraseIndex += 1
            isCompleting = false
        }
    }
}

/** The app-wide [TasbihViewModel]. */
@Composable
fun rememberTasbihViewModel(): TasbihViewModel {
    val storage = LocalAppContainer.current.storage
    return sharedViewModel { TasbihViewModel(storage) }
}
