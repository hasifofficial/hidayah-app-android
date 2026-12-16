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
import com.hasifofficial.hidayah.core.mathurat.MathuratEdition
import com.hasifofficial.hidayah.core.mathurat.MathuratEntry
import com.hasifofficial.hidayah.core.mathurat.MathuratLanguage
import com.hasifofficial.hidayah.core.mathurat.MathuratLoadError
import com.hasifofficial.hidayah.core.mathurat.MathuratLoadException
import com.hasifofficial.hidayah.core.mathurat.MathuratLoading
import com.hasifofficial.hidayah.core.mathurat.MathuratTime
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.shared.ui.components.sharedViewModel
import java.time.Duration
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** What a count tap should feel like; the screen plays the haptic. */
enum class MathuratCountFeedback { TAP, SUCCESS }

/**
 * The Al-Mathurat session. App-wide, so counts and read progress
 * survive leaving the screen; get it with [rememberMathuratViewModel].
 */
class MathuratViewModel(
    private val loader: MathuratLoading,
    private val storage: Storage,
    /** The reader's prayer times, which set when morning and evening start. */
    private val prayers: () -> PrayerSchedule? = { null },
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {
    var time by mutableStateOf(MathuratTime.current(now(), prayers()))
        private set
    var edition by mutableStateOf(MathuratEdition.saved(storage))
        private set
    /** The translation shown. */
    var language by mutableStateOf(MathuratLanguage.saved(storage))
        private set
    var entries by mutableStateOf<List<MathuratEntry>>(emptyList())
        private set
    var isLoaded by mutableStateOf(false)
        private set
    var loadError by mutableStateOf<MathuratLoadError?>(null)
        private set

    /** One session of one edition: progress is kept apart for each. */
    private data class Session(val edition: MathuratEdition, val time: MathuratTime)

    private val session: Session get() = Session(edition, time)

    private val loaded = mutableMapOf<Pair<Session, MathuratLanguage>, List<MathuratEntry>>()

    /**
     * Counts per session and entry id. In memory only, so switching from morning to evening, or to
     * the other edition, keeps the progress for the day.
     */
    private val counts = mutableStateMapOf<Pair<Session, Int>, Int>()

    /** How far down each session is scrolled, from 0 to 1. */
    private val readFractions = mutableStateMapOf<Session, Double>()

    /** Milliseconds until the time of day next changes, so the screen can switch on its own while open. */
    val millisUntilTimeChange: Long
        get() {
            val current = now()
            val next = MathuratTime.nextChange(current, prayers())
            return maxOf(Duration.between(current, next).toMillis(), 1_000L)
        }

    /** Switches to [edition], keeping each edition's progress apart. */
    fun selectEdition(edition: MathuratEdition) {
        if (edition == this.edition) return
        this.edition = edition
        edition.save(storage)
        reloadIfStarted()
    }

    fun selectLanguage(language: MathuratLanguage) {
        if (language == this.language) return
        this.language = language
        language.save(storage)
        reloadIfStarted()
    }

    /** Shows the new edition or language at once when the screen has been opened; otherwise the first [loadIfNeeded] reads it. */
    private fun reloadIfStarted() {
        if (!isLoaded && loadError == null) return
        loadError = null
        load()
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
        val current = MathuratTime.current(now(), prayers())
        if (current == time) return
        time = current
        load()
    }

    fun count(entry: MathuratEntry): Int = counts[session to entry.id] ?: 0

    fun isComplete(entry: MathuratEntry): Boolean = count(entry) >= entry.repeatCount

    /** Counts one recitation. Tapping a finished entry starts it again from zero. */
    fun increment(entry: MathuratEntry): MathuratCountFeedback {
        val current = count(entry)
        if (current >= entry.repeatCount) {
            counts[session to entry.id] = 0
            return MathuratCountFeedback.TAP
        }
        counts[session to entry.id] = current + 1
        return if (current + 1 == entry.repeatCount) MathuratCountFeedback.SUCCESS else MathuratCountFeedback.TAP
    }

    /** Records how far down the current session is scrolled. It follows the scroll both ways. */
    fun updateReadFraction(fraction: Double) {
        if (!isLoaded) return
        val clamped = fraction.coerceIn(0.0, 1.0)
        if (readFractions[session] != clamped) readFractions[session] = clamped
    }

    /** How far down the current session is scrolled, from 0 to 1. */
    val progress: Double get() = readFractions[session] ?: 0.0

    val progressPercent: Int get() = (progress * 100).roundToInt()

    private fun load() {
        val key = session to language
        loaded[key]?.let {
            entries = it
            isLoaded = true
            loadError = null
            return
        }
        try {
            val result = loader.entries(time, edition, language)
            loaded[key] = result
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
        val book = if (edition == MathuratEdition.KUBRA) "Al-Mathurat Kubra" else "Al-Mathurat"
        val reference = entry.title?.let { "$book · $it" } ?: book
        // Sughra keeps the link it has always had, so old shares still work.
        val path = if (edition == MathuratEdition.KUBRA) "kubra/${entry.order}" else "${entry.order}"
        return "${entry.arabic}\n${entry.translation} [$reference]\n\nShared from Hidayah App\nhidayahapp://inAppDeeplink/mathurat/$path"
    }
}

/** The app-wide [MathuratViewModel]. */
@Composable
fun rememberMathuratViewModel(): MathuratViewModel {
    val container = LocalAppContainer.current
    return sharedViewModel {
        MathuratViewModel(
            loader = AssetMathuratLoader(container.context),
            storage = container.storage,
            prayers = { container.prayerManager.sharedSchedule },
        )
    }
}

/** The entry's name: its title, or "Dhikr [number]" for unnamed entries. */
fun MathuratEntry.displayTitle(context: Context, number: Int = order): String =
    title ?: context.getString(R.string.mathurat_entry_fallback_title, number)
