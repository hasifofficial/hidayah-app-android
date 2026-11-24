package com.hasifofficial.hidayah.core.persistence.database

import android.util.AtomicFile
import android.util.Log
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayRecord
import com.hasifofficial.hidayah.core.persistence.Storage
import kotlinx.serialization.Serializable
import java.io.File

/**
 * Imports data saved by the first builds, which kept the tracker and bookmarks in JSON files
 * (`tracker.json`, `bookmarks.json`) instead of Room.
 *
 * Runs only into an empty database. After a successful import each file is renamed with an
 * `.imported` suffix and kept as a backup; a file that cannot be read is left exactly where it
 * is, so no user data is ever deleted.
 */
internal object LegacyJsonImport {
    private const val TAG = "LegacyJsonImport"

    @Serializable
    private data class LegacyTask(val id: String, val name: String, val categoryID: String, val isCompleted: Boolean)

    @Serializable
    private data class LegacyCategory(val id: String, val name: String, val icon: String)

    @Serializable
    private data class LegacyTrackerFile(
        val schemaVersion: Int = 1,
        val tasks: List<LegacyTask> = emptyList(),
        val categories: List<LegacyCategory> = emptyList(),
        val days: List<TrackerDayRecord> = emptyList(),
    )

    @Serializable
    private data class LegacyBookmark(val surahNumber: Int, val numberInSurah: Int, val createdAt: Long)

    @Serializable
    private data class LegacyBookmarkFile(val bookmarks: List<LegacyBookmark> = emptyList())

    fun importIfNeeded(database: HidayahDatabase, directory: File) {
        val trackerFile = File(directory, "tracker.json")
        val bookmarkFile = File(directory, "bookmarks.json")

        if (trackerFile.exists() && database.trackerDao().rowCount() == 0) {
            runCatching {
                val legacy = Storage.json.decodeFromString(LegacyTrackerFile.serializer(), read(trackerFile))
                database.runInTransaction {
                    val dao = database.trackerDao()
                    dao.upsertTasks(legacy.tasks.mapIndexed { i, t -> StoredTask(t.id, t.name, t.categoryID, t.isCompleted, i) })
                    dao.upsertCategories(legacy.categories.mapIndexed { i, c -> StoredCategory(c.id, c.name, c.icon, i) })
                    dao.upsertDays(legacy.days.map { it.toStoredDay() })
                }
                keepAsBackup(trackerFile)
                Log.i(TAG, "Imported ${legacy.tasks.size} tasks and ${legacy.days.size} days from JSON")
            }.onFailure { Log.e(TAG, "Could not import tracker.json; left in place", it) }
        }

        if (bookmarkFile.exists() && database.bookmarkDao().count() == 0) {
            runCatching {
                val legacy = Storage.json.decodeFromString(LegacyBookmarkFile.serializer(), read(bookmarkFile))
                database.bookmarkDao().upsert(
                    legacy.bookmarks.map { StoredBookmark("${it.surahNumber}-${it.numberInSurah}", it.surahNumber, it.numberInSurah, it.createdAt) },
                )
                keepAsBackup(bookmarkFile)
                Log.i(TAG, "Imported ${legacy.bookmarks.size} bookmarks from JSON")
            }.onFailure { Log.e(TAG, "Could not import bookmarks.json; left in place", it) }
        }
    }

    private fun read(file: File): String = AtomicFile(file).readFully().decodeToString()

    private fun keepAsBackup(file: File) {
        val backup = File(file.parentFile, file.name + ".imported")
        if (!file.renameTo(backup)) Log.w(TAG, "Imported ${file.name} but could not rename it")
    }
}

internal fun TrackerDayRecord.toStoredDay(now: Long = System.currentTimeMillis()): StoredDay = StoredDay(
    dayKey = dayKey,
    payload = Storage.json.encodeToString(TrackerDayRecord.serializer(), this),
    updatedAt = now,
    completedCount = completedCount,
    totalCount = totalCount,
    points = points,
)
