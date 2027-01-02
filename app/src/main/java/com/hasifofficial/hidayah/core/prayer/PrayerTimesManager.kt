package com.hasifofficial.hidayah.core.prayer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hasifofficial.hidayah.core.models.prayer.Moment
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.models.prayer.PrayerDay
import com.hasifofficial.hidayah.core.models.prayer.PrayerMoment
import com.hasifofficial.hidayah.core.models.prayer.PrayerPlace
import com.hasifofficial.hidayah.core.models.prayer.PrayerPlaceMode
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.models.prayer.PrayerSettings
import com.hasifofficial.hidayah.core.models.prayer.PrayerTimesSource
import com.hasifofficial.hidayah.core.models.prayer.zoneIdOf
import com.hasifofficial.hidayah.core.networking.HostedTimetableServiceable
import com.hasifofficial.hidayah.core.networking.PrayerTimesQuery
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.core.qibla.QiblaCoordinate
import com.hasifofficial.hidayah.core.qibla.QiblaMath
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * The prayer times facade: the user's settings, the downloaded timetable and everything that
 * follows from them (the widget and the azan notifications).
 *
 * A timetable covers several weeks and is kept on the device, so times show offline. Nothing is
 * downloaded until the user sets up a place. Its state is Compose snapshot state. Main thread only.
 *
 * @param storage holds the settings. [cache] holds the timetable and JAKIM's zones, which aren't worth backing up.
 * @param scope outlives any one screen, on the main thread.
 */
