package com.hasifofficial.hidayah.core.persistence

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.content.Context
import android.util.Log
import androidx.room.Room
import com.hasifofficial.hidayah.core.hisnulmuslim.HisnBookmark
import com.hasifofficial.hidayah.core.models.Category
import com.hasifofficial.hidayah.core.fasting.QadaStore
import com.hasifofficial.hidayah.core.haid.HaidStore
import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.core.models.haid.HaidPeriod
import com.hasifofficial.hidayah.core.models.CustomCategory
import com.hasifofficial.hidayah.core.models.DefaultCategory
import com.hasifofficial.hidayah.core.models.TaskDetails
import com.hasifofficial.hidayah.core.models.fasting.QadaFast
import com.hasifofficial.hidayah.core.models.fasting.QadaLedger
import com.hasifofficial.hidayah.core.models.quran.QuranLastRead
import com.hasifofficial.hidayah.core.models.quran.QuranNote
import com.hasifofficial.hidayah.core.models.quran.SurahBookmark
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayRecord
import com.hasifofficial.hidayah.core.persistence.database.HidayahDatabase
import com.hasifofficial.hidayah.core.persistence.database.LegacyJsonImport
import com.hasifofficial.hidayah.core.persistence.database.StoredBookmark
import com.hasifofficial.hidayah.core.persistence.database.StoredCategory
import com.hasifofficial.hidayah.core.persistence.database.StoredHaidPeriod
import com.hasifofficial.hidayah.core.persistence.database.StoredHisnBookmark
import com.hasifofficial.hidayah.core.persistence.database.StoredQadaFast
import com.hasifofficial.hidayah.core.persistence.database.StoredQuranNote
import com.hasifofficial.hidayah.core.persistence.database.StoredTask
import com.hasifofficial.hidayah.core.persistence.database.toStoredDay
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import java.io.File
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class TrackerStorageSnapshot(
    val tasks: List<TaskDetails>,
    val customCategories: List<CustomCategory>,
    /** Category IDs in the order the user arranged them; empty until then. */
    val categoryOrder: List<String>,
    /** Day summaries (counts only); load a day's task list with [HidayahStore.loadDay]. */
    val history: List<TrackerDayRecord>,
    val activeDayKey: String?,
    val startDayKey: String?,
)

/**
 * Owns persisted user data in a Room database: tracker
 * tasks, custom categories, day records, bookmarks, Quran notes, the Qada fasting ledger and Haid & Nifas periods. Small preferences, and the Quran last-read position, stay in [Storage].
 *
 * All database work runs in order on one background thread. Writes return straight away;
 * reads wait for that thread, so they always see earlier writes and never touch the database
 * on the main thread.
 *
 * User data is never silently replaced. If the database cannot open, the error is kept in
 * [loadError], [isPersistent] is false, and the store runs on an in-memory database so the app
 * stays usable while the file on disk is left untouched. [reconnectIfNeeded] tries again.
 */
class HidayahStore(private val context: Context, private val storage: Storage) : QadaStore, HaidStore {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { r -> Thread(r, "HidayahStore") }

    /** The pre-Room JSON files, imported once. */
    private val legacyDirectory = File(context.filesDir, "store")

    private val categoryOrderSerializer = ListSerializer(String.serializer())

    private lateinit var database: HidayahDatabase

    @Volatile
    var loadError: Throwable? = null
        private set

    val isPersistent: Boolean get() = loadError == null

    init {
        open()
    }

    /** Tries again to open the database after a failure. Returns whether the store is persistent. */
    override fun reconnectIfNeeded(): Boolean {
        if (isPersistent) return true
        open()
        return isPersistent
    }

    private fun open() {
        read {
            try {
                // Room keeps its own internal executors: giving it [executor] would deadlock,
                // because Room queues work there while this thread waits on it.
                val db = Room.databaseBuilder(context, HidayahDatabase::class.java, HidayahDatabase.FILE_NAME).build()
                // Room opens lazily; touch it now so a broken file is caught here.
                db.trackerDao().rowCount()
                LegacyJsonImport.importIfNeeded(db, legacyDirectory)
                if (::database.isInitialized) database.close()
                database = db
                loadError = null
            } catch (t: Throwable) {
                Log.e(TAG, "Database could not open; running in memory", t)
                loadError = t
                if (!::database.isInitialized) {
                    database = Room.inMemoryDatabaseBuilder(context, HidayahDatabase::class.java).build()
                }
            }
        }
    }

    /** Runs [block] on the database thread and waits for its result. */
    private fun <T> read(block: () -> T): T = executor.submit<T> { block() }.get()

    /** Queues [block] on the database thread. */
    private fun write(block: () -> Unit) {
        executor.execute {
            try {
                block()
            } catch (t: Throwable) {
                Log.e(TAG, "Write failed", t)
            }
        }
    }

    // region Tracker

