package com.hasifofficial.hidayah.features.prayertimes.settings

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.AsrMethod
import com.hasifofficial.hidayah.core.models.prayer.AzanSound
import com.hasifofficial.hidayah.core.models.prayer.HighLatitudeRule
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.models.prayer.PrayerCalculationMethod
import com.hasifofficial.hidayah.core.models.prayer.PrayerMessageTone
import com.hasifofficial.hidayah.core.models.prayer.PrayerPlace
import com.hasifofficial.hidayah.core.models.prayer.PrayerPlaceMode
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.models.prayer.PrayerSettings
import com.hasifofficial.hidayah.core.prayer.JakimZone
import com.hasifofficial.hidayah.core.prayer.KemenagCity
import com.hasifofficial.hidayah.core.prayer.PrayerTimeText
import com.hasifofficial.hidayah.core.prayer.PrayerTimesManager
import com.hasifofficial.hidayah.features.prayertimes.PrayerTimesFormatter
import com.hasifofficial.hidayah.shared.ui.forms.ItemSelector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant

/** The pickers the prayer settings open. */
enum class PrayerSelection(@StringRes val titleRes: Int, @StringRes val searchPromptRes: Int? = null) {
    METHOD(R.string.prayer_setting_method_title),
    ZONE(R.string.prayer_setting_zone_title),

    /** Long enough to want a search field. */
    CITY(R.string.prayer_setting_city_title, R.string.prayer_city_search),
    ASR(R.string.prayer_setting_asr_title),
    HIGH_LATITUDE(R.string.prayer_setting_high_latitude_title),
    REMINDER(R.string.prayer_setting_reminder_title),
    TONE(R.string.prayer_setting_tone_title),
}

/** Prayer time settings, shared by its four screens. [context] is the application's, for wording. */
class PrayerSettingsViewModel(val manager: PrayerTimesManager, private val context: Context) : ViewModel() {
    sealed interface SearchState {
        data object Idle : SearchState
        data object Searching : SearchState
        data class Results(val places: List<PrayerPlace>) : SearchState
        data object Failed : SearchState
    }

    var isLocating by mutableStateOf(false)
        private set
    var searchState by mutableStateOf<SearchState>(SearchState.Idle)
        private set

    /** A search result was chosen and is being set up. */
    var isSelectingPlace by mutableStateOf(false)
        private set

    private var searchJob: Job? = null
    private var player: MediaPlayer? = null

    val settings: PrayerSettings get() = manager.settings

    // region Values

    val placeValue: String
        get() = settings.place?.takeIf { settings.placeMode != null }?.name ?: context.getString(R.string.prayer_place_not_set)

    val isAutomaticPlace: Boolean get() = settings.placeMode == PrayerPlaceMode.AUTOMATIC

    val methodValue: String
        get() = settings.methodId?.let(PrayerCalculationMethod::name) ?: context.getString(R.string.prayer_method_automatic)

    /** Only Malaysia has JAKIM zones; null hides the setting. */
    val zoneValue: String?
        get() {
            val zone = manager.jakimZone ?: return null
            return if (settings.jakimZone == null) context.getString(R.string.prayer_zone_automatic_format, zone.id) else zone.id
        }

    /** Only Indonesia has Kemenag cities; null hides the setting. */
    val cityValue: String?
        get() {
            val city = manager.kemenagCity ?: return null
            return if (settings.kemenagCity == null) context.getString(R.string.prayer_zone_automatic_format, city.name) else city.name
        }

    val reminderValue: String get() = PrayerTimesFormatter.reminder(context, settings.reminderMinutes)

    val toneValue: String get() = context.getString(settings.messageTone.titleRes)

    val notificationsValue: String
        get() {
            if (!settings.notificationsEnabled) return context.getString(R.string.prayer_notifications_off)
            val count = Prayer.obligatory.count(settings::notifies)
            return if (count == Prayer.obligatory.size) {
                context.getString(R.string.prayer_notifications_all)
            } else {
                context.getString(R.string.prayer_notifications_some, count, Prayer.obligatory.size)
            }
        }

    // endregion

    // region Selections

    fun items(selection: PrayerSelection): List<ItemSelector<Unit>> = when (selection) {
        PrayerSelection.METHOD -> listOf(choice(context.getString(R.string.prayer_method_automatic_choice), "")) +
            PrayerCalculationMethod.all.map { choice(it.name, it.id.toString()) }
        PrayerSelection.ZONE -> listOf(choice(context.getString(R.string.prayer_zone_automatic_choice), "")) +
            JakimZone.all.map { choice("${it.id} · ${it.name}", it.id) }
        PrayerSelection.CITY -> listOf(choice(context.getString(R.string.prayer_city_automatic_choice), "")) +
            KemenagCity.all.map { choice("${it.name} · ${it.province}", it.id) }
        PrayerSelection.ASR -> AsrMethod.entries.map { choice(context.getString(it.titleRes), it.name) }
        PrayerSelection.HIGH_LATITUDE -> HighLatitudeRule.entries.map { choice(context.getString(it.titleRes), it.name) }
        PrayerSelection.REMINDER -> PrayerSettings.REMINDER_CHOICES.map { choice(PrayerTimesFormatter.reminder(context, it), it.toString()) }
        PrayerSelection.TONE -> PrayerMessageTone.entries.map { choice(context.getString(it.titleRes), it.name) }
    }

    private fun choice(title: String, value: String) = ItemSelector<Unit>(title, value)

