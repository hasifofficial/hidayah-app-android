package com.hasifofficial.hidayah.core.persistence.database

import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert

/*
 * The Room schema. Before changing any entity:
 *  1. Bump `version` in @Database.
 *  2. Build, so Room exports the new schema to app/schemas/ (commit it).
 *  3. Add a Migration (or an AutoMigration) from the previous version.
 * Changing an entity without a new version makes existing databases fail to open.
 *
 * Versions:
 *  1. Tracker tasks, categories, days and bookmarks.
 *  2. Adds the Qada fasting ledger (qada_years, qada_fasts). New tables only, so the
 *     auto-migration carries every version 1 row over as it is.
 *  3. Adds Haid & Nifas (haid_periods). A new table only, carried over by an auto-migration.
 *  4. Adds Quran notes (quran_notes). A new table only, carried over by an auto-migration.
 *  5. Adds Hisnul Muslim bookmarks (hisn_bookmarks). A new table only, carried over by an auto-migration.
 */

@Entity(tableName = "tasks", indices = [Index("sortOrder")])
data class StoredTask(
    @PrimaryKey val id: String,
    val name: String,
    val categoryID: String,
    val isCompleted: Boolean,
    val sortOrder: Int,
)

@Entity(tableName = "categories")
data class StoredCategory(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String,
    val sortOrder: Int,
)

/**
 * One tracker day. The counts are columns so history loads without decoding every day;
 * [payload] holds the full `TrackerDayRecord` (with its task snapshots) as JSON.
 */
@Entity(tableName = "days")
data class StoredDay(
    @PrimaryKey val dayKey: String,
    val payload: String,
    val updatedAt: Long,
    val completedCount: Int,
    val totalCount: Int,
    val points: Int,
)

/** The counts of a day without its payload. */
data class StoredDaySummary(
    val dayKey: String,
    val completedCount: Int,
    val totalCount: Int,
    val points: Int,
)

@Entity(tableName = "bookmarks")
data class StoredBookmark(
    /** "<surah>-<ayah>". */
    @PrimaryKey val key: String,
    val surahNumber: Int,
    val numberInSurah: Int,
    val createdAt: Long,
)

/** Ramadan days owed for one Hijri year. */
@Entity(tableName = "qada_years")
data class StoredQadaYear(
    @PrimaryKey val hijriYear: Int,
    val owedDays: Int,
    val createdAt: Long,
)

/** One Qada fast that was kept, counted against [hijriYear]. */
@Entity(tableName = "qada_fasts", indices = [Index("hijriYear")])
data class StoredQadaFast(
    @PrimaryKey val id: String,
    /** The day the fast was kept, as `LocalDate.toEpochDay()`. */
    val epochDay: Long,
    val hijriYear: Int,
)

/** One Haid & Nifas period. Kept on the device only; resetting the tracker never touches it. */
@Entity(tableName = "haid_periods", indices = [Index("startEpochDay")])
data class StoredHaidPeriod(
    @PrimaryKey val id: String,
    /** `BleedingKind.key`: "haid" or "nifas". */
    val kind: String,
    /** The first day, as `LocalDate.toEpochDay()`. */
    val startEpochDay: Long,
    /** The last day, inclusive; null while ongoing. */
    val endEpochDay: Long?,
    /** Hijri years whose Qada offer she has answered, comma separated. */
    val qadaResolvedYears: String,
    val isGhuslAcknowledged: Boolean,
)

/** A note the reader wrote on one ayah; each ayah holds at most one. See `QuranNote`. */
@Entity(
    tableName = "quran_notes",
    indices = [Index(value = ["surahNumber", "numberInSurah"], unique = true), Index("updatedAt")],
)
data class StoredQuranNote(
    @PrimaryKey val id: String,
    val surahNumber: Int,
    val numberInSurah: Int,
    val text: String,
    val createdAt: Long,
    val updatedAt: Long,
)

/** A bookmarked Hisnul Muslim du'a. Du'a ids are unique across the book; the chapter is kept to open it. */
@Entity(tableName = "hisn_bookmarks", indices = [Index("createdAt")])
data class StoredHisnBookmark(
    @PrimaryKey val duaId: Int,
    val chapterId: Int,
    val createdAt: Long,
)

@Dao
interface TrackerDao {
    @Query("SELECT * FROM tasks ORDER BY sortOrder")
    fun tasks(): List<StoredTask>

    @Query("SELECT * FROM categories ORDER BY sortOrder")
    fun categories(): List<StoredCategory>

    @Query("SELECT dayKey, completedCount, totalCount, points FROM days ORDER BY dayKey")
    fun daySummaries(): List<StoredDaySummary>

    @Query("SELECT * FROM days WHERE dayKey = :dayKey LIMIT 1")
    fun day(dayKey: String): StoredDay?

    @Upsert
    fun upsertTasks(tasks: List<StoredTask>)

    @Query("DELETE FROM tasks WHERE id NOT IN (:keep)")
    fun deleteTasksNotIn(keep: List<String>)

    @Query("DELETE FROM tasks")
    fun deleteAllTasks()

    /** Makes the table match [tasks] exactly, in order. */
    @Transaction
    fun replaceTasks(tasks: List<StoredTask>) {
        if (tasks.isEmpty()) deleteAllTasks() else deleteTasksNotIn(tasks.map { it.id })
        upsertTasks(tasks)
    }

    @Upsert
    fun upsertCategories(categories: List<StoredCategory>)

    @Query("DELETE FROM categories WHERE id NOT IN (:keep)")
    fun deleteCategoriesNotIn(keep: List<String>)

    @Query("DELETE FROM categories")
    fun deleteAllCategories()

