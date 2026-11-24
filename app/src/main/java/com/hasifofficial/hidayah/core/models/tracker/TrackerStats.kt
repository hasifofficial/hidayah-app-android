package com.hasifofficial.hidayah.core.models.tracker

import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

enum class TrackerBadge(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val detailRes: Int,
    val icon: String,
    val target: Int,
) {
    FIRST_STEP("firstStep", R.string.tracker_badge_firstStep_title, R.string.tracker_badge_firstStep_detail, "sparkles", 1),
    STREAK3("streak3", R.string.tracker_badge_streak3_title, R.string.tracker_badge_streak3_detail, "flame.fill", 3),
    STREAK7("streak7", R.string.tracker_badge_streak7_title, R.string.tracker_badge_streak7_detail, "flame.fill", 7),
    STREAK30("streak30", R.string.tracker_badge_streak30_title, R.string.tracker_badge_streak30_detail, "flame.fill", 30),
    PERFECT_DAY("perfectDay", R.string.tracker_badge_perfectDay_title, R.string.tracker_badge_perfectDay_detail, "star.circle.fill", 1),
    PERFECT_TEN("perfectTen", R.string.tracker_badge_perfectTen_title, R.string.tracker_badge_perfectTen_detail, "star.circle.fill", 10),
    CENTURY("century", R.string.tracker_badge_century_title, R.string.tracker_badge_century_detail, "trophy.fill", 100),
    DEVOTED("devoted", R.string.tracker_badge_devoted_title, R.string.tracker_badge_devoted_detail, "trophy.fill", 1_000),
}

data class TrackerLevel(val number: Int, val startPoints: Int, val endPoints: Int?) {
    val id: Int get() = number
}

object TrackerLevelCatalog {
    val levels: List<TrackerLevel>
        get() {
            val t = TrackerStats.LEVEL_THRESHOLDS
            return t.mapIndexed { i, start ->
                TrackerLevel(i + 1, start, if (i + 1 < t.size) t[i + 1] - 1 else null)
            }
        }

    /** "tracker_level_<n>_title" for levels 1-10. */
    @StringRes
    fun titleRes(level: Int): Int = when (level.coerceIn(1, 10)) {
        1 -> R.string.tracker_level_1_title
        2 -> R.string.tracker_level_2_title
        3 -> R.string.tracker_level_3_title
        4 -> R.string.tracker_level_4_title
        5 -> R.string.tracker_level_5_title
        6 -> R.string.tracker_level_6_title
        7 -> R.string.tracker_level_7_title
        8 -> R.string.tracker_level_8_title
        9 -> R.string.tracker_level_9_title
        else -> R.string.tracker_level_10_title
    }
}

class TrackerStats(records: List<TrackerDayRecord>, now: LocalDateTime, dayStartMinutes: Int) {
    val totalPoints: Int
    val level: Int
    val levelStartPoints: Int
    val nextLevelPoints: Int?
    val currentStreak: Int
    val longestStreak: Int
    val perfectDays: Int
    val totalCompletedTasks: Int
    val unlockedBadges: Set<TrackerBadge>

    init {
        val latest = LinkedHashMap<String, TrackerDayRecord>()
        records.forEach { latest[it.dayKey] = it }
        val all = latest.values.sortedBy { it.dayKey }
        val active = all.filter { it.completedCount > 0 }

        totalPoints = all.sumOf { it.points }
        totalCompletedTasks = all.sumOf { it.completedCount }
        perfectDays = all.count { it.isPerfectDay }
        currentStreak = currentStreak(active.map { it.dayKey }.toSet(), now, dayStartMinutes)
        longestStreak = longestStreak(active)

        var lvl = 1
        var start = LEVEL_THRESHOLDS[0]
        var next: Int? = null
        LEVEL_THRESHOLDS.forEachIndexed { i, threshold ->
            if (threshold <= totalPoints) {
                lvl = i + 1
                start = threshold
                next = if (i + 1 < LEVEL_THRESHOLDS.size) LEVEL_THRESHOLDS[i + 1] else null
            }
        }
        level = lvl
        levelStartPoints = start
        nextLevelPoints = next

        unlockedBadges = buildSet {
            if (totalCompletedTasks >= 1) add(TrackerBadge.FIRST_STEP)
            if (longestStreak >= 3) add(TrackerBadge.STREAK3)
            if (longestStreak >= 7) add(TrackerBadge.STREAK7)
            if (longestStreak >= 30) add(TrackerBadge.STREAK30)
            if (perfectDays >= 1) add(TrackerBadge.PERFECT_DAY)
            if (perfectDays >= 10) add(TrackerBadge.PERFECT_TEN)
            if (totalCompletedTasks >= 100) add(TrackerBadge.CENTURY)
            if (totalCompletedTasks >= 1_000) add(TrackerBadge.DEVOTED)
        }
    }

    val progressToNextLevel: Double
        get() {
            val next = nextLevelPoints ?: return 1.0
            val range = next - levelStartPoints
            if (range <= 0) return 1.0
            return ((totalPoints - levelStartPoints).toDouble() / range).coerceIn(0.0, 1.0)
        }

    fun badgeCurrentValue(badge: TrackerBadge): Int = when (badge) {
        TrackerBadge.FIRST_STEP, TrackerBadge.CENTURY, TrackerBadge.DEVOTED -> totalCompletedTasks
        TrackerBadge.STREAK3, TrackerBadge.STREAK7, TrackerBadge.STREAK30 -> longestStreak
        TrackerBadge.PERFECT_DAY, TrackerBadge.PERFECT_TEN -> perfectDays
    }

    fun progress(badge: TrackerBadge): Double =
        (badgeCurrentValue(badge).toDouble() / maxOf(badge.target, 1)).coerceAtMost(1.0)

    companion object {
        val LEVEL_THRESHOLDS = listOf(0, 100, 250, 500, 900, 1_400, 2_000, 2_800, 3_800, 5_000)

        private fun currentStreak(activeDays: Set<String>, now: LocalDateTime, dayStartMinutes: Int): Int {
            if (activeDays.isEmpty()) return 0
            var cursor = TrackerDayKey.date(TrackerDayKey.today(now, dayStartMinutes)) ?: return 0
            if (TrackerDayKey.key(cursor) !in activeDays) cursor = cursor.minusDays(1)
            var streak = 0
            while (TrackerDayKey.key(cursor) in activeDays) {
                streak++
                cursor = cursor.minusDays(1)
            }
            return streak
        }

        private fun longestStreak(records: List<TrackerDayRecord>): Int {
            var longest = 0
            var current = 0
            var previous: java.time.LocalDate? = null
            for (record in records) {
                val date = TrackerDayKey.date(record.dayKey) ?: continue
                current = if (previous != null && ChronoUnit.DAYS.between(previous, date) == 1L) current + 1 else 1
                longest = maxOf(longest, current)
                previous = date
            }
            return longest
        }
    }
}
