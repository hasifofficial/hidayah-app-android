package com.hasifofficial.hidayah.core.tracker

import android.content.Context
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.NotificationIdentifier
import com.hasifofficial.hidayah.core.models.tracker.TrackerCheerState
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayRecord
import com.hasifofficial.hidayah.core.models.tracker.TrackerStats
import com.hasifofficial.hidayah.core.notifications.NotificationScheduling
import com.hasifofficial.hidayah.core.notifications.RepeatingNotification
import com.hasifofficial.hidayah.core.persistence.Storage
import kotlin.math.roundToInt

class TrackerNotificationScheduler(
    private val context: Context,
    private val center: NotificationScheduling,
    private val storage: Storage,
) {
    private val milestones = listOf(25, 50, 75, 100)

    private val isEnabled: Boolean get() = storage.getBoolean(Storage.Key.allowTrackerCheerleader, true)

    fun syncDailyCheer() {
        center.cancel(NotificationIdentifier.TRACKER_DAILY_CHEER)
        if (!isEnabled) {
            clearMilestones()
            return
        }
        center.schedule(
            RepeatingNotification(
                identifier = NotificationIdentifier.TRACKER_DAILY_CHEER,
                title = context.getString(R.string.push_notification_tracker_cheer_title),
                body = context.getString(R.string.push_notification_tracker_cheer_body),
                url = "hidayahapp://inAppDeeplink/tracker",
                hour = 20,
                minute = 0,
            ),
        )
    }

    fun progressDidChange(record: TrackerDayRecord?, stats: TrackerStats) {
        if (!isEnabled || record == null || record.totalCount <= 0) return

        var state = storage.getObject(Storage.Key.trackerCheerState, TrackerCheerState.serializer())
            ?: TrackerCheerState(record.dayKey)
        if (state.dayKey != record.dayKey) state = TrackerCheerState(record.dayKey)

        val percent = (record.progress * 100).roundToInt()
        val newlyReached = milestones.filter { percent >= it && it !in state.sentMilestones }
        val highest = newlyReached.maxOrNull() ?: return

        // Mark all crossed thresholds as sent, but only show one cheer.
        state = state.copy(sentMilestones = state.sentMilestones + newlyReached)
        val body = if (highest == 100) {
            context.getString(R.string.push_notification_tracker_cheer_complete_body, stats.currentStreak, stats.level)
        } else {
            context.getString(R.string.push_notification_tracker_cheer_milestone_body, highest)
        }
        center.showNow(
            NotificationIdentifier.TRACKER_MILESTONE_PREFIX + "${record.dayKey}-$highest",
            context.getString(R.string.push_notification_tracker_cheer_title),
            body,
            "hidayahapp://inAppDeeplink/tracker",
        )
        storage.putObject(Storage.Key.trackerCheerState, TrackerCheerState.serializer(), state)
    }

    fun clearMilestones() {
        center.cancelShown(NotificationIdentifier.TRACKER_MILESTONE_PREFIX)
        storage.delete(Storage.Key.trackerCheerState)
    }

    fun clearAll() {
        center.cancel(NotificationIdentifier.TRACKER_DAILY_CHEER)
        clearMilestones()
    }
}
