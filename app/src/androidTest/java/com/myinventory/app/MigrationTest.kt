package com.myinventory.app

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.myinventory.app.data.AppDatabase
import com.myinventory.app.data.Repository
import com.myinventory.app.domain.Location
import com.myinventory.app.domain.Status
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate

/** Your real v1.0 list goes through this upgrade, so it must keep every row exactly. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val dbName = "migration-test.db"

    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test fun v1ListSurvivesUpgradeToV2() = runBlocking {
        helper.createDatabase(dbName, 1).apply {
            execSQL("INSERT INTO items (name, location, status, checkDate, updatedAt) VALUES ('Toor dal', 'PANTRY', 'LOW', NULL, 1)")
            execSQL("INSERT INTO items (name, location, status, checkDate, updatedAt) VALUES ('Paneer ''fresh''', 'FRIDGE', 'USE_FIRST', '2026-12-25', 2)")
            execSQL("INSERT INTO items (name, location, status, checkDate, updatedAt) VALUES ('मसाला 🌶️', 'SPICE_RACK', 'OUT', NULL, 3)")
            execSQL("INSERT INTO reminders (label, days, hour, minute, enabled) VALUES ('Review', 64, 10, 0, 1)")
            close()
        }
        helper.runMigrationsAndValidate(dbName, 2, true).close()

        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.databaseBuilder(ctx, AppDatabase::class.java, dbName).build()
        try {
            val repo = Repository(db)
            val items = repo.allItems().sortedBy { it.updatedAt }
            assertEquals(listOf("Toor dal", "Paneer 'fresh'", "मसाला 🌶️"), items.map { it.name })
            assertEquals(listOf(Status.LOW, Status.USE_FIRST, Status.OUT), items.map { it.status })
            assertEquals(listOf(Location.PANTRY, Location.FRIDGE, Location.SPICE_RACK), items.map { it.location })
            assertEquals(LocalDate.of(2026, 12, 25), items[1].checkDate)
            items.forEach { assertNull(it.quantity) }
            val r = repo.allReminders().single()
            assertEquals(setOf(DayOfWeek.SUNDAY), r.days)
            assertEquals("Review" to (10 to 0), r.label to (r.hour to r.minute))
        } finally {
            db.close()
            ctx.deleteDatabase(dbName)
        }
    }
}
