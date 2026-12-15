package com.hasifofficial.hidayah

import android.app.Application
import com.hasifofficial.hidayah.core.models.ReadingBook
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.hasifofficial.hidayah.app.AppContainer
import com.hasifofficial.hidayah.core.notifications.NotificationResync
import com.hasifofficial.hidayah.core.prayer.PrayerRefreshing

class HidayahApplication : Application(), NotificationResync, PrayerRefreshing {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Before any screen reads the reading settings.
        ReadingBook.splitReadingSettingsIfNeeded(container.storage)
        container.syncNotifications()
        container.widgetRefresher.publishPreviewsIfNeeded()
        // Redraw placed Tracker widgets, e.g. ones still showing an older version's layout.
        container.widgetRefresher.trackerChanged()
        container.widgetRefresher.prayerChanged()
        // On launch and whenever the app comes back to the foreground (not on every activity start,
        // so folding or rotating doesn't download again).
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = container.refreshFlagsAndPrayerTimes()
        })
    }

    override fun resyncNotifications() = container.syncNotifications()

    override fun prayerNotificationsDue() = container.prayerManager.notificationsDue()

    /** In the background location can't be had, so the last place is used. */
    override suspend fun refreshPrayerTimes() = container.prayerManager.refresh(locating = false)
}
