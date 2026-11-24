package com.hasifofficial.hidayah.features.tracker.achievements

import android.content.res.Resources
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.tracker.TrackerBadge
import com.hasifofficial.hidayah.core.models.tracker.TrackerStats
import com.hasifofficial.hidayah.core.tracker.TaskManager

/** Achievements (iOS `TrackerAchievementsViewModel`): stats and the text to share. */
class TrackerAchievementsViewModel(private val taskManager: TaskManager) : ViewModel() {
    val stats: TrackerStats get() = taskManager.stats

    val badges: List<TrackerBadge> = TrackerBadge.entries

    fun shareSummary(resources: Resources): String {
        val s = stats
        val summary = resources.getString(
            R.string.tracker_share_achievements_format,
            s.level,
            s.totalPoints,
            s.unlockedBadges.size,
            badges.size,
        )
        return summary + "\n\n" + resources.getString(R.string.tracker_share_footer)
    }

    fun shareText(badge: TrackerBadge, resources: Resources): String {
        val text = resources.getString(
            R.string.tracker_share_badge_format,
            resources.getString(badge.titleRes),
            resources.getString(badge.detailRes),
        )
        return text + "\n\n" + resources.getString(R.string.tracker_share_footer)
    }
}
