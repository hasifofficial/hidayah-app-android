package com.hasifofficial.hidayah.core.tracker

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hasifofficial.hidayah.core.models.Category
import com.hasifofficial.hidayah.core.models.CustomCategory
import com.hasifofficial.hidayah.core.models.DefaultCategory
import com.hasifofficial.hidayah.core.models.TaskDetails
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayKey
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayRecord
import com.hasifofficial.hidayah.core.models.tracker.TrackerStats
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import com.hasifofficial.hidayah.core.persistence.Storage
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.util.UUID

/**
 * The tracker domain facade. State is held in Compose snapshot state, so screens that read
 * [tasks], [history] or [stats] recompose when they change.
 * Main thread only.
 */
class TaskManager(
    private val store: HidayahStore,
    private val scheduler: TrackerNotificationScheduler,
    private val storage: Storage,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    var tasks by mutableStateOf<List<TaskDetails>>(emptyList())
        private set
    var customCategories by mutableStateOf<List<CustomCategory>>(emptyList())
        private set
    /** Category IDs in the order the user arranged them; empty until then. */
    var categoryOrder by mutableStateOf<List<String>>(emptyList())
        private set
    var history by mutableStateOf<List<TrackerDayRecord>>(emptyList())
        private set
    var activeDayKey by mutableStateOf<String?>(null)
        private set
    var startDayKey by mutableStateOf<String?>(null)
        private set

    /** Minutes after midnight when a new tracker day starts. */
    var dayStartMinutes by mutableStateOf(loadDayStartMinutes())
        private set

    /** Called after every save, so things outside the app's screens (the widgets) can refresh. */
    var onDataSaved: (() -> Unit)? = null

    private val historyEngine = TrackerHistoryEngine()
    private val handler = Handler(Looper.getMainLooper())
    private val dayStartRunnable = Runnable { refreshForCurrentDay() }

    /** Full day records loaded from the store, by day key (history only holds counts).
     *  Declared before `init`, which already uses it. */
    private val fullRecords = HashMap<String, TrackerDayRecord>()

    init {
        loadTasks()
    }

    private fun loadDayStartMinutes(): Int {
        val stored = storage.getInt(Storage.Key.trackerDayStartMinutes, 0)
        return if (stored in TrackerDayKey.dayStartChoices) stored else 0
    }

    private val todayKey: String get() = TrackerDayKey.today(now(), dayStartMinutes)

    val stats: TrackerStats get() = historyEngine.stats(history, now(), dayStartMinutes)

    val todayRecord: TrackerDayRecord? get() = record(activeDayKey ?: todayKey)

    /** A day's counts (no task list). Cheap: reads the in-memory history. */
    fun summary(dayKey: String): TrackerDayRecord? = history.firstOrNull { it.dayKey == dayKey }

    /**
     * A day with its task snapshots. History holds counts only, so past days are loaded from
     * the store the first time they are asked for, then cached.
     */
    fun record(dayKey: String): TrackerDayRecord? {
        val summary = summary(dayKey) ?: return null
        if (summary.tasks.isNotEmpty() || summary.totalCount == 0) return summary
        fullRecords[dayKey]?.let { cached ->
            if (cached.completedCount == summary.completedCount && cached.totalCount == summary.totalCount) return cached
        }
        val full = store.loadDay(dayKey) ?: return summary
        fullRecords[dayKey] = full
        return full
    }

    fun records(month: YearMonth): List<TrackerDayRecord> {
        val start = TrackerDayKey.key(month.atDay(1))
        val end = TrackerDayKey.key(month.plusMonths(1).atDay(1))
        return history.filter { it.dayKey >= start && it.dayKey < end }
    }

    fun loadTasks() {
        store.reconnectIfNeeded()
        fullRecords.clear()
        val snapshot = store.loadTrackerData()
        tasks = snapshot.tasks
        customCategories = snapshot.customCategories
        categoryOrder = snapshot.categoryOrder
        history = snapshot.history
        activeDayKey = snapshot.activeDayKey
        startDayKey = snapshot.startDayKey

        if (tasks.isEmpty()) loadDefaultTasks()
        if (activeDayKey == null) activeDayKey = todayKey
        if (startDayKey == null) startDayKey = activeDayKey

        upsertTodayRecord()
        refreshForCurrentDay()
    }

    /** Moves to a new tracker day if the reset time has passed. Call on app start and resume. */
    fun refreshForCurrentDay() {
        val today = todayKey
        try {
            val active = activeDayKey
            // Only move forward: a later reset time can make "today" earlier than the active day.
            if (active != null && today <= active) return
            if (active == null) {
                activeDayKey = today
                if (startDayKey == null) startDayKey = today
                saveData()
                return
            }
            val result = historyEngine.rollover(active, tasks, history, now(), dayStartMinutes)
            tasks = result.tasks
            history = result.history
            activeDayKey = result.activeDayKey
            if (startDayKey == null) startDayKey = active
            saveData()
        } finally {
            scheduleDayStartTimer()
        }
    }

    /** Saves a new reset time and moves to the day it puts the tracker on. */
    fun changeDayStartMinutes(minutes: Int) {
        if (minutes !in TrackerDayKey.dayStartChoices || minutes == dayStartMinutes) return
        storage.putInt(Storage.Key.trackerDayStartMinutes, minutes)
        dayStartMinutes = minutes
        refreshForCurrentDay()
    }

    private fun scheduleDayStartTimer() {
        handler.removeCallbacks(dayStartRunnable)
        val current = now()
        val next = TrackerDayKey.nextDayStart(current, dayStartMinutes)
        val delay = maxOf(Duration.between(current, next).toMillis(), 1_000L)
        handler.postDelayed(dayStartRunnable, delay)
    }

    private fun upsertTodayRecord() {
        val dayKey = activeDayKey ?: todayKey
        history = historyEngine.upsert(historyEngine.makeRecord(tasks, dayKey), dayKey, history)
    }

    /**
     * Every category in the user's order. Ones not arranged yet, such as a new custom category,
     * come last in their usual order.
     */
    fun allCategories(): List<Category> {
        val categories = DefaultCategory.entries.map { Category.Default(it) } + customCategories.map { Category.Custom(it) }
        return categories.sortedByRank(categoryOrder) { it.id }
    }

    /** Today's tasks in the order the tracker shows them: by category, then by their place in it. */
    val orderedTasks: List<TaskDetails>
        get() = tasks.sortedByRank(allCategories().map { it.id }) { it.category.id }

    /** Sorts by where each item's ID is in [order], unknown IDs last. Stable, so equals keep their order. */
    private fun <T> List<T>.sortedByRank(order: List<String>, id: (T) -> String): List<T> {
        val ranks = order.withIndex().associate { it.value to it.index }
        return sortedBy { ranks[id(it)] ?: Int.MAX_VALUE }
    }

    /** Moves a category, by positions in [allCategories]. */
    fun moveCategory(from: Int, to: Int) {
        val ids = allCategories().map { it.id }
        if (from == to || from !in ids.indices || to !in ids.indices) return
        categoryOrder = ids.moving(from, to)
        store.saveCategoryOrder(categoryOrder)
        onDataSaved?.invoke()
    }

    /**
     * Moves a task within [category], by positions in [tasks] for that category. Tasks in other
     * categories stay where they are.
     */
    fun moveTask(category: Category, from: Int, to: Int) {
        val current = tasks(category)
        if (from == to || from !in current.indices || to !in current.indices) return
        val moved = current.moving(from, to).iterator()
        tasks = tasks.map { if (it.category.id == category.id) moved.next() else it }
        saveData()
    }

    private fun <T> List<T>.moving(from: Int, to: Int): List<T> =
        toMutableList().apply { add(to, removeAt(from)) }

    fun tasks(category: Category): List<TaskDetails> = tasks.filter { it.category.id == category.id }

    fun saveData() {
        upsertTodayRecord()
        store.saveTasks(tasks)
        store.saveCategories(customCategories)
        store.saveActiveState(activeDayKey, startDayKey)
        val record = todayRecord
        if (record != null) store.saveDay(record) else activeDayKey?.let { store.deleteDay(it) }
        onDataSaved?.invoke()
    }

    fun addCustomCategory(name: String, icon: String = "folder") {
        customCategories = customCategories + CustomCategory(name = name, icon = icon)
        saveData()
    }

    fun updateCustomCategory(category: CustomCategory) {
        customCategories = customCategories.map { if (it.id == category.id) category else it }
        tasks = tasks.map { t ->
            val c = t.category
            if (c is Category.Custom && c.value.id == category.id) t.copy(category = Category.Custom(category)) else t
        }
        saveData()
    }

    /** Deletes a custom category and the tasks in it. */
    fun deleteCustomCategory(category: CustomCategory) {
        customCategories = customCategories.filter { it.id != category.id }
        tasks = tasks.filter { (it.category as? Category.Custom)?.value?.id != category.id }
        saveData()
    }

    fun addTask(name: String, category: Category) {
        tasks = tasks + TaskDetails(name = name, category = category)
        saveData()
    }

    fun deleteTask(task: TaskDetails) {
        tasks = tasks.filter { it.id != task.id }
        saveData()
    }

    fun updateTask(task: TaskDetails, newName: String, newCategory: Category) {
        if (tasks.none { it.id == task.id }) return
        tasks = tasks.map { if (it.id == task.id) it.copy(name = newName, category = newCategory) else it }
        saveData()
    }

    fun toggleTaskCompletion(task: TaskDetails) {
        refreshForCurrentDay()
        if (tasks.none { it.id == task.id }) return
        tasks = tasks.map { if (it.id == task.id) it.copy(isCompleted = !it.isCompleted) else it }
        saveData()
        scheduler.progressDidChange(todayRecord, stats)
    }

    fun setTaskCompletion(taskId: UUID, isCompleted: Boolean, dayKey: String): Boolean {
        refreshForCurrentDay()
        val task = tasks.firstOrNull { it.id == taskId } ?: return false
        if (activeDayKey != dayKey || task.isCompleted == isCompleted) return false
        tasks = tasks.map { if (it.id == taskId) it.copy(isCompleted = isCompleted) else it }
        saveData()
        scheduler.progressDidChange(todayRecord, stats)
        return true
    }

    fun resetDailyTasks() {
        refreshForCurrentDay()
        tasks = tasks.map { it.copy(isCompleted = false) }
        val dayKey = activeDayKey ?: todayKey
        history = history.filter { it.dayKey != dayKey }
        saveData()
        scheduler.clearMilestones()
    }

    fun resetAll() {
        store.resetTracker()
        storage.delete(Storage.Key.trackerDayStartMinutes)
        dayStartMinutes = 0
        tasks = emptyList()
        customCategories = emptyList()
        categoryOrder = emptyList()
        history = emptyList()
        activeDayKey = todayKey
        startDayKey = activeDayKey
        saveData()
        scheduler.clearAll()
        loadTasks()
    }

    /** The day the tracker started, for calendars that should not show earlier months. */
    val startDate: LocalDate? get() = startDayKey?.let { TrackerDayKey.date(it) }

    private fun loadDefaultTasks() {
        tasks = DefaultTasks.all.map { (name, category) -> TaskDetails(name = name, category = Category.Default(category)) }
        saveData()
    }
}

