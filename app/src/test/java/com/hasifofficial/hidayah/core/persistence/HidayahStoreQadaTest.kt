package com.hasifofficial.hidayah.core.persistence

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.hasifofficial.hidayah.core.models.Category
import com.hasifofficial.hidayah.core.models.DefaultCategory
import com.hasifofficial.hidayah.core.models.fasting.QadaFast
import com.hasifofficial.hidayah.core.persistence.database.HidayahDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.time.LocalDate
import java.util.UUID

/** The Qada ledger in the Room store, and the version 1 → 2 migration that adds it. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class HidayahStoreQadaTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun makeStore() = HidayahStore(context, Storage(context))

    @Test
    fun qadaRows_should_roundTrip() {
        // Arrange
        val store = makeStore()
        val fast = QadaFast(LocalDate.of(2026, 11, 3), 1447)

        // Act
        store.saveQadaYear(1447, 4)
        store.saveQadaYear(1446, 2)
        store.insertQadaFast(fast)
        store.loadQadaLedger() // Waits for the queued writes.
        val ledger = makeStore().loadQadaLedger()

        // Assert
        assertEquals(listOf(1446, 1447), ledger.years.map { it.hijriYear })
        assertEquals(listOf(fast), ledger.fasts)
        assertEquals(1, ledger.year(1447)?.madeUpDays)
    }

    @Test
    fun deleteQadaYear_should_deleteItsFasts() {
        // Arrange
        val store = makeStore()
        store.saveQadaYear(1446, 2)
        store.saveQadaYear(1447, 2)
        store.insertQadaFast(QadaFast(LocalDate.of(2026, 11, 3), 1446))
        store.insertQadaFast(QadaFast(LocalDate.of(2026, 11, 4), 1447))

        // Act
        store.deleteQadaYear(1446)

        // Assert
        val ledger = store.loadQadaLedger()
        assertEquals(listOf(1447), ledger.years.map { it.hijriYear })
        assertEquals(listOf(1447), ledger.fasts.map { it.hijriYear })
    }

    @Test
    fun resetTracker_should_keepQadaLedger() {
        // Arrange
        val store = makeStore()
        store.saveQadaYear(1447, 3)

        // Act
        store.resetTracker()

        // Assert
        assertEquals(3, store.loadQadaLedger().totalOwed)
    }

    @Test
    fun openingAVersion1Database_should_keepTrackerHistoryAndBookmarks() {
        // Arrange
        val taskId = UUID.randomUUID()
        writeVersion1Database(taskId)

        // Act
        val store = makeStore()

        // Assert
        assertTrue(store.loadError?.toString(), store.isPersistent)
        val tasks = store.loadTrackerData().tasks
        assertEquals(listOf(taskId), tasks.map { it.id })
        assertEquals(listOf("Fajr prayer"), tasks.map { it.name })
        assertEquals(listOf(true), tasks.map { it.isCompleted })
        val history = store.loadTrackerData().history
        assertEquals(listOf("2026-11-01"), history.map { it.dayKey })
        assertEquals(listOf(40), history.map { it.points })
        assertEquals(listOf(18), store.bookmarks().map { it.surahNumber })
    }

    @Test
    fun openingAVersion1Database_should_storeQadaRowsAfterMigrating() {
        // Arrange
        writeVersion1Database(UUID.randomUUID())
        val store = makeStore()

        // Act
        store.saveQadaYear(1447, 5)
        store.insertQadaFast(QadaFast(LocalDate.of(2026, 11, 3), 1447))
        store.loadQadaLedger() // Waits for the queued writes.

        // Assert
        val ledger = makeStore().loadQadaLedger()
        assertEquals(5, ledger.totalOwed)
        assertEquals(1, ledger.totalMadeUp)
        assertEquals(1, makeStore().loadTrackerData().tasks.size)
    }

    /**
     * Writes the app's database file exactly as version 1 shipped (tables, indices and Room's
     * identity hash from the committed `1.json`), with a task, a day and a bookmark. Opening
     * it then runs the real 1 → 2 migration, and Room checks the result against version 2.
     */
    private fun writeVersion1Database(taskId: UUID) {
        val schema = Json.parseToJsonElement(File(SCHEMA_DIR, "1.json").readText()).jsonObject["database"]!!.jsonObject
        val file = context.getDatabasePath(HidayahDatabase.FILE_NAME).apply { parentFile?.mkdirs() }
        val fajr = Category.Default(DefaultCategory.FAJR).id
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            schema["entities"]!!.jsonArray.forEach { entity ->
                val table = entity.jsonObject["tableName"]!!.jsonPrimitive.content
                db.execSQL(entity.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                (entity.jsonObject["indices"] as? JsonArray)?.forEach { index ->
                    db.execSQL(index.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                }
            }
            schema["setupQueries"]!!.jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            db.version = 1

            db.execSQL(
                "INSERT INTO tasks (id, name, categoryID, isCompleted, sortOrder) VALUES (?, ?, ?, ?, ?)",
                arrayOf<Any>(taskId.toString(), "Fajr prayer", fajr, 1, 0),
            )
            db.execSQL(
                "INSERT INTO days (dayKey, payload, updatedAt, completedCount, totalCount, points) VALUES (?, ?, ?, ?, ?, ?)",
                arrayOf<Any>("2026-11-01", "{}", 0L, 1, 1, 40),
            )
            db.execSQL(
                "INSERT INTO bookmarks (`key`, surahNumber, numberInSurah, createdAt) VALUES (?, ?, ?, ?)",
                arrayOf<Any>("18-10", 18, 10, 0L),
            )
        }
    }

    private companion object {
        /** Gradle runs unit tests from the app module's folder. */
        val SCHEMA_DIR = File("schemas/${HidayahDatabase::class.java.name}")
    }
}
