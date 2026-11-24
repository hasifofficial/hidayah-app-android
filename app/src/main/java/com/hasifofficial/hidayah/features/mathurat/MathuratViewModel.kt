package com.hasifofficial.hidayah.features.mathurat

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.mathurat.AssetMathuratLoader
import com.hasifofficial.hidayah.core.mathurat.MathuratEntry
import com.hasifofficial.hidayah.core.mathurat.MathuratLoadError
import com.hasifofficial.hidayah.core.mathurat.MathuratLoadException
import com.hasifofficial.hidayah.core.mathurat.MathuratLoading
import com.hasifofficial.hidayah.core.mathurat.MathuratTime
import com.hasifofficial.hidayah.shared.ui.components.sharedViewModel
import java.time.Duration
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** What a count tap should feel like; the screen plays the haptic. */
enum class MathuratCountFeedback { TAP, SUCCESS }

/**
 * The Al-Mathurat session (iOS `MathuratViewModel`). App-wide, so counts and read progress
 * survive leaving the screen; get it with [rememberMathuratViewModel].
 */
class MathuratViewModel(
    private val loader: MathuratLoading,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {
    var time by mutableStateOf(MathuratTime.current(now()))
        private set
    var entries by mutableStateOf<List<MathuratEntry>>(emptyList())
        private set
    var isLoaded by mutableStateOf(false)
        private set
    var loadError by mutableStateOf<MathuratLoadError?>(null)
        private set

    private val loaded = mutableMapOf<MathuratTime, List<MathuratEntry>>()

    /** Counts per session and entry id. In memory only, so switching keeps the morning's progress for the day. */
    private val counts = mutableStateMapOf<Pair<MathuratTime, Int>, Int>()

    /** How far down each session is scrolled, from 0 to 1. */
    private val readFractions = mutableStateMapOf<MathuratTime, Double>()

    /** Milliseconds until the time of day next changes, so the screen can switch on its own while open. */
    val millisUntilTimeChange: Long
        get() {
            val current = now()
            val next = MathuratTime.nextChange(current)
            return maxOf(Duration.between(current, next).toMillis(), 1_000L)
        }

    fun loadIfNeeded() {
        if (isLoaded || loadError != null) return
        load()
    }

    fun retry() {
        loadError = null
        load()
    }

    /** Re-reads the clock and switches between morning and evening when the time of day has changed. */
    fun refreshTime() {
        val current = MathuratTime.current(now())
        if (current == time) return
        time = current
        load()
    }

    fun count(entry: MathuratEntry): Int = counts[time to entry.id] ?: 0

    fun isComplete(entry: MathuratEntry): Boolean = count(entry) >= entry.repeatCount

    /** Counts one recitation. Tapping a finished entry starts it again from zero. */
    fun increment(entry: MathuratEntry): MathuratCountFeedback {
        val current = count(entry)
        if (current >= entry.repeatCount) {
            counts[time to entry.id] = 0
            return MathuratCountFeedback.TAP
        }
        counts[time to entry.id] = current + 1
        return if (current + 1 == entry.repeatCount) MathuratCountFeedback.SUCCESS else MathuratCountFeedback.TAP
    }

    /** Records how far down the current session is scrolled. It follows the scroll both ways. */
    fun updateReadFraction(fraction: Double) {
        if (!isLoaded) return
        val clamped = fraction.coerceIn(0.0, 1.0)
        if (readFractions[time] != clamped) readFractions[time] = clamped
    }

    /** How far down the current session is scrolled, from 0 to 1. */
    val progress: Double get() = readFractions[time] ?: 0.0

    val progressPercent: Int get() = (progress * 100).roundToInt()

    private fun load() {
        loaded[time]?.let {
            entries = it
            isLoaded = true
            loadError = null
            return
        }
        try {
            val result = loader.entries(time)
            loaded[time] = result
            entries = result
            isLoaded = true
            loadError = null
        } catch (e: MathuratLoadException) {
            entries = emptyList()
            isLoaded = false
            loadError = e.error
        } catch (e: Exception) {
            entries = emptyList()
            isLoaded = false
            loadError = MathuratLoadError.CORRUPT
        }
    }

    fun shareText(entry: MathuratEntry): String {
        val reference = entry.title?.let { "Al-Mathurat · $it" } ?: "Al-Mathurat"
        return "${entry.arabic}\n${entry.translation} [$reference]\n\nShared from Hidayah App\nhidayahapp://inAppDeeplink/mathurat/${entry.order}"
    }
}

/** The app-wide [MathuratViewModel] (iOS keeps it in `RootView`). */
@Composable
fun rememberMathuratViewModel(): MathuratViewModel {
    val context = LocalAppContainer.current.context
    return sharedViewModel { MathuratViewModel(AssetMathuratLoader(context)) }
}

/** The entry's name: its title, or "Dhikr [number]" for unnamed entries (iOS `mathuratTitle(for:)`). */
fun MathuratEntry.displayTitle(context: Context, number: Int = order): String =
    title ?: context.getString(R.string.mathurat_entry_fallback_title, number)