    fun loadTrackerData(): TrackerStorageSnapshot = read {
        val dao = database.trackerDao()
        val custom = dao.categories().mapNotNull { c ->
            runCatching { CustomCategory(UUID.fromString(c.id), c.name, c.icon) }.getOrNull()
        }
        val lookup = custom.associateBy { it.id }
        val tasks = dao.tasks().mapNotNull { stored ->
            val category = category(stored.categoryID, lookup) ?: return@mapNotNull null
            val id = runCatching { UUID.fromString(stored.id) }.getOrNull() ?: return@mapNotNull null
            TaskDetails(id, stored.name, category, stored.isCompleted)
        }
        val history = dao.daySummaries().map {
            TrackerDayRecord(dayKey = it.dayKey, completedCount = it.completedCount, totalCount = it.totalCount, points = it.points)
        }
        TrackerStorageSnapshot(
            tasks = tasks,
            customCategories = custom,
            categoryOrder = storage.getObject(Storage.Key.trackerCategoryOrder, categoryOrderSerializer).orEmpty(),
            history = history,
            activeDayKey = storage.getString(Storage.Key.trackerActiveDayKey),
            startDayKey = storage.getString(Storage.Key.trackerStartDayKey),
        )
    }

    fun saveTasks(tasks: List<TaskDetails>) {
        val rows = tasks.mapIndexed { i, t -> StoredTask(t.id.toString(), t.name, t.category.id, t.isCompleted, i) }
        write { database.trackerDao().replaceTasks(rows) }
    }

    fun saveCategories(categories: List<CustomCategory>) {
        val rows = categories.mapIndexed { i, c -> StoredCategory(c.id.toString(), c.name, c.icon, i) }
        write { database.trackerDao().replaceCategories(rows) }
    }

    fun saveDay(record: TrackerDayRecord) {
        val row = record.toStoredDay()
        write { database.trackerDao().upsertDay(row) }
    }

    fun deleteDay(dayKey: String) = write { database.trackerDao().deleteDay(dayKey) }

    /** A day with its task snapshots, or null if it has none saved. */
    fun loadDay(dayKey: String): TrackerDayRecord? = read {
        database.trackerDao().day(dayKey)?.let {
            runCatching { Storage.json.decodeFromString(TrackerDayRecord.serializer(), it.payload) }.getOrNull()
        }
    }

    fun saveActiveState(activeDayKey: String?, startDayKey: String?) {
        if (!isPersistent) return
        activeDayKey?.let { storage.putString(Storage.Key.trackerActiveDayKey, it) }
        startDayKey?.let { storage.putString(Storage.Key.trackerStartDayKey, it) }
    }

    fun saveCategoryOrder(categoryIds: List<String>) {
        if (!isPersistent) return
        storage.putObject(Storage.Key.trackerCategoryOrder, categoryOrderSerializer, categoryIds)
    }

    /** Clears the tracker. Bookmarks, Quran notes, the Qada ledger and Haid & Nifas are kept. */
    fun resetTracker() {
        write { database.trackerDao().resetTracker() }
        if (!isPersistent) return
        storage.delete(Storage.Key.trackerActiveDayKey)
        storage.delete(Storage.Key.trackerStartDayKey)
        storage.delete(Storage.Key.trackerCategoryOrder)
    }

    // endregion

    // region Bookmarks

    /** Goes up when a Quran bookmark or note changes, so a list beside the reader can re-read them. */
    var quranMarksVersion by mutableIntStateOf(0)
        private set

    /** Newest first. */
    fun bookmarks(): List<SurahBookmark> = read {
        database.bookmarkDao().all().map { SurahBookmark(it.surahNumber, it.numberInSurah) }
    }

    /** Adds the bookmark, or removes it if it exists. Returns the bookmarks afterwards. */
    fun toggleBookmark(bookmark: SurahBookmark): List<SurahBookmark> = read {
        val dao = database.bookmarkDao()
        val key = "${bookmark.surahNumber}-${bookmark.numberInSurah}"
        database.runInTransaction {
            if (dao.find(key) != null) {
                dao.delete(key)
            } else {
                dao.upsert(listOf(StoredBookmark(key, bookmark.surahNumber, bookmark.numberInSurah, System.currentTimeMillis())))
            }
        }
        dao.all().map { SurahBookmark(it.surahNumber, it.numberInSurah) }
    }.also { quranMarksVersion++ }

    // endregion

    // region Hisnul Muslim bookmarks

    /** Every bookmarked du'a, most recently bookmarked first. */
    fun hisnBookmarks(): List<HisnBookmark> = read {
        database.hisnBookmarkDao().all().map { HisnBookmark(it.duaId, it.chapterId) }
    }

    /** Bookmarks the du'a, or removes its bookmark if it has one. Returns every bookmark afterwards. */
    fun toggleHisnBookmark(bookmark: HisnBookmark, now: Long = System.currentTimeMillis()): List<HisnBookmark> = read {
        val dao = database.hisnBookmarkDao()
        database.runInTransaction {
            if (dao.find(bookmark.duaId) != null) {
                dao.delete(bookmark.duaId)
            } else {
                dao.upsert(StoredHisnBookmark(bookmark.duaId, bookmark.chapterId, now))
            }
        }
        dao.all().map { HisnBookmark(it.duaId, it.chapterId) }
    }

    // endregion

