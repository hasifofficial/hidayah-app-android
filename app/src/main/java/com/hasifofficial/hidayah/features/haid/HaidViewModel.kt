package com.hasifofficial.hidayah.features.haid

import android.content.Context
import android.icu.text.DateTimePatternGenerator
import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.features.home.HomeDateFormatter
import com.hasifofficial.hidayah.core.fasting.RamadanCalendar
import com.hasifofficial.hidayah.core.haid.HaidEstimate
import com.hasifofficial.hidayah.core.haid.HaidEstimateState
import com.hasifofficial.hidayah.core.haid.HaidManager
import com.hasifofficial.hidayah.core.models.fasting.QadaYear
import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.core.models.haid.HaidNotice
import com.hasifofficial.hidayah.core.models.haid.HaidPeriod
import com.hasifofficial.hidayah.core.models.haid.HaidQadaOffer
import com.hasifofficial.hidayah.core.models.haid.Madhab
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * State and wording for the Haid & Nifas screen and the forms pushed over it. The periods live in
 * [HaidManager]. [context] is the application context, used only for strings. View models can't
 * play haptics, so actions return null on success and the screen plays them.
 * Follows the iOS `HaidViewModel.swift`; keep the two in step.
 */
class HaidViewModel(
    val manager: HaidManager,
    private val context: Context,
    private val locale: () -> Locale = Locale::getDefault,
    /** Whether Qada Fasting is shown. The offers are hidden while it isn't, so days never go to a screen she can't open. */
    private val isQadaAvailable: () -> Boolean = { true },
) : ViewModel() {
    /** The card at the top: what is happening now. */
    data class Status(
        val kind: BleedingKind?,
        val title: String,
        val detail: String,
        /** For an ongoing haid: when it usually ends, if her past lengths say. */
        val expectedEnd: String? = null,
        /** For nifas: how far through the madhab maximum it is. */
        val progress: Double? = null,
    )

    data class EstimateCard(
        val title: String,
        /** The window, or null when there's no estimate yet. */
        val headline: String?,
        val countdown: String?,
        /** Why there is no estimate yet. Null once there is one: the stats card shows what it comes from. */
        val detail: String?,
        val mayFallInRamadan: Boolean,
        /** Whether the window has passed with no haid logged. */
        val isLate: Boolean = false,
    )

    /** Her cycle in numbers. */
    data class StatsCard(val tiles: List<Tile>, val footnote: String) {
        data class Tile(val label: String, val value: String)
    }

    data class HistoryRow(
        val id: UUID,
        val kind: BleedingKind,
        val title: String,
        val detail: String,
        val hasNotice: Boolean,
    )

    var isSetupPresented by mutableStateOf(false)

    /** A period waiting for her to confirm deleting it. */
    var periodPendingDeletion by mutableStateOf<HaidPeriod?>(null)

    /** Days she has chosen for each Qada offer, by offer id. */
    private val qadaDayChoices = mutableStateMapOf<String, Int>()

    fun onAppear() {
        manager.reload()
        if (!manager.hasCompletedSetup) isSetupPresented = true
    }

    // region Setup

    val madhab: Madhab get() = manager.madhab

    fun completeSetup(madhab: Madhab) {
        manager.updateMadhab(madhab)
        isSetupPresented = false
    }

    val privacyFooter: String get() = string(R.string.haid_privacy_footer, madhabName(madhab))

    // endregion

    // region Status

    val ongoingPeriod: HaidPeriod? get() = manager.ongoingPeriod

    val status: Status
        get() {
            val period = ongoingPeriod
                ?: return Status(kind = null, title = string(R.string.haid_status_none), detail = string(R.string.haid_status_none_detail))

            val day = manager.lengthInDays(period)
            val started = string(R.string.haid_status_started, dateText(period.startDate), hijriText(period.startDate))
            return when (period.kind) {
                BleedingKind.HAID -> Status(
                    kind = BleedingKind.HAID,
                    title = string(R.string.haid_status_haid_day, day),
                    detail = started,
                    expectedEnd = expectedEndText,
                )
                BleedingKind.NIFAS -> {
                    val maxDays = manager.rules.nifasMaxDays
                    Status(
                        kind = BleedingKind.NIFAS,
                        title = string(R.string.haid_status_nifas_day, day, maxDays),
                        detail = started,
                        progress = minOf(day.toDouble() / maxDays, 1.0),
                    )
                }
            }
        }

    private val expectedEndText: String?
        get() {
            val end = manager.expectedEnd ?: return null
            if (end == today) return string(R.string.haid_status_expected_end_today)
            return string(R.string.haid_status_expected_end, dateText(end))
        }

    /** Shown while a period is ongoing. */
    val guidance: String?
        get() = ongoingPeriod?.let {
            string(if (it.kind == BleedingKind.NIFAS) R.string.haid_guidance_nifas else R.string.haid_guidance_haid)
        }

    /** "Bleeding came back" shows while the latest period could still be reopened. */
    val canReopen: Boolean get() = manager.reopenablePeriod != null

    fun reopen() = manager.reopenLatest()

    /** Notices about the ongoing period, or the latest one. */
    val currentNotices: List<String>
        get() {
            val period = ongoingPeriod ?: manager.periods.lastOrNull() ?: return emptyList()
            return manager.notices(period).map(::noticeText)
        }

    // endregion

    // region Logging

    val today: LocalDate get() = manager.today

    /** Starts a period. Returns an error to show, or null once started. */
    fun start(kind: BleedingKind, date: LocalDate): String? = when (manager.start(kind, date)) {
        HaidManager.StartResult.STARTED -> null
        HaidManager.StartResult.ALREADY_ONGOING -> string(R.string.haid_error_already_ongoing)
        HaidManager.StartResult.IN_FUTURE -> string(R.string.haid_error_future)
        HaidManager.StartResult.OVERLAPS_PERIOD -> string(R.string.haid_error_overlap)
    }

    /** Ends the ongoing period. Returns an error to show, or null once ended. */
    fun end(date: LocalDate): String? = when (manager.end(date)) {
        HaidManager.EndResult.ENDED -> null
        HaidManager.EndResult.NOTHING_ONGOING -> string(R.string.haid_error_nothing_ongoing)
        HaidManager.EndResult.BEFORE_START -> string(R.string.haid_error_end_before_start)
        HaidManager.EndResult.IN_FUTURE -> string(R.string.haid_error_future)
    }

    /** Adds a whole period, or saves an edited one. Returns an error to show, or null once saved. */
    fun save(period: HaidPeriod, isNew: Boolean): String? = errorText(if (isNew) manager.add(period) else manager.save(period))

    fun period(id: UUID): HaidPeriod? = manager.periods.firstOrNull { it.id == id }

    /** Whether a period starting on [startDate] may be left ongoing: only when nothing else is ongoing or starts after it. */
    fun canBeOngoing(periodId: UUID?, startDate: LocalDate): Boolean =
        manager.periods.none { other -> other.id != periodId && (other.isOngoing || other.startDate.isAfter(startDate)) }

    fun confirmDeletion() {
        val period = periodPendingDeletion ?: return
        manager.delete(period.id)
        periodPendingDeletion = null
    }

    // endregion

    // region Ghusl

    val showsGhuslReminder: Boolean get() = manager.ghuslReminderPeriod != null

    /** The line above the ghusl reminder: which period has just ended. */
    val ghuslReason: String?
        get() = manager.ghuslReminderPeriod?.let {
            string(if (it.kind == BleedingKind.NIFAS) R.string.haid_ghusl_reason_nifas else R.string.haid_ghusl_reason_haid)
        }

    fun acknowledgeGhusl() = manager.acknowledgeGhusl()

    // endregion

    // region Qada

    val qadaOffers: List<HaidQadaOffer> get() = if (isQadaAvailable()) manager.qadaOffers else emptyList()

    fun qadaDays(offer: HaidQadaOffer): Int = qadaDayChoices[offer.id] ?: offer.days

    fun setQadaDays(days: Int, offer: HaidQadaOffer) {
        qadaDayChoices[offer.id] = days.coerceIn(1, QadaYear.MAX_OWED_DAYS)
    }

    fun qadaOfferMessage(offer: HaidQadaOffer): String =
        string(if (offer.kind == BleedingKind.NIFAS) R.string.haid_qada_message_nifas else R.string.haid_qada_message_haid, offer.hijriYear)

    fun qadaDaysText(offer: HaidQadaOffer): String = daysText(qadaDays(offer))

    fun addToQada(offer: HaidQadaOffer) {
        manager.addToQada(offer, qadaDays(offer))
        qadaDayChoices.remove(offer.id)
    }

    fun skipQadaOffer(offer: HaidQadaOffer) {
        manager.skipQadaOffer(offer)
        qadaDayChoices.remove(offer.id)
    }

    // endregion

    // region Estimate

    /** The next-haid card. Hidden while a period is ongoing and when the data is too old to mean anything. */
    val estimateCard: EstimateCard?
        get() {
            val title = string(R.string.haid_estimate_title)
            return when (val state = manager.estimate) {
                HaidEstimateState.Ongoing, HaidEstimateState.Stale -> null
                is HaidEstimateState.NeedsMorePeriods -> EstimateCard(
                    title = title,
                    headline = null,
                    countdown = null,
                    detail = string(
                        if (state.remaining == 1) R.string.haid_estimate_needs_one else R.string.haid_estimate_needs_more,
                        state.remaining,
                    ),
                    mayFallInRamadan = false,
                )
                is HaidEstimateState.PausedAfterNifas -> EstimateCard(
                    title = title,
                    headline = null,
                    countdown = null,
                    detail = string(R.string.haid_estimate_paused_nifas),
                    mayFallInRamadan = false,
                )
                is HaidEstimateState.Available -> {
                    val estimate = state.estimate
                    EstimateCard(
                        title = title,
                        headline = "${shortDateText(estimate.windowStart)} – ${shortDateText(estimate.windowEnd)}",
                        countdown = countdownText(estimate),
                        detail = null,
                        mayFallInRamadan = windowTouchesRamadan(estimate),
                        isLate = estimate.daysLate > 0,
                    )
                }
            }
        }

    /** Averages and range of her cycles. Hidden until a full cycle is logged. */
    val statsCard: StatsCard?
        get() {
            val stats = manager.cycleStats ?: return null
            val tiles = buildList {
                add(StatsCard.Tile(string(R.string.haid_stats_cycle_length), daysText(stats.cycleLength)))
                add(StatsCard.Tile(string(R.string.haid_stats_period_length), daysText(stats.periodLength)))
                // A range and regularity need at least two cycles to compare.
                if (stats.cyclesUsed >= 2) {
                    add(StatsCard.Tile(string(R.string.haid_stats_range), string(R.string.haid_stats_range_value, stats.shortestCycle, stats.longestCycle)))
                    add(
                        StatsCard.Tile(
                            string(R.string.haid_stats_regularity),
                            string(if (stats.isIrregular) R.string.haid_stats_irregular else R.string.haid_stats_regular),
                        ),
                    )
                }
            }
            val footnote = if (stats.cyclesUsed == 1) {
                string(R.string.haid_stats_footnote_one)
            } else {
                string(R.string.haid_stats_footnote, stats.cyclesUsed)
            }
            return StatsCard(tiles, footnote)
        }

    private fun countdownText(estimate: HaidEstimate): String {
        if (estimate.daysLate > 0) {
            return if (estimate.daysLate == 1) {
                string(R.string.haid_estimate_late_one)
            } else {
                string(R.string.haid_estimate_late, estimate.daysLate)
            }
        }
        val toStart = ChronoUnit.DAYS.between(today, estimate.windowStart)
        return when {
            toStart > 1 -> string(R.string.haid_estimate_in_days, toStart.toInt())
            toStart == 1L -> string(R.string.haid_estimate_tomorrow)
            else -> string(R.string.haid_estimate_now)
        }
    }

    private fun windowTouchesRamadan(estimate: HaidEstimate): Boolean {
        val length = ChronoUnit.DAYS.between(estimate.windowStart, estimate.windowEnd).coerceAtLeast(0)
        return (0..length).any { RamadanCalendar.ramadanYear(estimate.windowStart.plusDays(it)) != null }
    }

    // endregion

    // region History

    /** Every period, newest first. */
    val history: List<HistoryRow>
        get() = manager.periods.reversed().map { period ->
            val start = shortDateText(period.startDate)
            val title = period.endDate?.let { "$start – ${shortDateText(it)}" } ?: string(R.string.haid_history_ongoing, start)
            HistoryRow(
                id = period.id,
                kind = period.kind,
                title = title,
                detail = "${kindName(period.kind)} · ${daysText(manager.lengthInDays(period))}",
                hasNotice = manager.notices(period).isNotEmpty(),
            )
        }

    // endregion

    // region Wording

    fun noticeText(notice: HaidNotice): String = when (notice) {
        is HaidNotice.ShorterThanMinimum -> string(R.string.haid_notice_shorter, notice.days, madhabName(madhab))
        is HaidNotice.LongerThanMaximum -> string(
            if (notice.kind == BleedingKind.NIFAS) R.string.haid_notice_longer_nifas else R.string.haid_notice_longer_haid,
            notice.days,
            madhabName(madhab),
        )
        is HaidNotice.PurityShorterThanMinimum -> string(R.string.haid_notice_purity, notice.days, madhabName(madhab))
    }

    /** "Tue, 3 Nov". */
    fun dateText(date: LocalDate): String = gregorianFormat(date, "EEE d MMM", locale())

    /** "3 Nov". */
    fun shortDateText(date: LocalDate): String = gregorianFormat(date, "d MMM", locale())

    /** "12 Jumada II 1448 AH", the same Umm al-Qura text as the Home header. */
    fun hijriText(date: LocalDate): String =
        context.getString(R.string.home_hijri_date_format, HomeDateFormatter.hijri(date))

    fun madhabName(madhab: Madhab): String = madhabName(context, madhab)

    fun kindName(kind: BleedingKind): String = kindName(context, kind)

    fun daysText(days: Int): String = string(if (days == 1) R.string.haid_day_count_one else R.string.haid_day_count, days)

    fun errorText(result: HaidManager.SaveResult): String? = when (result) {
        HaidManager.SaveResult.SAVED -> null
        HaidManager.SaveResult.NOT_FOUND -> string(R.string.haid_error_not_found)
        HaidManager.SaveResult.END_BEFORE_START -> string(R.string.haid_error_end_before_start)
        HaidManager.SaveResult.IN_FUTURE -> string(R.string.haid_error_future)
        HaidManager.SaveResult.OVERLAPS_PERIOD -> string(R.string.haid_error_overlap)
    }

    // endregion

    private fun string(id: Int, vararg args: Any): String = context.getString(id, *args)

    companion object {
        fun madhabName(context: Context, madhab: Madhab): String = context.getString(
            when (madhab) {
                Madhab.SHAFII -> R.string.haid_madhab_shafii
                Madhab.HANAFI -> R.string.haid_madhab_hanafi
                Madhab.MALIKI -> R.string.haid_madhab_maliki
                Madhab.HANBALI -> R.string.haid_madhab_hanbali
            },
        )

        fun kindName(context: Context, kind: BleedingKind): String =
            context.getString(if (kind == BleedingKind.NIFAS) R.string.haid_kind_nifas else R.string.haid_kind_haid)

        /**
         * [date] in the Gregorian calendar from a [template] such as "EEE d MMM", laid out for
         * [locale] like the iOS `setLocalizedDateFormatFromTemplate`.
         */
        fun gregorianFormat(date: LocalDate, template: String, locale: Locale): String =
            format(date, template, ULocale.forLocale(locale).setKeywordValue("calendar", "gregorian"))

        /** [date] in the Umm al-Qura calendar from a [template] such as "d MMMM y", laid out for [locale]. */
        fun hijriFormat(date: LocalDate, template: String, locale: Locale): String =
            format(date, template, ULocale.forLocale(locale).setKeywordValue("calendar", "islamic-umalqura"))

        private fun format(date: LocalDate, template: String, locale: ULocale): String {
            val pattern = DateTimePatternGenerator.getInstance(locale).getBestPattern(template.filter(Char::isLetter))
            return SimpleDateFormat(pattern, locale).format(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()))
        }
    }
}
