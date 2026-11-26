package com.hasifofficial.hidayah

import android.app.Application
import com.hasifofficial.hidayah.app.AppContainer
import com.hasifofficial.hidayah.core.notifications.NotificationResync

class HidayahApplication : Application(), NotificationResync {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.syncNotifications()
        container.widgetRefresher.publishPreviewsIfNeeded()
        // Redraw placed Tracker widgets, e.g. ones still showing an older version's layout.
        container.widgetRefresher.trackerChanged()
    }

    override fun resyncNotifications() = container.syncNotifications()
}