private object DefaultTasks {
    private fun MutableList<Pair<String, DefaultCategory>>.add(c: DefaultCategory, vararg names: String) =
        names.forEach { add(it to c) }

    private val salahAfter = arrayOf(
        "Istighfar 3x", "Tasbih Subhanallah 33x", "Tahmid Alhamdulillah 33x", "Takbir AllahuAkbar 33x",
    )

    val all: List<Pair<String, DefaultCategory>> = buildList {
        add(DefaultCategory.MORNING, "Awakening do’a (All praise is for Allah who gave us life after having taken it from us and unto Him is the resurrection)")
        add(DefaultCategory.TAHAJJUD, "Taubah prayer with do’a", "Hajat prayer with do’a", "Tahajjud prayer with do'a", "Solawat 100x", "Istighfar 100x")
        add(DefaultCategory.FAJR, "Dawn Alms (Sodaqah)", "Solawat 10x", "Recitation of Ayatul Qursi 1x", "Do'a to parents", "Qabliah Fajr", "Fajr prayer", *salahAfter)
        add(DefaultCategory.RECITATION, "Recitation of Al-Mathurat (Kubra)", "Recitation of Surah Al-Waqi’ah", "Recitation of Surah Yasin", "Recitation of 30 ayats Al Quran")
        add(DefaultCategory.DHUHA, "Dhuha prayer with do’a")
        add(DefaultCategory.DHUHR, "Qabliah Dhuhr", "Dhuhr prayer", *salahAfter, "Do’a after Dhuhr", "Ba’diah Dhuhr")
        add(DefaultCategory.ASR, "Qabliah Asr", "Asr prayer", *salahAfter, "Do’a after Asr", "Recitation of Al-Mathurat (Kubra)")
        add(DefaultCategory.MAGHRIB, "Qabliah Maghrib", "Maghrib prayer", *salahAfter, "Do’a after Maghrib", "Ba’diah Maghrib", "Maghrib lecture")
        add(DefaultCategory.ISHA, "Qabliah Isha", "Isha prayer", *salahAfter, "Do’a after Isha", "Ba’diah Isha", "Witr prayer", "Recitation of Surah Al-Mulk")
        add(
            DefaultCategory.BEDTIME,
            "Set alarm and make do’a for Allah to wake you for Tahajjud.", "Forgive everyone before sleeping",
            "Bedtime do’a (In Your name O Allah, I live and die)", "Recitation of 3 Qul", "Recitation of Ayatul Qursi",
            "Recitation of Surah Al-Fatihah", "Istighfar 3x", "Solawat 10x", "Tasbih Subhanallah 33x",
            "Tahmid Alhamdulillah 33x", "Takbir AllahuAkbar 33x",
        )
    }
}
