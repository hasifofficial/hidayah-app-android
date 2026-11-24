package com.hasifofficial.hidayah.core.persistence

import android.util.Log
import android.util.AtomicFile
import com.hasifofficial.hidayah.core.models.Category
import com.hasifofficial.hidayah.core.models.CustomCategory
import com.hasifofficial.hidayah.core.models.DefaultCategory
import com.hasifofficial.hidayah.core.models.TaskDetails
import com.hasifofficial.hidayah.core.models.quran.SurahBookmark
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayRecord
import kotlinx.serialization.Serializable
import java.io.File
import java.util.UUID

data class TrackerStorageSnapshot(
    val tasks: List<TaskDetails>,
    val customCategories: List<CustomCategory>,
    val history: List<TrackerDayRecord>,
    val activeDayKey: String?,
    val startDayKey: String?,
)

/**
 * Owns persisted user data: tracker tasks, categories, day records and bookmarks.
 *
 * Data is kept as JSON files written atomically (`AtomicFile`), so a crash mid-write never
 * leaves a half-written file. As on iOS, user data is never silently replaced: if a file
 * cannot be read, the error is kept in [loadError], [isPersistent] turns false and nothing
 * is written back over it until [reconnectIfNeeded] succeeds.
 */
class HidayahStore(private val directory: File, private val storage: Storage) {
    @Serializable
    private data class StoredTask(val id: String, val name: String, val categoryID: String, val isCompleted: Boolean)

    @Serializable
    private data class StoredCategory(val id: String, val name: String, val icon: String)

    @Serializable
    private data class StoredBookmark(val surahNumber: Int, val numberInSurah: Int, val createdAt: Long)

    @Serializable
    private data class TrackerFile(
        val schemaVersion: Int = SCHEMA_VERSION,
        val tasks: List<StoredTask> = emptyList(),
        val categories: List<StoredCategory> = emptyList(),
        val days: List<TrackerDayRecord> = emptyList(),
    )

    @Serializable
    private data class BookmarkFile(val bookmarks: List<StoredBookmark> = emptyList())

    private val trackerFile = AtomicFile(File(directory, "tracker.json"))
    private val bookmarkFile = AtomicFile(File(directory, "bookmarks.json"))

    private var tracker = TrackerFile()
    private var bookmarkData = BookmarkFile()

    var loadError: Throwable? = null
        private set

    val isPersistent: Boolean get() = loadError == null

    init {
        directory.mkdirs()
        open()
    }

    /** Tries again to open the files after a failure. Returns whether the store is persistent. */
    fun reconnectIfNeeded(): Boolean {
        if (isPersistent) return true
        open()
        return isPersistent
    }

    private fun open() {
        loadError = null
        try {
            tracker = read(trackerFile) { Storage.json.decodeFromString(TrackerFile.serializer(), it) } ?: TrackerFile()
            bookmarkData = read(bookmarkFile) { Storage.json.decodeFromString(BookmarkFile.serializer(), it) } ?: BookmarkFile()
        } catch (t: Throwable) {
            Log.e(TAG, "Store could not open; running in memory", t)
            loadError = t
            tracker = TrackerFile()
            bookmarkData = BookmarkFile()
        }
    }

    private fun <T> read(file: AtomicFile, decode: (String) -> T): T? {
        if (!file.baseFile.exists()) return null
        return decode(file.readFully().decodeToString())
    }

    private fun write(file: AtomicFile, text: String) {
        if (!isPersistent) return
        val out = file.startWrite()
        try {
            out.write(text.encodeToByteArray())
            file.finishWrite(out)
        } catch (t: Throwable) {
            file.failWrite(out)
            Log.e(TAG, "Write failed", t)
        }
    }

    private fun saveTracker() = write(trackerFile, Storage.json.encodeToString(TrackerFile.serializer(), tracker))
    private fun saveBookmarks() = write(bookmarkFile, Storage.json.encodeToString(BookmarkFile.serializer(), bookmarkData))

    // region Tracker

