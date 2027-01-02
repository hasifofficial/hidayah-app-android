package com.hasifofficial.hidayah.app

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.navigation.AppRouter
import com.hasifofficial.hidayah.app.navigation.DeeplinkManager
import com.hasifofficial.hidayah.core.diagnostics.CrashReporting
import com.hasifofficial.hidayah.core.fasting.QadaFastingManager
import com.hasifofficial.hidayah.core.featureflags.FeatureFlags
import com.hasifofficial.hidayah.core.haid.HaidManager
import com.hasifofficial.hidayah.core.models.NotificationIdentifier
import com.hasifofficial.hidayah.core.networking.ApiClient
import com.hasifofficial.hidayah.core.featureflags.DeviceId
import com.hasifofficial.hidayah.core.networking.FeatureService
import com.hasifofficial.hidayah.core.networking.SurahCatalog
import com.hasifofficial.hidayah.core.networking.SurahService
import com.hasifofficial.hidayah.core.notifications.AndroidNotificationScheduler
import com.hasifofficial.hidayah.core.notifications.NotificationScheduling
import com.hasifofficial.hidayah.core.notifications.RepeatingNotification
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import com.hasifofficial.hidayah.core.networking.ESolatService
import com.hasifofficial.hidayah.core.networking.HostedTimetableService
import com.hasifofficial.hidayah.core.networking.PrayerTimesService
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.core.prayer.AndroidPrayerLocator
import com.hasifofficial.hidayah.core.prayer.PrayerNotificationScheduler
import com.hasifofficial.hidayah.core.prayer.PrayerRefreshJob
import com.hasifofficial.hidayah.core.prayer.PrayerTimesManager
import com.hasifofficial.hidayah.core.prayer.PrayerTimetableLoader
import com.hasifofficial.hidayah.core.rakaat.RakaatSuggestion
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.core.tracker.TaskManager
import com.hasifofficial.hidayah.core.tracker.TrackerNotificationScheduler
import com.hasifofficial.hidayah.widget.WidgetRefresher
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.io.File
import java.time.DayOfWeek

/**
 * The composition root: builds services and shared state once per process.
 * Screens get it through [LocalAppContainer] and pass what they need to their ViewModels.
 */
class AppContainer(val context: Context) {
    /** Work that outlives any one screen, on the main thread. */
    private val appScope = MainScope()

    val storage = Storage(context)
    /** Per-install flags, left out of Auto Backup (see res/xml/backup_rules.xml) so a reinstall starts fresh. */
    val deviceStorage = Storage(context, Storage.DEVICE_STATE_FILE)
    val store = HidayahStore(context, storage)
    val notificationCenter: NotificationScheduling = AndroidNotificationScheduler(context)
    val trackerScheduler = TrackerNotificationScheduler(context, notificationCenter, storage)
    val taskManager = TaskManager(store, trackerScheduler, storage)
    val qadaManager = QadaFastingManager(store)
    val haidManager = HaidManager(store, qadaManager, storage)

    val apiClient = ApiClient()
    val surahService = SurahService(apiClient)
    val surahCatalog = SurahCatalog(File(context.cacheDir, "surah-catalog.json"))

    /**
     * The remote feature flags, as Compose state. The last good file is a download cache, kept in
     * [deviceStorage] so a restore never brings back an old one.
     */
    val featureFlags = FeatureFlags(deviceStorage, FeatureService(apiClient, deviceId = DeviceId.get(deviceStorage)))

    private val prayerService = PrayerTimesService(apiClient)
    private val hostedService = HostedTimetableService(apiClient)
    val prayerManager = PrayerTimesManager(
        storage = storage,
        cache = deviceStorage,
        loader = PrayerTimetableLoader(prayerService, ESolatService(apiClient), hostedService),
        hosted = hostedService,
        locator = AndroidPrayerLocator(context, prayerService::getTimeZone),
        scheduler = PrayerNotificationScheduler(context, deviceStorage),
        scope = appScope,
    )

    val widgetRefresher = WidgetRefresher(
        context,
        dayStartMinutes = { taskManager.dayStartMinutes },
        prayerSchedule = { prayerManager.sharedSchedule },
    )

    /** The prayer the Rakaat counter suggests; here because it outlives its screen. */
    val rakaatSuggestion = RakaatSuggestion(prayerManager::latestPrayer)

    val router = AppRouter()
    val deeplinkManager = DeeplinkManager(router)

    init {
        // The flags saved last time, so a link opened at launch already respects them;
        // RootScreen applies each download after that.
        router.apply(featureFlags.availability)
        taskManager.onDataSaved = widgetRefresher::trackerChanged
        prayerManager.onChange = {
            widgetRefresher.prayerChanged()
            PrayerRefreshJob.sync(context, enabled = prayerManager.isEnabled && prayerManager.hasPlace)
        }
        prayerManager.updateEnabled(featureFlags.isEnabled(AppFeature.PRAYER))
        prayerManager.clearIfDisabled()
        store.loadError?.let { error ->
            CrashReporting.record(context, error)
            router.errorMessage = context.getString(R.string.common_error_storage_unavailable)
        }
    }

    /**
     * Downloads the feature flags in the background, then brings prayer times up to date under what
     * they say; called on launch and on returning to the foreground.
     */
    fun refreshFlagsAndPrayerTimes() {
        appScope.launch {
            featureFlags.refresh()
            prayerManager.updateEnabled(featureFlags.isEnabled(AppFeature.PRAYER))
            prayerManager.refresh()
        }
    }

    /** Reschedules repeating reminders and the next azan from the saved preferences. */
    fun syncNotifications() {
        prayerManager.syncNotifications()
        scheduleKahfReminder()
        trackerScheduler.syncDailyCheer()
    }

    fun scheduleKahfReminder() {
        val id = NotificationIdentifier.KAHF_REMINDER
        if (storage.getBoolean(Storage.Key.allowKahfReminder, true)) {
            notificationCenter.schedule(
                RepeatingNotification(
                    identifier = id,
                    title = context.getString(R.string.push_notification_kahf_reminder_title),
                    body = context.getString(R.string.push_notification_kahf_reminder_body),
                    url = "hidayahapp://inAppDeeplink/quran/18",
                    hour = 9,
                    minute = 0,
                    dayOfWeek = DayOfWeek.FRIDAY,
                ),
            )
        } else {
            notificationCenter.cancel(id)
        }
    }
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer not provided") }
