package com.hasifofficial.hidayah.shared.services.reflection

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import java.time.LocalDateTime
import kotlin.coroutines.coroutineContext

/** The tracker facts a reflection may mention (iOS `TrackerSnapshot`). */
data class TrackerSnapshot(
    val completed: Int,
    val total: Int,
    /** A few of today's unfinished task names, in tracker order (at most [MAX_REMAINING_TASKS]). */
    val remainingTasks: List<String>,
    val currentStreak: Int,
    val level: Int,
    val partOfDay: PartOfDay,
) {
    companion object {
        const val MAX_REMAINING_TASKS = 3

        /** Builds a snapshot, keeping only the first [MAX_REMAINING_TASKS] remaining tasks. */
        fun of(
            completed: Int,
            total: Int,
            remainingTasks: List<String>,
            currentStreak: Int,
            level: Int,
            partOfDay: PartOfDay,
        ) = TrackerSnapshot(completed, total, remainingTasks.take(MAX_REMAINING_TASKS), currentStreak, level, partOfDay)
    }
}

enum class PartOfDay(val rawValue: String) {
    MORNING("morning"), AFTERNOON("afternoon"), EVENING("evening"), NIGHT("night");

    companion object {
        fun current(at: LocalDateTime = LocalDateTime.now()): PartOfDay = when (at.hour) {
            in 5 until 12 -> MORNING
            in 12 until 17 -> AFTERNOON
            in 17 until 21 -> EVENING
            else -> NIGHT
        }
    }
}

/** Writes a short encouragement from today's tracker facts. */
interface TrackerReflectionGenerating {
    /** Whether a reflection can be generated on this device right now. */
    val isAvailable: Boolean

    suspend fun reflection(snapshot: TrackerSnapshot): String
}

/**
 * The only generator on Android: iOS uses Apple's on-device model, which has no Android
 * counterpart here. Home then shows its built-in summary sentence instead.
 */
object UnavailableReflectionGenerator : TrackerReflectionGenerating {
    class Unavailable : Exception()

    override val isAvailable: Boolean get() = false
    override suspend fun reflection(snapshot: TrackerSnapshot): String = throw Unavailable()
}

object TrackerReflection {
    fun makeDefault(): TrackerReflectionGenerating = UnavailableReflectionGenerator

    /** Rules for a model. The tracker is about worship, so it must never produce religious content. */
    val instructions = """
        You write one short, warm encouragement for a Muslim using a daily worship tracker app.
        Use only the facts you are given. Never invent numbers, tasks or events.
        Write one sentence of at most 20 words, in simple English.
        You may use common phrases such as Bismillah, Masha'Allah, Alhamdulillah or In sha Allah.
        Never quote, paraphrase or cite the Quran or hadith, and never give religious rulings or advice.
        Never guilt, shame or pressure the user.
    """.trimIndent()

    /** The facts for one reflection, written as plain lines. */
    fun prompt(snapshot: TrackerSnapshot): String {
        val lines = mutableListOf(
            "Part of day: ${snapshot.partOfDay.rawValue}",
            "Tasks done today: ${snapshot.completed} of ${snapshot.total}",
            "Current streak: ${snapshot.currentStreak} days",
            "Level: ${snapshot.level}",
        )
        if (snapshot.remainingTasks.isNotEmpty()) {
            lines += "Some tasks still to do: ${snapshot.remainingTasks.joinToString(", ")}"
        }
        lines += "Write the encouragement."
        return lines.joinToString("\n")
    }

    const val MAX_LENGTH = 180

    /** Trims what a model returned, or null when it isn't usable. */
    fun sanitize(text: String): String? {
        val trimmed = text.trim().trim('"', '“', '”').trim()
        return if (trimmed.isEmpty() || trimmed.length > MAX_LENGTH) null else trimmed
    }
}

/**
 * Holds the reflection shown on Home's tracker card (iOS `HomeReflectionModel`). Keep it in a
 * `sharedViewModel { HomeReflectionModel(TrackerReflection.makeDefault()) }` and call
 * [generate] from a `LaunchedEffect(snapshot)` so a newer snapshot cancels the old request.
 * With the Android default generator [message] stays null.
 */
class HomeReflectionModel(
    private val generator: TrackerReflectionGenerating,
    private val debounceMillis: Long = 600,
) : ViewModel() {
    /** The latest reflection, or null while none is ready (Home shows its built-in sentence). */
    var message by mutableStateOf<String?>(null)
        private set

    private var lastSnapshot: TrackerSnapshot? = null

    suspend fun generate(snapshot: TrackerSnapshot) {
        if (!generator.isAvailable || snapshot == lastSnapshot) return
        // The old message talks about old numbers, so drop it straight away.
        message = null
        if (debounceMillis > 0) delay(debounceMillis)
        coroutineContext.ensureActive()
        try {
            val text = generator.reflection(snapshot)
            coroutineContext.ensureActive()
            message = TrackerReflection.sanitize(text)
            lastSnapshot = snapshot
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            message = null
        }
    }
}