    fun selectedValue(selection: PrayerSelection): String = when (selection) {
        PrayerSelection.METHOD -> settings.methodId?.toString().orEmpty()
        PrayerSelection.ZONE -> settings.jakimZone.orEmpty()
        PrayerSelection.CITY -> settings.kemenagCity.orEmpty()
        PrayerSelection.ASR -> settings.asrMethod.name
        PrayerSelection.HIGH_LATITUDE -> settings.highLatitudeRule.name
        PrayerSelection.REMINDER -> settings.reminderMinutes.toString()
        PrayerSelection.TONE -> settings.messageTone.name
    }

    fun select(value: String, selection: PrayerSelection) = manager.update { settings ->
        when (selection) {
            PrayerSelection.METHOD -> settings.copy(methodId = value.toIntOrNull())
            PrayerSelection.ZONE -> settings.copy(jakimZone = JakimZone.zone(value)?.id)
            PrayerSelection.CITY -> settings.copy(kemenagCity = KemenagCity.city(value)?.id)
            PrayerSelection.ASR -> settings.copy(asrMethod = AsrMethod.valueOf(value))
            PrayerSelection.HIGH_LATITUDE -> settings.copy(highLatitudeRule = HighLatitudeRule.valueOf(value))
            PrayerSelection.REMINDER -> settings.copy(reminderMinutes = value.toIntOrNull() ?: 0)
            PrayerSelection.TONE -> settings.copy(messageTone = PrayerMessageTone.valueOf(value))
        }
    }

    // endregion

    // region Shown times

    fun isShown(prayer: Prayer): Boolean = !settings.isHidden(prayer)

    fun setShown(prayer: Prayer, shown: Boolean) = manager.update { it.withHidden(prayer, !shown) }

    val visibleSunnah: List<Prayer> get() = Prayer.sunnah.filter(::isShown)

    // endregion

    // region Adjustments

    fun adjust(prayer: Prayer, by: Int) = manager.update { it.withAdjustment(prayer, it.adjustment(prayer) + by) }

    fun resetAdjustments() = manager.update { it.copy(adjustments = emptyMap()) }

    /** The time with its adjustment, for today. */
    fun todayTime(prayer: Prayer): String? {
        val schedule = manager.schedule ?: return null
        val day = schedule.day(Instant.now()) ?: return null
        return PrayerTimeText.time(context, day.time(prayer), schedule.zone)
    }

    // endregion

    // region Notifications

    fun updateNotificationsEnabled(enabled: Boolean) = manager.update { it.copy(notificationsEnabled = enabled) }

    fun setNotifies(prayer: Prayer, notifies: Boolean) = manager.update { it.withNotifies(prayer, notifies) }

    /** The next notification's title and body as they will read, or ones for Maghrib before there are times. */
    fun messagePreview(now: Instant = Instant.now()): Pair<String, String> {
        val schedule = manager.schedule ?: PrayerSchedule.sample(now)
        val next = schedule.next(now)
        val prayer = next?.prayer ?: Prayer.MAGHRIB
        val time = next?.let { " · " + PrayerTimeText.time(context, it.date, schedule.zone) }.orEmpty()
        return context.getString(prayer.nameRes) + time to settings.messageTone.message(context, prayer, schedule.placeName)
    }

    fun selectAzan(sound: AzanSound) {
        if (!sound.isAvailable) return
        manager.update { it.copy(azanSound = sound) }
        preview(sound)
    }

    private fun preview(sound: AzanSound) {
        stopPreview()
        val recording = sound.recording(Prayer.DHUHR) ?: return
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
        player = MediaPlayer.create(context, recording, attributes, 0)?.apply {
            setOnCompletionListener { stopPreview() }
            start()
        }
    }

    fun stopPreview() {
        player?.release()
        player = null
    }

    // endregion

    // region Place

    /** Follows the device, then calls [onDone] if a place was found. */
    fun useCurrentLocation(onDone: () -> Unit) {
        if (isLocating) return
        isLocating = true
        viewModelScope.launch {
            try {
                manager.useCurrentLocation()
            } finally {
                isLocating = false
            }
            if (locationProblemRes == null) onDone()
        }
    }

    fun selectPlace(place: PrayerPlace, onDone: () -> Unit) {
        if (isSelectingPlace) return
        isSelectingPlace = true
        viewModelScope.launch {
            try {
                manager.usePlace(place)
            } finally {
                isSelectingPlace = false
            }
            onDone()
        }
    }

    @get:StringRes
    val locationProblemRes: Int?
        get() = when (val problem = manager.problem) {
            PrayerTimesManager.Problem.LOCATION_DENIED,
            PrayerTimesManager.Problem.LOCATION_TURNED_OFF,
            PrayerTimesManager.Problem.LOCATION_UNAVAILABLE,
            ->
                PrayerTimesFormatter.problem(problem)
            else -> null
        }

    /** Searches once the typing pauses. */
    fun search(text: String) {
        searchJob?.cancel()
        val query = text.trim()
        if (query.length < 2) {
            searchState = SearchState.Idle
            return
        }
        searchState = SearchState.Searching
        searchJob = viewModelScope.launch {
            delay(SEARCH_DELAY_MILLIS)
            searchState = try {
                SearchState.Results(manager.places(query))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                SearchState.Failed
            }
        }
    }

    // endregion

    override fun onCleared() = stopPreview()

    private companion object {
        const val SEARCH_DELAY_MILLIS = 400L
    }
}
