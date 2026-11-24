package com.hasifofficial.hidayah.core.tracker

import com.hasifofficial.hidayah.core.models.TaskDetails
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayKey
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayRecord
import com.hasifofficial.hidayah.core.models.tracker.TrackerStats
import com.hasifofficial.hidayah.core.models.tracker.TrackerTaskSnapshot
import java.time.LocalDateTime

class TrackerHistoryEngine {
    fun makeRecord(tasks: List<TaskDetails>, dayKey: String): TrackerDayRecord? {
        val snapshots = tasks.map { TrackerTaskSnapshot.from(it) }
        if (snapshots.none { it.isCompleted }) return null
        return TrackerDayRecord.of(dayKey, snapshots)
    }

    fun upsert(record: TrackerDayRecord?, dayKey: String, history: List<TrackerDayRecord>): List<TrackerDayRecord> {
        val without = history.filter { it.dayKey != dayKey }
        return if (record != null) (without + record).sortedBy { it.dayKey } else without
    }

    data class Rollover(val activeDayKey: String, val tasks: List<TaskDetails>, val history: List<TrackerDayRecord>)

    fun rollover(
        activeDayKey: String?,
        tasks: List<TaskDetails>,
        history: List<TrackerDayRecord>,
        now: LocalDateTime,
        dayStartMinutes: Int,
    ): Rollover {
        val today = TrackerDayKey.today(now, dayStartMinutes)
        if (activeDayKey == null) return Rollover(today, tasks, history)
        // A later reset time can put "today" back on the active day's eve; stay on the active day.
        if (today <= activeDayKey) return Rollover(activeDayKey, tasks, history)

        val newHistory = makeRecord(tasks, activeDayKey)?.let { upsert(it, activeDayKey, history) } ?: history
        return Rollover(today, tasks.map { it.copy(isCompleted = false) }, newHistory)
    }

    fun stats(history: List<TrackerDayRecord>, now: LocalDateTime, dayStartMinutes: Int) =
        TrackerStats(history, now, dayStartMinutes)
}
