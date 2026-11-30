package com.hasifofficial.hidayah.features.qada

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.fasting.QadaFastingManager
import com.hasifofficial.hidayah.core.models.fasting.QadaYear
import java.time.LocalDate

/** Log a Fast: logs a Qada fast today or on an earlier day. [context] is used only for strings. */
class QadaLogFastViewModel(private val manager: QadaFastingManager, private val context: Context) : ViewModel() {
    val today: LocalDate = manager.today

    /** Where the calendar starts: today, or yesterday once today is logged. */
    val initialDate: LocalDate = if (manager.hasLoggedToday) today.minusDays(1) else today

    /** Logs a fast on [date]. Returns an error to show, or null once the fast is logged. */
    fun logFast(date: LocalDate): String? = when (manager.logFast(date)) {
        is QadaFastingManager.LogResult.Logged -> null
        QadaFastingManager.LogResult.AlreadyLogged -> context.getString(R.string.qada_error_already_logged)
        QadaFastingManager.LogResult.InFuture -> context.getString(R.string.qada_error_future)
        QadaFastingManager.LogResult.NothingOwed -> context.getString(R.string.qada_error_nothing_owed)
    }
}

/**
 * The Ramadan editor: adds a Ramadan with the days owed, or, with [editingYear], changes or
 * removes that one. [context] is used only for strings.
 */
class QadaYearEditorViewModel(
    private val manager: QadaFastingManager,
    private val context: Context,
    editingYear: Int?,
) : ViewModel() {
    /** The Ramadan being edited, as it was when the editor opened; null when adding. */
    val editing: QadaYear? = editingYear?.let(manager.ledger::year)

    val isEditing: Boolean = editingYear != null

    /** True when the Ramadan to edit is no longer on the ledger. */
    val isMissing: Boolean = isEditing && editing == null

    /** The Hijri years that can be added, newest first. */
    val addableYears: List<Int> = if (isEditing) emptyList() else manager.availableYears()

    var hijriYear by mutableIntStateOf(editing?.hijriYear ?: addableYears.firstOrNull() ?: 0)
    var owedDays by mutableIntStateOf(editing?.owedDays ?: 1)

    /** Days already made up can't be owed away. */
    val minimumDays: Int = maxOf(editing?.madeUpDays ?: 0, 1)

    val canSave: Boolean get() = hijriYear > 0

    fun save() = manager.setOwedDays(owedDays, hijriYear)

    /** Removes the Ramadan and its fasts. Only call this once the user has confirmed. */
    fun remove() = manager.removeYear(hijriYear)

    fun yearTitle(hijriYear: Int): String = context.getString(R.string.qada_year_title, hijriYear)

    fun daysText(days: Int): String = QadaFastingViewModel.daysText(context, days)
}