    // region Quran notes

    /** Every note, most recently edited first. */
    fun quranNotes(): List<QuranNote> = read { database.quranNoteDao().all().map { it.toNote() } }

    fun quranNotes(surahNumber: Int): List<QuranNote> = read {
        database.quranNoteDao().inSurah(surahNumber).map { it.toNote() }
    }

    fun quranNote(surahNumber: Int, numberInSurah: Int): QuranNote? = read {
        database.quranNoteDao().find(surahNumber, numberInSurah)?.toNote()
    }

    /**
     * Writes the ayah's note, editing the one already there. Text that is empty once trimmed
     * deletes the note instead. Returns the saved note.
     */
    fun saveQuranNote(
        surahNumber: Int,
        numberInSurah: Int,
        text: String,
        now: Long = System.currentTimeMillis(),
    ): QuranNote? = read {
        val dao = database.quranNoteDao()
        val trimmed = text.trim()
        var saved: StoredQuranNote? = null
        database.runInTransaction {
            val existing = dao.find(surahNumber, numberInSurah)
            if (trimmed.isEmpty()) {
                existing?.let { dao.delete(it.id) }
            } else {
                val row = existing?.copy(text = trimmed, updatedAt = now)
                    ?: StoredQuranNote(UUID.randomUUID().toString(), surahNumber, numberInSurah, trimmed, now, now)
                dao.upsert(row)
                saved = row
            }
        }
        saved?.toNote()
    }.also { quranMarksVersion++ }

    fun deleteQuranNote(id: String) = read { database.quranNoteDao().delete(id) }.also { quranMarksVersion++ }

    private fun StoredQuranNote.toNote() = QuranNote(id, surahNumber, numberInSurah, text, createdAt, updatedAt)

    // endregion

    // region Quran last read
    // Kept in preferences rather than the database: it changes on every scroll and is only ever one value.

    fun quranLastRead(): QuranLastRead? = storage.getObject(Storage.Key.quranLastRead, QuranLastRead.serializer())

    fun saveQuranLastRead(surahNumber: Int, numberInSurah: Int, now: Long = System.currentTimeMillis()) {
        if (surahNumber <= 0 || numberInSurah <= 0) return
        val current = quranLastRead()
        if (current?.surahNumber == surahNumber && current.numberInSurah == numberInSurah) return
        storage.putObject(Storage.Key.quranLastRead, QuranLastRead.serializer(), QuranLastRead(surahNumber, numberInSurah, now))
    }

    // endregion

    // region Qada fasting

    override fun loadQadaLedger(): QadaLedger = read {
        val dao = database.qadaDao()
        QadaLedger(
            owedDays = dao.years().associate { it.hijriYear to it.owedDays },
            fasts = dao.fasts().mapNotNull { stored ->
                val id = runCatching { UUID.fromString(stored.id) }.getOrNull() ?: return@mapNotNull null
                QadaFast(date = LocalDate.ofEpochDay(stored.epochDay), hijriYear = stored.hijriYear, id = id)
            },
        )
    }

    override fun saveQadaYear(hijriYear: Int, owedDays: Int) {
        val now = System.currentTimeMillis()
        write { database.qadaDao().saveYear(hijriYear, owedDays, now) }
    }

    override fun deleteQadaYear(hijriYear: Int) = write { database.qadaDao().deleteYear(hijriYear) }

    override fun insertQadaFast(fast: QadaFast) {
        val row = StoredQadaFast(fast.id.toString(), fast.date.toEpochDay(), fast.hijriYear)
        write { database.qadaDao().insertFast(row) }
    }

    override fun deleteQadaFast(id: UUID) = write { database.qadaDao().deleteFast(id.toString()) }

    // endregion

    // region Haid & Nifas

    override fun loadHaidPeriods(): List<HaidPeriod> = read {
        database.haidDao().periods().mapNotNull { stored ->
            val id = runCatching { UUID.fromString(stored.id) }.getOrNull() ?: return@mapNotNull null
            val kind = BleedingKind.fromKey(stored.kind) ?: return@mapNotNull null
            HaidPeriod(
                kind = kind,
                startDate = LocalDate.ofEpochDay(stored.startEpochDay),
                endDate = stored.endEpochDay?.let(LocalDate::ofEpochDay),
                qadaResolvedYears = stored.qadaResolvedYears.split(",").mapNotNull { it.trim().toIntOrNull() },
                isGhuslAcknowledged = stored.isGhuslAcknowledged,
                id = id,
            )
        }
    }

    override fun saveHaidPeriod(period: HaidPeriod) {
        val row = StoredHaidPeriod(
            id = period.id.toString(),
            kind = period.kind.key,
            startEpochDay = period.startDate.toEpochDay(),
            endEpochDay = period.endDate?.toEpochDay(),
            qadaResolvedYears = period.qadaResolvedYears.joinToString(","),
            isGhuslAcknowledged = period.isGhuslAcknowledged,
        )
        write { database.haidDao().upsert(row) }
    }

    override fun deleteHaidPeriod(id: UUID) = write { database.haidDao().delete(id.toString()) }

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
    }
}
