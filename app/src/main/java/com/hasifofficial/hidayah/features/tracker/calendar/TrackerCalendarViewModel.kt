package com.hasifofficial.hidayah.features.tracker.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayKey
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayRecord
import com.hasifofficial.hidayah.core.tracker.TaskManager
import com.hasifofficial.hidayah.features.tracker.components.TrackerDateText
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** One day cell in the calendar grid. */
data class TrackerCalendarDay(val dayKey: String, val date: LocalDate, val record: TrackerDayRecord?) {
    val dayNumber: Int get() = date.dayOfMonth
}

/** The tracker month calendar (iOS `TrackerCalendarViewModel`). */
class TrackerCalendarViewModel(private val taskManager: TaskManager) : ViewModel() {
    var displayedMonth by mutableStateOf(YearMonth.now())

    private val locale: Locale get() = Locale.getDefault()

    val monthTitle: String get() = TrackerDateText.month(displayedMonth, locale)

    val startDayKey: String? get() = taskManager.startDayKey

    /** The tracker's current day, which stays on yesterday until the reset time. */
    val todayKey: String get() = TrackerDayKey.today(LocalDateTime.now(), taskManager.dayStartMinutes)

    private val monthRecords: List<TrackerDayRecord> get() = taskManager.records(displayedMonth)

    val activeDayCount: Int get() = monthRecords.count { it.completedCount > 0 }
    val perfectDayCount: Int get() = monthRecords.count { it.isPerfectDay }
    val completedTaskCount: Int get() = monthRecords.sumOf { it.completedCount }

    private val firstDayOfWeek: DayOfWeek get() = WeekFields.of(locale).firstDayOfWeek

    val weekdaySymbols: List<String>
        get() = (0 until 7).map { firstDayOfWeek.plus(it.toLong()).getDisplayName(TextStyle.SHORT, locale) }

    /** The month's days, with leading nulls so the 1st falls under its weekday. */
    val monthDays: List<TrackerCalendarDay?>
        get() {
            val first = displayedMonth.atDay(1)
            val leading = (first.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
            val days = MutableList<TrackerCalendarDay?>(leading) { null }
            for (day in 1..displayedMonth.lengthOfMonth()) {
                val date = displayedMonth.atDay(day)
                val key = TrackerDayKey.key(date)
                days += TrackerCalendarDay(key, date, taskManager.summary(key))
            }
            return days
        }

    fun isFuture(day: TrackerCalendarDay): Boolean = day.date.isAfter(LocalDate.now())

    fun isBeforeStart(day: TrackerCalendarDay): Boolean = startDayKey?.let { day.dayKey < it } ?: true

    fun moveMonth(by: Int) {
        displayedMonth = displayedMonth.plusMonths(by.toLong())
    }

    fun goToToday() {
        displayedMonth = YearMonth.now()
    }

    fun goTo(year: Int, month: Int) {
        displayedMonth = YearMonth.of(year, month)
    }

    /** Localized month names, January first. */
    val monthNames: List<String>
        get() = java.time.Month.entries.map { it.getDisplayName(TextStyle.FULL_STANDALONE, locale) }

    /** The years the month picker offers (iOS: 20 back, 10 ahead). */
    val yearRange: IntRange get() = LocalDate.now().year.let { (it - 20)..(it + 10) }
}