class PrayerTimesManager(
    private val storage: Storage,
    private val cache: Storage,
    private val loader: PrayerTimetableLoader,
    private val hosted: HostedTimetableServiceable,
    private val locator: PrayerLocating,
    private val scheduler: PrayerNotificationScheduler,
    private val scope: CoroutineScope,
    private val now: () -> Instant = Instant::now,
) {
    enum class Problem {
        LOCATION_DENIED,

        /** Location is off for the whole device. */
        LOCATION_TURNED_OFF,
        LOCATION_UNAVAILABLE,

        /** The download failed; times saved earlier still show. */
        DOWNLOAD_FAILED,

        /** The sun doesn't rise or set normally here, so there are no times to go by. */
        NO_TIMES,
    }

    var settings by mutableStateOf(storage.getObject(Storage.Key.prayerSettings, PrayerSettings.serializer()) ?: PrayerSettings())
        private set
    private var timetable by mutableStateOf(cache.getObject(Storage.Key.prayerTimetable, PrayerTimetable.serializer()))
    var schedule by mutableStateOf<PrayerSchedule?>(null)
        private set

    /** JAKIM's zones: the bundled list until a later one downloads. */
    var zones by mutableStateOf(
        cache.getObject(Storage.Key.jakimZones, JakimZoneList.serializer())?.takeIf { it.replaces(JakimZoneList.bundled) }
            ?: JakimZoneList.bundled,
    )
        private set
    var isRefreshing by mutableStateOf(false)
        private set
    var problem by mutableStateOf<Problem?>(null)
        private set

    /** Follows the feature flag. While off nothing is scheduled or shown on the widget, but the settings are kept. */
    var isEnabled by mutableStateOf(false)
        private set

    /** The schedule while the feature is on, for the widget and notifications. */
    val sharedSchedule: PrayerSchedule? get() = schedule.takeIf { isEnabled }

    /** Called when the shared schedule may have changed, for the widget. */
    var onChange: (() -> Unit)? = null

    private var refreshing: Deferred<Unit>? = null
    private var needsAnotherRefresh = false
    private var nextZonesCheck: Instant? = null

    init {
        adoptZones()
    }

    /** Whether the user has chosen where the times are for. */
    val hasPlace: Boolean get() = settings.placeMode != null

    /** The JAKIM zone the settings lead to; null when JAKIM's times don't apply. */
    val jakimZone: JakimZone? get() = basis?.takeIf { it.usesJakim }?.jakimZone?.let(zones::zone)

    /** The Kemenag city the settings lead to; null when Kemenag's times don't apply. */
    val kemenagCity: KemenagCity?
        get() = basis?.takeIf { it.authority == PrayerAuthority.KEMENAG }?.kemenagCity?.let(KemenagCity::city)

    /** The latest of the five prayers to have begun; null while the feature is off or there are no times for today. */
    fun latestPrayer(): PrayerMoment? {
        val schedule = sharedSchedule ?: return null
        val date = now()
        return if (schedule.day(date) == null) null else schedule.latestPrayer(date)
    }

    // region Feature flag

    fun updateEnabled(enabled: Boolean) {
        if (enabled == isEnabled) return
        isEnabled = enabled
        publish()
    }

    /** Clears what an earlier launch left behind when the feature starts off, such as the next azan's alarm. */
    fun clearIfDisabled() {
        if (!isEnabled) publish()
    }

    // endregion

    // region Settings

    /** Changes the settings, and downloads again when the times themselves change. */
    fun update(change: (PrayerSettings) -> PrayerSettings) {
        val changed = change(settings)
        if (!save(if (changed.jakimZone != settings.jakimZone) changed.copy(jakimZoneList = zones.version) else changed)) return
        schedule = timetable?.schedule(settings, zones)
        publish()
        if (basis != null && basis != timetable?.basis) scope.launch { refresh(locating = false) }
    }

    private fun save(value: PrayerSettings): Boolean {
        if (value == settings) return false
        settings = value
        storage.putObject(Storage.Key.prayerSettings, PrayerSettings.serializer(), value)
        return true
    }

    /** Follows the device. The screen asks for location access first. */
    suspend fun useCurrentLocation() {
        val place = try {
            locator.currentPlace()
        } catch (e: PrayerLocationException) {
            problem = problemFor(e)
            return
        }
        problem = null
        update { it.copy(placeMode = PrayerPlaceMode.AUTOMATIC, place = place, jakimZone = null, kemenagCity = null) }
        refresh(locating = false)
    }

    /** The user refused location access. */
    fun locationDenied() {
        problem = Problem.LOCATION_DENIED
    }

    suspend fun usePlace(place: PrayerPlace) {
        problem = null
        val confirmed = locator.confirmTimeZone(place)
        update { it.copy(placeMode = PrayerPlaceMode.MANUAL, place = confirmed, jakimZone = null, kemenagCity = null) }
        refresh(locating = false)
    }

    suspend fun places(text: String): List<PrayerPlace> = locator.places(text)

    // endregion

    // region Refreshing

    /**
     * Brings the times up to date. Follows the device first when [locating], and only downloads
     * when the saved timetable can't be used. A refresh already running is joined, then run once
     * more in case the settings changed under it.
     */
    suspend fun refresh(locating: Boolean = true) {
        if (!isEnabled || !hasPlace) return
        refreshing?.let {
            needsAnotherRefresh = true
            it.await()
            return
        }
        isRefreshing = true
        // In the manager's scope, so leaving the screen that asked doesn't stop it.
        val task = scope.async {
            try {
                var locates = locating
                do {
                    needsAnotherRefresh = false
                    performRefresh(locates)
                    locates = false
                } while (needsAnotherRefresh)
            } finally {
                refreshing = null
                isRefreshing = false
            }
        }
        if (task.isActive) refreshing = task
        task.await()
    }

    private suspend fun performRefresh(locating: Boolean) {
        val locationProblem = if (locating && settings.placeMode == PrayerPlaceMode.AUTOMATIC) followDevice() else null
        refreshZones()

        val basis = basis
        val place = settings.place
        if (basis == null || place == null) {
            problem = locationProblem
            return
        }

        if (timetable?.covers(basis, now()) == true) {
            settle(locationProblem)
            return
        }

        val result = try {
            loader.load(basis, from = now().minus(1, ChronoUnit.DAYS), days = TIMETABLE_DAYS)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            problem = Problem.DOWNLOAD_FAILED
            publish()
            return
        }
        // The settings moved on while this downloaded; the refresh they asked for replaces it.
        if (basis != this.basis) return

        val downloaded = PrayerTimetable(
            basis = basis,
            placeName = place.name,
            methodName = result.methodName,
            days = result.days,
            downloadedAt = now(),
            source = result.source,
            isFallback = result.isFallback,
        )
        timetable = downloaded
        cache.putObject(Storage.Key.prayerTimetable, PrayerTimetable.serializer(), downloaded)
        schedule = downloaded.schedule(settings, zones)
        settle(locationProblem)
    }

    private fun settle(locationProblem: Problem?) {
        problem = if (schedule?.day(now()) == null) Problem.NO_TIMES else locationProblem
        publish()
    }

    /** Looks for a later list of JAKIM's zones now and then, while it matters. Without an answer the list already here is kept. */
    private suspend fun refreshZones() {
        if (basis?.usesJakim != true) return
        if (nextZonesCheck?.let { now() < it } == true) return
        val list = try {
            hosted.getJakimZones()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        nextZonesCheck = now().plus(if (list == null) ZONES_RETRY_AGE else ZONES_AGE)
        if (list == null || !list.replaces(zones)) return
        zones = list
        cache.putObject(Storage.Key.jakimZones, JakimZoneList.serializer(), list)
        adoptZones()
    }

    /** Brings the chosen zone and the saved times in line with [zones]. */
    private fun adoptZones() {
        save(settings.adopting(zones))
        // These could be another area's times, so none show until the right ones download.
        if (timetable?.isForReassignedZone(zones) == true) timetable = null
        schedule = timetable?.schedule(settings, zones)
    }

    /** Moves the place to the device's when it has gone far enough. */
    private suspend fun followDevice(): Problem? {
        val found = try {
            locator.currentPlace()
        } catch (e: PrayerLocationException) {
            val problem = problemFor(e)
            // With a place already known, a missed fix isn't worth a warning; losing access is,
            // since the place stops following.
            return problem.takeIf { it == Problem.LOCATION_DENIED || settings.place == null }
        }
        if (settings.placeMode == PrayerPlaceMode.AUTOMATIC && hasMoved(found)) save(settings.copy(place = found))
        return null
    }

    private fun hasMoved(place: PrayerPlace): Boolean {
        val current = settings.place ?: return true
        if (current.timeZoneId != place.timeZoneId) return true
        return QiblaMath.distance(
            QiblaCoordinate(current.latitude, current.longitude),
            QiblaCoordinate(place.latitude, place.longitude),
        ) > MOVED_METERS
    }

    /** What the current settings ask the API for; null without a place. */
    private val basis: PrayerTimesQuery.Basis?
        get() {
            val place = settings.place ?: return null
            val zone = if (JakimZone.covers(place.timeZoneId)) {
                settings.jakimZone ?: zones.nearest(place.latitude, place.longitude)?.id
            } else {
                null
            }
            val city = if (KemenagCity.covers(place.timeZoneId)) {
                settings.kemenagCity?.let(KemenagCity::city)?.id ?: KemenagCity.nearest(place.latitude, place.longitude)?.id
            } else {
                null
            }
            return PrayerTimesQuery.Basis(
                latitude = place.latitude,
                longitude = place.longitude,
                timeZoneId = place.timeZoneId,
                methodId = settings.methodId,
                asrMethod = settings.asrMethod,
                highLatitudeRule = settings.highLatitudeRule,
                jakimZone = zone,
                kemenagCity = city,
                jakimZoneList = if (zone == null) null else zones.version,
            )
        }

    private fun problemFor(e: PrayerLocationException): Problem = when (e.reason) {
        PrayerLocationException.Reason.DENIED -> Problem.LOCATION_DENIED
        PrayerLocationException.Reason.TURNED_OFF -> Problem.LOCATION_TURNED_OFF
        PrayerLocationException.Reason.UNAVAILABLE -> Problem.LOCATION_UNAVAILABLE
    }

    // endregion

    // region Publishing

    /** Hands the schedule to the notifications and the widget. */
    private fun publish() {
        syncNotifications()
        onChange?.invoke()
    }

    /** Posts what is due and sets the alarm for the next notification, for example after a reboot. */
    fun syncNotifications() = scheduler.sync(sharedSchedule, settings, now())

    /** The alarm went off. The widget is redrawn too, since a prayer has usually just begun. */
    fun notificationsDue() = publish()

    // endregion

    companion object {
        /** Days downloaded at a time, starting from yesterday. */
        const val TIMETABLE_DAYS = 45

        /** Downloads again once fewer days than this are left. */
        const val MINIMUM_DAYS_AHEAD = 14L

        /** How far the device moves before the place changes. */
        const val MOVED_METERS = 5_000.0

        /** How long until the server is asked for JAKIM's zones again. */
        private val ZONES_AGE: Duration = Duration.ofHours(6)

        /** The same, when it couldn't be reached. */
        private val ZONES_RETRY_AGE: Duration = Duration.ofHours(1)
    }
}

/** The times as downloaded, before the user's adjustments. */
@Serializable
data class PrayerTimetable(
    val basis: PrayerTimesQuery.Basis,
    val placeName: String,
    val methodName: String? = null,
    val days: List<PrayerDay>,
    val downloadedAt: Moment,
    val source: PrayerTimesSource = PrayerTimesSource.ALADHAN,
    val isFallback: Boolean = false,
) {
    /** Whether these are e-Solat's times for a code saved before JAKIM gave it to another area. */
    fun isForReassignedZone(zones: JakimZoneList): Boolean =
        source == PrayerTimesSource.E_SOLAT && basis.jakimZone != null &&
            zones.wasReassigned(basis.jakimZone, basis.jakimZoneList ?: 1)

    fun schedule(settings: PrayerSettings, zones: JakimZoneList): PrayerSchedule {
        // The official area the times are for, when it isn't just the place.
        val zoneName = when (source) {
            PrayerTimesSource.E_SOLAT -> basis.jakimZone?.let(zones::zone)?.name
            PrayerTimesSource.KEMENAG -> basis.kemenagCity?.let(KemenagCity::city)?.name
            PrayerTimesSource.MUIS, PrayerTimesSource.ALADHAN -> null
        }
        return PrayerSchedule(
            placeName = placeName,
            timeZoneId = basis.timeZoneId,
            days = days.map { it.adjusted(settings.adjustments) },
            hidden = Prayer.optional.filter(settings::isHidden),
            zoneName = zoneName,
        )
    }

    /** Whether these times answer [basis] for long enough to skip a download. */
    fun covers(basis: PrayerTimesQuery.Basis, now: Instant): Boolean {
        if (basis != this.basis) return false
        val age = Duration.between(downloadedAt, now)
        if (age.isNegative || age >= (if (isFallback) FALLBACK_AGE else MAXIMUM_AGE)) return false

        val zone = zoneIdOf(basis.timeZoneId)
        val today = PrayerSchedule.dayKey(now, zone)
        val ahead = PrayerSchedule.dayKey(now.plus(PrayerTimesManager.MINIMUM_DAYS_AHEAD, ChronoUnit.DAYS), zone)
        val last = days.lastOrNull()?.dayKey
        if (last != null && last >= ahead && days.any { it.dayKey == today }) return true
        // A place with days that have no times (near the poles) would otherwise download on every refresh.
        return age < Duration.ofDays(1)
    }

    companion object {
        /** Authorities revise their times now and then. */
        private val MAXIMUM_AGE: Duration = Duration.ofDays(7)

        /** How long Aladhan stands in before e-Solat is asked again. */
        private val FALLBACK_AGE: Duration = Duration.ofHours(1)
    }
}
