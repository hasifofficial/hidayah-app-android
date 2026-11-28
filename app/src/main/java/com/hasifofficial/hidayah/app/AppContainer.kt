package com.hasifofficial.hidayah.app

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.navigation.AppRouter
import com.hasifofficial.hidayah.app.navigation.DeeplinkManager
import com.hasifofficial.hidayah.core.diagnostics.CrashReporting
import com.hasifofficial.hidayah.core.fasting.QadaFastingManager
import com.hasifofficial.hidayah.core.models.NotificationIdentifier
import com.hasifofficial.hidayah.core.networking.ApiClient
import com.hasifofficial.hidayah.core.networking.SurahCatalog
import com.hasifofficial.hidayah.core.networking.SurahService
import com.hasifofficial.hidayah.core.notifications.AndroidNotificationScheduler
import com.hasifofficial.hidayah.core.notifications.NotificationScheduling
import com.hasifofficial.hidayah.core.notifications.RepeatingNotification
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.core.tracker.TaskManager
import com.hasifofficial.hidayah.core.tracker.TrackerNotificationScheduler
import com.hasifofficial.hidayah.widget.WidgetRefresher
import java.io.File
import java.time.DayOfWeek

/**
 * The composition root: builds services and shared state once per process.
 * Screens get it through [LocalAppContainer] and pass what they need to their ViewModels.
 */
class AppContainer(val context: Context) {
    val storage = Storage(context)
    /** Per-install flags, left out of Auto Backup (see res/xml/backup_rules.xml) so a reinstall starts fresh. */
    val deviceStorage = Storage(context, Storage.DEVICE_STATE_FILE)
    val store = HidayahStore(context, storage)
    val notificationCenter: NotificationScheduling = AndroidNotificationScheduler(context)
    val trackerScheduler = TrackerNotificationScheduler(context, notificationCenter, storage)
    val taskManager = TaskManager(store, trackerScheduler, storage)
    val qadaManager = QadaFastingManager(store)
    val widgetRefresher = WidgetRefresher(context, dayStartMinutes = { taskManager.dayStartMinutes })

    val apiClient = ApiClient()
    val surahService = SurahService(apiClient)
    val surahCatalog = SurahCatalog(File(context.cacheDir, "surah-catalog.json"))

    val router = AppRouter()
    val deeplinkManager = DeeplinkManager(router)

    init {
        taskManager.onDataSaved = widgetRefresher::trackerChanged
        store.loadError?.let { error ->
            CrashReporting.record(context, error)
            router.errorMessage = context.getString(R.string.common_error_storage_unavailable)
        }
    }

    /** Reschedules repeating reminders from the saved preferences. */
    fun syncNotifications() {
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
