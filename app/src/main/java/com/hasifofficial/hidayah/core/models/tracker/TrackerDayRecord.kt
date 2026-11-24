package com.hasifofficial.hidayah.core.models.tracker

import com.hasifofficial.hidayah.core.models.TaskDetails
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Tracker days are keyed "yyyy-MM-dd". A day runs from the reset time to the next. */
object TrackerDayKey {
    private val formatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    /** The reset times on offer: midnight to 6 AM, every half hour. */
    val dayStartChoices: List<Int> = (0..(6 * 60) step 30).toList()

    fun key(date: LocalDate): String = date.format(formatter)

    fun date(key: String): LocalDate? = runCatching { LocalDate.parse(key, formatter) }.getOrNull()

    /** The day the tracker is on at `now`; before the reset time it is still the previous day. */
    fun today(now: LocalDateTime = LocalDateTime.now(), dayStartMinutes: Int): String =
        key(now.minusMinutes(dayStartMinutes.toLong()).toLocalDate())

    /** When the tracker next starts a new day after `now`. */
    fun nextDayStart(now: LocalDateTime, dayStartMinutes: Int): LocalDateTime {
        val today = date(today(now, dayStartMinutes)) ?: now.toLocalDate()
        return today.plusDays(1).atStartOfDay().plusMinutes(dayStartMinutes.toLong())
    }

    fun millis(dateTime: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): Long =
        ZonedDateTime.of(dateTime, zone).toInstant().toEpochMilli()
}

@Serializable
data class TrackerTaskSnapshot(
    val id: String,
    val name: String,
    val categoryID: String,
    val categoryName: String,
    val categoryIcon: String,
    val isCompleted: Boolean,
) {
    companion object {
        /** Keeps custom names; default names are saved raw and looked up from `categoryID` when shown. */
        fun from(task: TaskDetails): TrackerTaskSnapshot = TrackerTaskSnapshot(
            id = task.id.toString(),
            name = task.name,
            categoryID = task.category.id,
            categoryName = when (val c = task.category) {
                is com.hasifofficial.hidayah.core.models.Category.Default -> c.value.rawValue
                is com.hasifofficial.hidayah.core.models.Category.Custom -> c.value.name
            },
            categoryIcon = task.category.icon,
            isCompleted = task.isCompleted,
        )
    }
}

@Serializable
data class TrackerDayRecord(
    val dayKey: String,
    val tasks: List<TrackerTaskSnapshot> = emptyList(),
    val completedCount: Int,
    val totalCount: Int,
    val points: Int,
) {
    val id: String get() = dayKey

    val progress: Double get() = if (totalCount > 0) completedCount.toDouble() / totalCount else 0.0

    val isPerfectDay: Boolean get() = totalCount > 0 && completedCount == totalCount

    companion object {
        fun of(dayKey: String, tasks: List<TrackerTaskSnapshot>): TrackerDayRecord {
            val completed = tasks.count { it.isCompleted }
            return TrackerDayRecord(
                dayKey = dayKey,
                tasks = tasks,
                completedCount = completed,
                totalCount = tasks.size,
                points = TrackerScoring.points(completed, tasks.size),
            )
        }
    }
}

object TrackerScoring {
    const val POINTS_PER_TASK = 10
    const val PERFECT_DAY_BONUS = 50

    fun points(completedCount: Int, totalCount: Int): Int {
        if (completedCount <= 0) return 0
        var points = completedCount * POINTS_PER_TASK
        if (totalCount > 0 && completedCount == totalCount) points += PERFECT_DAY_BONUS
        return points
    }
}

@Serializable
data class TrackerCheerState(
    val dayKey: String,
    val sentMilestones: Set<Int> = emptySet(),
)
