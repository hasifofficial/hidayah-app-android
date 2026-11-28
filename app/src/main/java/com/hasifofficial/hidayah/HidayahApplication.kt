package com.hasifofficial.hidayah

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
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
        // On launch and whenever the app comes back to the foreground (not on every activity start,
        // so folding or rotating doesn't download again).
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = container.refreshFeatureFlags()
        })
    }

    override fun resyncNotifications() = container.syncNotifications()
}
