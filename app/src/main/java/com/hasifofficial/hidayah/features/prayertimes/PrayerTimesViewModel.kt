package com.hasifofficial.hidayah.features.prayertimes

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.models.prayer.PrayerDay
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.models.prayer.PrayerTimesSource
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.core.prayer.PrayerTimesManager
import com.hasifofficial.hidayah.features.home.HomeDateFormatter
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The Prayer Times screen: which day it shows, and the actions on it. */
class PrayerTimesViewModel(
    val manager: PrayerTimesManager,
    private val storage: Storage,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {
    sealed interface Content {
        /** No place chosen yet. */
        data object SetUp : Content
        data object Loading : Content

        /** A place, but no times for it. */
        data object Unavailable : Content
        data class Times(val schedule: PrayerSchedule) : Content
    }

    /** Days from today the list shows; 0 is today. */
    var dayOffset by mutableIntStateOf(0)
        private set
    var isLocating by mutableStateOf(false)
        private set

    /** The user pulled to refresh. */
    var isPulling by mutableStateOf(false)
        private set

    private var hidesExactAlarmNotice by mutableStateOf(storage.getBoolean(Storage.Key.prayerExactAlarmDismissed, false))

    val content: Content
        get() {
            if (!manager.hasPlace) return Content.SetUp
            val schedule = manager.schedule
            return when {
                schedule?.day(now()) != null -> Content.Times(schedule)
                manager.isRefreshing -> Content.Loading
                else -> Content.Unavailable
            }
        }

    /**
     * Whether the setup (notifications, azan, wording and sunnah times) shows over the screen:
     * until it is done, and once to people who set up a place before it existed.
     */
    val needsSetup: Boolean get() = !manager.settings.hasCompletedSetup

    @get:StringRes
    val problemRes: Int? get() = manager.problem?.let(PrayerTimesFormatter::problem)

    /** Where the shown day's times come from. */
    @get:StringRes
    val sourceRes: Int?
        get() = when (shownDay?.source) {
            null -> null
            PrayerTimesSource.E_SOLAT -> R.string.prayer_source_esolat
            PrayerTimesSource.MUIS -> R.string.prayer_source_muis
            PrayerTimesSource.KEMENAG -> R.string.prayer_source_kemenag
            PrayerTimesSource.ALADHAN -> R.string.prayer_source_aladhan
        }

    /** The website of the shown day's source. */
    val sourceUrl: String? get() = shownDay?.source?.website

    // region Days

    private val today: LocalDate get() = now().atZone(manager.schedule?.zone ?: ZoneId.systemDefault()).toLocalDate()

    private val shownDate: LocalDate get() = today.plusDays(dayOffset.toLong())

    private fun day(date: LocalDate): PrayerDay? = manager.schedule?.day(date.toString())

    val shownDay: PrayerDay? get() = day(shownDate)

    val isToday: Boolean get() = dayOffset == 0

    val canGoBack: Boolean get() = day(shownDate.minusDays(1)) != null
    val canGoForward: Boolean get() = day(shownDate.plusDays(1)) != null

    fun goBack() {
        if (canGoBack) dayOffset--
    }

    fun goForward() {
        if (canGoForward) dayOffset++
    }

    fun goToToday() {
        dayOffset = 0
    }

    /** "Today", "Tomorrow" or "Yesterday"; null for other days, which show [gregorianText]. */
    @get:StringRes
    val dayTitleRes: Int?
        get() = when (dayOffset) {
            0 -> R.string.prayer_day_today
            1 -> R.string.prayer_day_tomorrow
            -1 -> R.string.prayer_day_yesterday
            else -> null
        }

    val gregorianText: String get() = HomeDateFormatter.gregorian(shownDate)

    /** For `home_hijri_date_format`. */
    val hijriText: String get() = HomeDateFormatter.hijri(shownDate)

    // endregion

    // region Notifications

    fun notifies(prayer: Prayer): Boolean = manager.settings.notificationsEnabled && manager.settings.notifies(prayer)

    fun toggleNotification(prayer: Prayer) {
        val turnsOn = !notifies(prayer)
        manager.update { current ->
            var settings = current
            if (turnsOn && !settings.notificationsEnabled) {
                // Turning one on shouldn't bring back the others.
                settings = Prayer.entries.filter { it.canNotify }
                    .fold(settings.copy(notificationsEnabled = true)) { result, each -> result.withNotifies(each, false) }
            }
            settings.withNotifies(prayer, turnsOn)
        }
    }

    /** Whether to offer exact alarms, so the azan isn't late. */
    fun offersExactAlarms(canScheduleExact: Boolean): Boolean =
        !canScheduleExact && !hidesExactAlarmNotice && Prayer.entries.any(::notifies)

    fun dismissExactAlarmNotice() {
        hidesExactAlarmNotice = true
        storage.putBoolean(Storage.Key.prayerExactAlarmDismissed, true)
    }

    // endregion

    // region Actions

    fun useCurrentLocation() {
        if (isLocating) return
        isLocating = true
        viewModelScope.launch {
            try {
                manager.useCurrentLocation()
            } finally {
                isLocating = false
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { manager.refresh() }
    }

    fun pullToRefresh() {
        if (isPulling) return
        isPulling = true
        viewModelScope.launch {
            try {
                manager.refresh()
            } finally {
                isPulling = false
            }
        }
    }

    // endregion
}
