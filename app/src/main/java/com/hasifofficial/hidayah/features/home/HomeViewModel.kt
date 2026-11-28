package com.hasifofficial.hidayah.features.home

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.fasting.RamadanCalendar
import com.hasifofficial.hidayah.core.tracker.TaskManager
import com.hasifofficial.hidayah.features.tracker.components.TrackerDateText
import com.hasifofficial.hidayah.shared.services.reflection.PartOfDay
import com.hasifofficial.hidayah.shared.services.reflection.TrackerSnapshot
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Home's derived state (the date header, the tracker card summary and the reflection snapshot).
 * `today` lives here rather than in the screen, so the screen only lays out.
 */
class HomeViewModel(
    private val taskManager: TaskManager,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {
    /** The moment Home last appeared or came back to the foreground. */
    var today by mutableStateOf(now())
        private set

    fun refreshToday() {
        today = now()
    }

    val gregorianDate: String get() = HomeDateFormatter.gregorian(today.toLocalDate())

    val hijriDate: String get() = HomeDateFormatter.hijri(today.toLocalDate())

    /** Days until the next Ramadan, for the Qada card's deadline pill. */
    val daysUntilRamadan: Int? get() = RamadanCalendar.daysUntilNextRamadan(today.toLocalDate())

    val completedCount: Int get() = taskManager.tasks.count { it.isCompleted }

    val totalCount: Int get() = taskManager.tasks.size

    val currentStreak: Int get() = taskManager.stats.currentStreak

    val level: Int get() = taskManager.stats.level

    /** The tracker facts for the on-device reflection (never generated on Android). */
    val trackerSnapshot: TrackerSnapshot
        get() {
            val tasks = taskManager.tasks
            return TrackerSnapshot.of(
                completed = tasks.count { it.isCompleted },
                total = tasks.size,
                remainingTasks = tasks.filter { !it.isCompleted }.map { it.name },
                currentStreak = currentStreak,
                level = level,
                partOfDay = PartOfDay.current(today),
            )
        }

    fun trackerSummary(context: Context): String = HomeTrackerSummary.message(context, completedCount, totalCount)
}

/** The encouraging line under today's tracker count on Home. */
object HomeTrackerSummary {
    fun message(context: Context, completed: Int, total: Int): String {
        val remaining = maxOf(total - completed, 0)
        return when {
            total == 0 -> context.getString(R.string.home_tracker_summary_empty)
            remaining == 0 -> context.getString(R.string.home_tracker_summary_done)
            completed == 0 -> context.getString(R.string.home_tracker_summary_start, total)
            remaining == 1 -> context.getString(R.string.home_tracker_summary_one_left)
            else -> {
                val percent = (completed.toDouble() / total * 100).roundToInt()
                context.getString(R.string.home_tracker_summary_progress, remaining, percent)
            }
        }
    }
}

/** Today's date on the Gregorian and Hijri calendars for the Home header. */
object HomeDateFormatter {
    /** "Tuesday, 24 November 2026", in the user's locale. */
    fun gregorian(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))

    /**
     * "3 Jumada II 1448" on the Umm al-Qura calendar (java.time's Hijrah chronology), which
     * can differ by a day from local moon-sighting announcements. Wrap it in
     * `home_hijri_date_format` for the "AH" suffix. Falls back to ICU's Islamic calendar for
     * dates outside the Umm al-Qura table.
     */
    fun hijri(date: LocalDate, locale: Locale = Locale.ENGLISH): String = try {
        val formatter = DateTimeFormatter.ofPattern("d MMMM y", locale).withChronology(HijrahChronology.INSTANCE)
        HijrahDate.from(date).format(formatter)
    } catch (_: java.time.DateTimeException) {
        TrackerDateText.islamic(date)
    }
}