    @Transaction
    fun replaceCategories(categories: List<StoredCategory>) {
        if (categories.isEmpty()) deleteAllCategories() else deleteCategoriesNotIn(categories.map { it.id })
        upsertCategories(categories)
    }

    @Upsert
    fun upsertDay(day: StoredDay)

    @Upsert
    fun upsertDays(days: List<StoredDay>)

    @Query("DELETE FROM days WHERE dayKey = :dayKey")
    fun deleteDay(dayKey: String)

    @Query("DELETE FROM days")
    fun deleteAllDays()

    @Transaction
    fun resetTracker() {
        deleteAllTasks()
        deleteAllCategories()
        deleteAllDays()
    }

    @Query("SELECT (SELECT COUNT(*) FROM tasks) + (SELECT COUNT(*) FROM categories) + (SELECT COUNT(*) FROM days)")
    fun rowCount(): Int
}

@Dao
interface BookmarkDao {
    /** Newest first. */
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun all(): List<StoredBookmark>

    @Query("SELECT * FROM bookmarks WHERE `key` = :key LIMIT 1")
    fun find(key: String): StoredBookmark?

    @Upsert
    fun upsert(bookmarks: List<StoredBookmark>)

    @Query("DELETE FROM bookmarks WHERE `key` = :key")
    fun delete(key: String)

    @Query("SELECT COUNT(*) FROM bookmarks")
    fun count(): Int
}

/** The Qada fasting ledger. Resetting the tracker never touches these tables. */
@Dao
interface QadaDao {
    @Query("SELECT * FROM qada_years ORDER BY hijriYear")
    fun years(): List<StoredQadaYear>

    @Query("SELECT * FROM qada_fasts")
    fun fasts(): List<StoredQadaFast>

    @Query("SELECT * FROM qada_years WHERE hijriYear = :hijriYear LIMIT 1")
    fun year(hijriYear: Int): StoredQadaYear?

    @Upsert
    fun upsertYear(year: StoredQadaYear)

    @Query("DELETE FROM qada_years WHERE hijriYear = :hijriYear")
    fun deleteYearRow(hijriYear: Int)

    @Query("DELETE FROM qada_fasts WHERE hijriYear = :hijriYear")
    fun deleteFasts(hijriYear: Int)

    /** Removes a Ramadan and every fast counted against it. */
    @Transaction
    fun deleteYear(hijriYear: Int) {
        deleteYearRow(hijriYear)
        deleteFasts(hijriYear)
    }

    /** Adds the Ramadan or changes its days owed, keeping when it was first added. */
    @Transaction
    fun saveYear(hijriYear: Int, owedDays: Int, now: Long) {
        val createdAt = year(hijriYear)?.createdAt ?: now
        upsertYear(StoredQadaYear(hijriYear, owedDays, createdAt))
    }

    @Upsert
    fun insertFast(fast: StoredQadaFast)

    @Query("DELETE FROM qada_fasts WHERE id = :id")
    fun deleteFast(id: String)
}

/** Haid & Nifas periods. Resetting the tracker never touches this table. */
@Dao
interface HaidDao {
    @Query("SELECT * FROM haid_periods ORDER BY startEpochDay")
    fun periods(): List<StoredHaidPeriod>

    @Upsert
    fun upsert(period: StoredHaidPeriod)

    @Query("DELETE FROM haid_periods WHERE id = :id")
    fun delete(id: String)
}

/** Quran notes. Resetting the tracker never touches this table. */
@Dao
interface QuranNoteDao {
    /** Most recently edited first. */
    @Query("SELECT * FROM quran_notes ORDER BY updatedAt DESC")
    fun all(): List<StoredQuranNote>

    @Query("SELECT * FROM quran_notes WHERE surahNumber = :surahNumber")
    fun inSurah(surahNumber: Int): List<StoredQuranNote>

    @Query("SELECT * FROM quran_notes WHERE surahNumber = :surahNumber AND numberInSurah = :numberInSurah LIMIT 1")
    fun find(surahNumber: Int, numberInSurah: Int): StoredQuranNote?

    @Upsert
    fun upsert(note: StoredQuranNote)

    @Query("DELETE FROM quran_notes WHERE id = :id")
    fun delete(id: String)
}

/** Hisnul Muslim bookmarks. Resetting the tracker never touches this table. */
@Dao
interface HisnBookmarkDao {
    /** Most recently bookmarked first. */
    @Query("SELECT * FROM hisn_bookmarks ORDER BY createdAt DESC")
    fun all(): List<StoredHisnBookmark>

    @Query("SELECT * FROM hisn_bookmarks WHERE duaId = :duaId LIMIT 1")
    fun find(duaId: Int): StoredHisnBookmark?

    @Upsert
    fun upsert(bookmark: StoredHisnBookmark)

    @Query("DELETE FROM hisn_bookmarks WHERE duaId = :duaId")
    fun delete(duaId: Int)
}

@Database(
    entities = [
        StoredTask::class, StoredCategory::class, StoredDay::class, StoredBookmark::class,
        StoredQadaYear::class, StoredQadaFast::class, StoredHaidPeriod::class, StoredQuranNote::class,
        StoredHisnBookmark::class,
    ],
    version = HidayahDatabase.VERSION,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
abstract class HidayahDatabase : RoomDatabase() {
    abstract fun trackerDao(): TrackerDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun qadaDao(): QadaDao
    abstract fun haidDao(): HaidDao
    abstract fun quranNoteDao(): QuranNoteDao
    abstract fun hisnBookmarkDao(): HisnBookmarkDao

    companion object {
        const val VERSION = 5
        const val FILE_NAME = "hidayah.db"
    }
}
