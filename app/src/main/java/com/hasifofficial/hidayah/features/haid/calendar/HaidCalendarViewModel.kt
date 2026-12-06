package com.hasifofficial.hidayah.features.haid.calendar

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.fasting.RamadanCalendar
import com.hasifofficial.hidayah.core.haid.HaidEstimateState
import com.hasifofficial.hidayah.core.haid.HaidManager
import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.features.haid.HaidViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import java.util.UUID

/**
 * The Haid & Nifas month grid: logged days, the expected window, Ramadan, and what tapping a day
 * offers. Reads only [HaidManager]; wording comes from a [HaidViewModel] of its own.
 * Follows the iOS `HaidCalendarViewModel.swift`; keep the two in step.
 */
class HaidCalendarViewModel(
    private val manager: HaidManager,
    context: Context,
    private val locale: () -> Locale = Locale::getDefault,
) : ViewModel() {
    val haid = HaidViewModel(manager, context, locale)
    private val context: Context = context

    data class Day(
        val date: LocalDate,
        val dayNumber: String,
        val hijriDay: String,
        val isInMonth: Boolean,
        val kind: BleedingKind?,
        val isExpected: Boolean,
        val isRamadan: Boolean,
        val isToday: Boolean,
        val isFuture: Boolean,
    )

    /** What tapping a day offers. */
    sealed interface DayAction {
        data class Start(val kind: BleedingKind) : DayAction
        data object EndHere : DayAction
        data object LogPast : DayAction
        data class Edit(val id: UUID) : DayAction
    }

    /** Where to go after an action, or an error to show. */
    sealed interface ActionResult {
        data object Done : ActionResult
        data class AddPast(val startDate: LocalDate) : ActionResult
        data class EditPeriod(val id: UUID) : ActionResult
        data class Failed(val message: String) : ActionResult
    }

    data class MonthPeriod(val id: UUID, val kind: BleedingKind, val title: String, val detail: String)

    /** The month shown. */
    var month by mutableStateOf(YearMonth.from(manager.today))
        private set

    /** The day whose actions are showing. */
    var selectedDay by mutableStateOf<LocalDate?>(null)

    private val firstDayOfWeek: DayOfWeek get() = WeekFields.of(locale()).firstDayOfWeek

    // region Month

    val monthTitle: String get() = HaidViewModel.gregorianFormat(month.atDay(1), "MMMM y", locale())

    /** The Hijri months the grid spans, such as "Jumada al-Akhirah – Rajab 1448". */
    val hijriMonthTitle: String
        get() {
            val first = HaidViewModel.hijriFormat(month.atDay(1), "MMMM y", locale())
            val last = HaidViewModel.hijriFormat(month.atEndOfMonth(), "MMMM y", locale())
            return if (first == last) first else "$first – $last"
        }

    val weekdaySymbols: List<String>
        get() = (0 until 7).map { firstDayOfWeek.plus(it.toLong()).getDisplayName(TextStyle.NARROW, locale()) }

    fun showPreviousMonth() {
        month = month.minusMonths(1)
    }

    fun showNextMonth() {
        if (canShowNextMonth) month = month.plusMonths(1)
    }

    val canShowNextMonth: Boolean
        get() {
            val next = month.plusMonths(1).atDay(1)
            return month.isBefore(YearMonth.from(manager.today)) || expectedDays.any { !it.isBefore(next) }
        }

    // endregion

    // region Grid

    /** Whole weeks covering the month, with the neighbouring months' days at either end. */
    val days: List<Day>
        get() {
            val first = month.atDay(1)
            val leading = (first.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
            val cells = (leading + month.lengthOfMonth() + 6) / 7 * 7
            val expected = expectedDays.toSet()
            val today = manager.today
            return (0 until cells).map { index ->
                val date = first.plusDays((index - leading).toLong())
                Day(
                    date = date,
                    dayNumber = date.dayOfMonth.toString(),
                    hijriDay = HaidViewModel.hijriFormat(date, "d", locale()),
                    isInMonth = YearMonth.from(date) == month,
                    kind = if (date.isAfter(today)) null else manager.period(date)?.kind,
                    isExpected = date in expected,
                    isRamadan = RamadanCalendar.ramadanYear(date) != null,
                    isToday = date == today,
                    isFuture = date.isAfter(today),
                )
            }
        }

    /** Dashed days: the rest of an ongoing haid up to when it usually ends, or the window the next haid may start in. */
    private val expectedDays: List<LocalDate>
        get() {
            val today = manager.today
            manager.expectedEnd?.let { end ->
                val remaining = ChronoUnit.DAYS.between(today, end)
                return if (remaining <= 0) emptyList() else (1..remaining).map { today.plusDays(it) }
            }
            val estimate = (manager.estimate as? HaidEstimateState.Available)?.estimate ?: return emptyList()
            val length = ChronoUnit.DAYS.between(estimate.windowStart, estimate.windowEnd).coerceAtLeast(0)
            return (0..length).map { estimate.windowStart.plusDays(it) }
        }

    // endregion

    // region Days

    fun actions(date: LocalDate): List<DayAction> {
        if (date.isAfter(manager.today)) return emptyList()
        manager.period(date)?.let { period ->
            return buildList {
                if (period.isOngoing) add(DayAction.EndHere)
                add(DayAction.Edit(period.id))
            }
        }
        return buildList {
            val laterPeriod = manager.periods.any { it.startDate.isAfter(date) }
            if (manager.ongoingPeriod == null && !laterPeriod) {
                add(DayAction.Start(BleedingKind.HAID))
                add(DayAction.Start(BleedingKind.NIFAS))
            }
            add(DayAction.LogPast)
        }
    }

    fun title(date: LocalDate): String = haid.dateText(date)

    fun subtitle(date: LocalDate): String {
        val hijri = haid.hijriText(date)
        val period = manager.period(date) ?: return hijri
        val dayNumber = ChronoUnit.DAYS.between(period.startDate, date).toInt() + 1
        return context.getString(R.string.haid_calendar_day_of_period, haid.kindName(period.kind), dayNumber, hijri)
    }

    fun actionTitle(action: DayAction): String = context.getString(
        when (action) {
            is DayAction.Start -> if (action.kind == BleedingKind.NIFAS) R.string.haid_calendar_start_nifas else R.string.haid_calendar_start_haid
            DayAction.EndHere -> R.string.haid_calendar_end_here
            DayAction.LogPast -> R.string.haid_calendar_log_past
            is DayAction.Edit -> R.string.haid_calendar_edit
        },
    )

    /** Runs [action] on [date]. */
    fun perform(action: DayAction, date: LocalDate): ActionResult = when (action) {
        is DayAction.Start -> haid.start(action.kind, date)?.let(ActionResult::Failed) ?: ActionResult.Done
        DayAction.EndHere -> haid.end(date)?.let(ActionResult::Failed) ?: ActionResult.Done
        DayAction.LogPast -> ActionResult.AddPast(date)
        is DayAction.Edit -> ActionResult.EditPeriod(action.id)
    }

    // endregion

    // region Month list

    /** Periods touching the month shown, oldest first. */
    val monthPeriods: List<MonthPeriod>
        get() {
            val first = month.atDay(1)
            val nextMonth = month.plusMonths(1).atDay(1)
            val rows = haid.history.associateBy { it.id }
            return manager.periods
                .filter { it.startDate.isBefore(nextMonth) && !(it.endDate ?: manager.today).isBefore(first) }
                .map { period ->
                    val row = rows[period.id]
                    MonthPeriod(period.id, period.kind, row?.title.orEmpty(), row?.detail.orEmpty())
                }
        }

    // endregion
}
