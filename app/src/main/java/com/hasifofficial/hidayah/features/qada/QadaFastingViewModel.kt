package com.hasifofficial.hidayah.features.qada

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.fasting.QadaFastingManager
import com.hasifofficial.hidayah.core.models.fasting.QadaFast
import com.hasifofficial.hidayah.core.models.fasting.QadaLedger
import com.hasifofficial.hidayah.core.models.fasting.QadaYear
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * State and wording for the Qada fasting screen. The ledger itself lives in
 * [QadaFastingManager]. [context] is the application context, used only for strings.
 */
class QadaFastingViewModel(
    val manager: QadaFastingManager,
    private val context: Context,
    private val locale: () -> Locale = Locale::getDefault,
) : ViewModel() {
    sealed interface Sheet {
        data object AddYear : Sheet
        data class EditYear(val hijriYear: Int) : Sheet
        data object LogFast : Sheet
    }

    /** Logged fasts in one calendar month, for the timeline. */
    data class FastSection(val id: YearMonth, val title: String, val fasts: List<QadaFast>)

    /**
     * When the next Ramadan begins, the usual deadline for making up the last one:
     * "Ramadan 1448 begins" and "in 72 days".
     */
    data class Deadline(val label: String, val countdown: String)

    data class DayBadge(val day: String, val weekday: String)

    var sheet by mutableStateOf<Sheet?>(null)

    /** A fast waiting for the user to confirm its removal. */
    var fastPendingRemoval by mutableStateOf<QadaFast?>(null)

    /** Bumped each time a fast is logged, to play the celebration. */
    var celebration by mutableIntStateOf(0)
        private set

    /** A short dua shown after logging a fast; the screen clears it. */
    var toast by mutableStateOf<String?>(null)

    fun onAppear() = manager.reload()

    // region Summary

    val ledger: QadaLedger get() = manager.ledger

    val isEmpty: Boolean get() = ledger.years.isEmpty()

    val isAllMadeUp: Boolean get() = !isEmpty && ledger.totalRemaining == 0

    val remainingCount: String get() = ledger.totalRemaining.toString()

    val remainingLabel: String
        get() = string(if (ledger.totalRemaining == 1) R.string.qada_day_left else R.string.qada_days_left)

    /** How full the hero's moon is: the share of owed days made up. */
    val moonPhase: Double get() = ledger.progress

    val heroSummary: String get() = if (isAllMadeUp) string(R.string.qada_all_made_up) else summaryText

    /** The Ramadan the next fast will count against. */
    val nextYear: Int? get() = ledger.yearForNextFast

    val summaryText: String get() = string(R.string.qada_summary_made_up, ledger.totalMadeUp, ledger.totalOwed)

    val deadline: Deadline?
        get() {
            val days = manager.daysUntilNextRamadan ?: return null
            val countdown = when {
                days <= 0 -> string(R.string.qada_deadline_today)
                days == 1 -> string(R.string.qada_deadline_tomorrow)
                else -> string(R.string.qada_deadline_in_days, days)
            }
            return Deadline(string(R.string.qada_deadline_label, manager.nextRamadanYear), countdown)
        }

    // endregion

    // region Logging

    /** Logs a fast on [date]. Returns an error to show, or null once the fast is logged. */
    fun logFast(date: LocalDate): String? = when (manager.logFast(date)) {
        is QadaFastingManager.LogResult.Logged -> {
            celebrate()
            null
        }
        QadaFastingManager.LogResult.AlreadyLogged -> string(R.string.qada_error_already_logged)
        QadaFastingManager.LogResult.InFuture -> string(R.string.qada_error_future)
        QadaFastingManager.LogResult.NothingOwed -> string(R.string.qada_error_nothing_owed)
    }

    val today: LocalDate get() = manager.today

    private fun celebrate() {
        celebration += 1
        toast = string(if (isAllMadeUp) R.string.qada_toast_complete else R.string.qada_toast_logged)
    }

    fun confirmFastRemoval() {
        val fast = fastPendingRemoval ?: return
        manager.deleteFast(fast.id)
        fastPendingRemoval = null
    }

    // endregion

    // region Years

    val canAddYear: Boolean get() = manager.availableYears().isNotEmpty()

    /** A fast can be logged while any day is still owed. */
    val canLogFast: Boolean get() = ledger.yearForNextFast != null

    /** Where the log sheet's calendar starts: today, or yesterday once today is logged. */
    val suggestedLogDate: LocalDate
        get() = if (manager.hasLoggedToday) manager.today.minusDays(1) else manager.today

    /** The floating + menu shows once there's a ledger and it has an item. */
    val showsAddMenu: Boolean get() = !isEmpty && (canLogFast || canAddYear)

    val addableYears: List<Int> get() = manager.availableYears()

    fun saveYear(hijriYear: Int, owedDays: Int) = manager.setOwedDays(owedDays, hijriYear)

    fun removeYear(hijriYear: Int) = manager.removeYear(hijriYear)

    // endregion

    // region Formatting

    fun yearTitle(hijriYear: Int): String = string(R.string.qada_year_title, hijriYear)

    fun yearDetail(year: QadaYear): String =
        if (year.isComplete) {
            string(R.string.qada_year_complete)
        } else {
            string(R.string.qada_year_progress, year.madeUpDays, year.owedDays)
        }

    /** "Tue, 3 Nov 2026". */
    fun dateText(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale()))

    /** Fasts grouped by calendar month, newest first. */
    val fastSections: List<FastSection>
        get() {
            val formatter = DateTimeFormatter.ofPattern("LLLL yyyy", locale())
            return ledger.fasts
                .groupBy { YearMonth.from(it.date) }
                .map { (month, fasts) -> FastSection(month, month.format(formatter), fasts) }
        }

    /** The day number and short weekday for a fast's date badge. */
    fun dayBadge(fast: QadaFast): DayBadge =
        DayBadge(fast.date.dayOfMonth.toString(), fast.date.format(DateTimeFormatter.ofPattern("EEE", locale())))

    fun fastDetail(fast: QadaFast): String = string(R.string.qada_fast_for_year, fast.hijriYear)

    // endregion

    private fun string(id: Int, vararg args: Any): String = context.getString(id, *args)

    companion object {
        fun daysText(context: Context, days: Int): String =
            context.getString(if (days == 1) R.string.qada_day_count_one else R.string.qada_day_count, days)
    }
}