    fun loadTrackerData(): TrackerStorageSnapshot {
        val custom = tracker.categories.mapNotNull { c ->
            runCatching { CustomCategory(UUID.fromString(c.id), c.name, c.icon) }.getOrNull()
        }
        val lookup = custom.associateBy { it.id }
        val tasks = tracker.tasks.mapNotNull { stored ->
            val category = category(stored.categoryID, lookup) ?: return@mapNotNull null
            val id = runCatching { UUID.fromString(stored.id) }.getOrNull() ?: return@mapNotNull null
            TaskDetails(id, stored.name, category, stored.isCompleted)
        }
        return TrackerStorageSnapshot(
            tasks = tasks,
            customCategories = custom,
            history = tracker.days.sortedBy { it.dayKey },
            activeDayKey = storage.getString(Storage.Key.trackerActiveDayKey),
            startDayKey = storage.getString(Storage.Key.trackerStartDayKey),
        )
    }

    fun saveTasks(tasks: List<TaskDetails>) {
        tracker = tracker.copy(tasks = tasks.map { StoredTask(it.id.toString(), it.name, it.category.id, it.isCompleted) })
        saveTracker()
    }

    fun saveCategories(categories: List<CustomCategory>) {
        tracker = tracker.copy(categories = categories.map { StoredCategory(it.id.toString(), it.name, it.icon) })
        saveTracker()
    }

    fun saveDay(record: TrackerDayRecord) {
        tracker = tracker.copy(days = (tracker.days.filter { it.dayKey != record.dayKey } + record).sortedBy { it.dayKey })
        saveTracker()
    }

    fun deleteDay(dayKey: String) {
        if (tracker.days.none { it.dayKey == dayKey }) return
        tracker = tracker.copy(days = tracker.days.filter { it.dayKey != dayKey })
        saveTracker()
    }

    fun loadDay(dayKey: String): TrackerDayRecord? = tracker.days.firstOrNull { it.dayKey == dayKey }

    fun saveActiveState(activeDayKey: String?, startDayKey: String?) {
        if (!isPersistent) return
        activeDayKey?.let { storage.putString(Storage.Key.trackerActiveDayKey, it) }
        startDayKey?.let { storage.putString(Storage.Key.trackerStartDayKey, it) }
    }

    fun resetTracker() {
        tracker = TrackerFile()
        saveTracker()
        if (!isPersistent) return
        storage.delete(Storage.Key.trackerActiveDayKey)
        storage.delete(Storage.Key.trackerStartDayKey)
    }

    // endregion

    // region Bookmarks

    /** Newest first. */
    fun bookmarks(): List<SurahBookmark> =
        bookmarkData.bookmarks.sortedByDescending { it.createdAt }.map { SurahBookmark(it.surahNumber, it.numberInSurah) }

    fun toggleBookmark(bookmark: SurahBookmark): List<SurahBookmark> {
        val existing = bookmarkData.bookmarks.firstOrNull {
            it.surahNumber == bookmark.surahNumber && it.numberInSurah == bookmark.numberInSurah
        }
        bookmarkData = if (existing != null) {
            bookmarkData.copy(bookmarks = bookmarkData.bookmarks - existing)
        } else {
            bookmarkData.copy(
                bookmarks = bookmarkData.bookmarks +
                    StoredBookmark(bookmark.surahNumber, bookmark.numberInSurah, System.currentTimeMillis()),
            )
        }
        saveBookmarks()
        return bookmarks()
    }

    // endregion

    private fun category(id: String, custom: Map<UUID, CustomCategory>): Category? {
        if (id.startsWith("default_")) return DefaultCategory.fromCategoryId(id)?.let { Category.Default(it) }
        if (id.startsWith("custom_")) {
            val uuid = runCatching { UUID.fromString(id.removePrefix("custom_")) }.getOrNull()
            val value = uuid?.let { custom[it] }
            return Category.Custom(value ?: CustomCategory(name = "Custom", icon = "folder"))
        }
        return null
    }

    companion object {
        private const val TAG = "HidayahStore"
        const val SCHEMA_VERSION = 1
    }
}
