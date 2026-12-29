package com.myinventory.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.myinventory.app.data.AppDatabase
import com.myinventory.app.data.Repository
import com.myinventory.app.domain.DEFAULT_ITEMS
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.Location
import com.myinventory.app.domain.Reminder
import com.myinventory.app.domain.Status
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DbTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: Repository
    private val scheduled = mutableListOf<List<Reminder>>()

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .addCallback(AppDatabase.SEED).build()
        repo = Repository(db) { scheduled += it }
    }

    /** Most tests here work on the sample groceries; a new install has none (see the first test). */
    private suspend fun loadSamples() = repo.resetInventory()

    @After fun tearDown() = db.close()

    @Test fun newInstallStartsEmptyWithSundayReminder() = runBlocking {
        assertTrue(repo.items.first().isEmpty())
        val reminders = repo.reminders.first()
        assertEquals(1, reminders.size)
        assertEquals(setOf(DayOfWeek.SUNDAY), reminders[0].days)
    }

    @Test fun sampleListLoadsAllEnough() = runBlocking {
        loadSamples()
        val items = repo.items.first()
        assertEquals(DEFAULT_ITEMS.size, items.size)
        assertTrue(items.all { it.status == Status.ENOUGH })
        assertEquals(1, repo.reminders.first().size)
    }

    @Test fun statusCheckDateAndBoughtRoundTrip() = runBlocking {
        loadSamples()
        val dal = repo.items.first().first { it.name == "Toor dal" }
        repo.setStatus(dal.id, Status.OUT)
        repo.setCheckDate(dal.id, LocalDate.of(2026, 12, 20))
        var reloaded = repo.items.first().first { it.id == dal.id }
        assertEquals(Status.OUT, reloaded.status)
        assertEquals(LocalDate.of(2026, 12, 20), reloaded.checkDate)
        repo.markAllBought()
        reloaded = repo.items.first().first { it.id == dal.id }
        assertEquals(Status.ENOUGH, reloaded.status)
        repo.setCheckDate(dal.id, null)
        assertNull(repo.items.first().first { it.id == dal.id }.checkDate)
    }

    @Test fun restorePutsChangedAndDeletedItemsBackAsTheyWere() = runBlocking {
        val a = repo.saveItem(Item(name = "Milk", location = Location.FRIDGE, status = Status.LOW, quantity = "1 l", checkDate = LocalDate.of(2027, 1, 2)))
        val b = repo.saveItem(Item(name = "Atta", location = Location.PANTRY, status = Status.OUT))
        val before = repo.allItems()
        repo.markBought(a)
        repo.deleteItem(b)
        repo.restore(before)
        fun key(l: List<Item>) = l.map { it.copy(updatedAt = 0) }.sortedBy { it.id }
        assertEquals(key(before), key(repo.allItems()))
        // A restored id must not be handed out again.
        assertTrue(repo.saveItem(Item(name = "Rice", location = Location.PANTRY)) > maxOf(a, b))
    }

    @Test fun addEditDeleteItemAndReset() = runBlocking {
        val id = repo.saveItem(Item(name = " Okra ", location = Location.FRIDGE, status = Status.USE_FIRST))
        assertEquals("Okra", repo.items.first().first { it.id == id }.name)
        repo.saveItem(Item(id = id, name = "Bhindi", location = Location.FREEZER))
        val edited = repo.items.first().first { it.id == id }
        assertEquals("Bhindi" to Location.FREEZER, edited.name to edited.location)
        repo.deleteItem(id)
        assertTrue(repo.items.first().none { it.id == id })
        repo.saveItem(Item(name = "Extra", location = Location.PANTRY))
        repo.resetInventory()
        assertEquals(DEFAULT_ITEMS.map { it.name }.sorted(), repo.items.first().map { it.name }.sorted())
    }

    @Test fun deleteAllItemsKeepsReminders() = runBlocking {
        loadSamples()
        repo.deleteAllItems()
        assertTrue(repo.items.first().isEmpty())
        assertEquals(1, repo.reminders.first().size)
    }

    @Test fun quantityRules() = runBlocking {
        val id = repo.saveItem(Item(name = "Atta", location = Location.PANTRY, status = Status.LOW, quantity = "  2 kg "))
        fun qty() = runBlocking { repo.allItems().first { it.id == id }.quantity }
        assertEquals("2 kg", qty())
        repo.setStatus(id, Status.USE_FIRST); assertEquals("2 kg", qty())
        repo.setStatus(id, Status.ENOUGH); assertEquals("2 kg", qty())
        repo.setStatus(id, Status.OUT); assertNull(qty())

        repo.saveItem(repo.allItems().first { it.id == id }.copy(status = Status.LOW, quantity = "1 kg"))
        repo.markBought(id); assertNull(qty())
        assertEquals(Status.ENOUGH, repo.allItems().first { it.id == id }.status)

        repo.saveItem(repo.allItems().first { it.id == id }.copy(status = Status.LOW, quantity = "1 kg"))
        repo.markAllBought(); assertNull(qty())

        repo.saveItem(repo.allItems().first { it.id == id }.copy(status = Status.OUT, quantity = "should drop"))
        assertNull(qty())
    }

    @Test fun replaceAllSwapsItemsAndReminders() = runBlocking {
        val items = listOf(
            Item(id = 999, name = "Only", location = Location.FREEZER, status = Status.LOW, quantity = "1 bag"),
            Item(name = "Only", location = Location.FREEZER),
        )
        val reminders = listOf(Reminder(id = 55, label = "New", days = setOf(DayOfWeek.FRIDAY), hour = 6, minute = 45))
        repo.replaceAll(items, reminders)
        val now = repo.items.first()
        assertEquals(2, now.size)
        assertEquals("1 bag", now.first { it.status == Status.LOW }.quantity)
        assertEquals(listOf("New"), repo.reminders.first().map { it.label })
        assertEquals(listOf("New"), scheduled.last().map { it.label })
    }

    @Test fun saveItemRejectsBlankName() = runBlocking {
        val before = repo.allItems().size
        val result = runCatching { repo.saveItem(Item(name = "   ", location = Location.PANTRY)) }
        assertTrue(result.isFailure)
        assertEquals(before, repo.allItems().size)
    }

    @Test fun reminderCrudReschedules() = runBlocking {
        val id = repo.saveReminder(Reminder(label = "Prep", days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), hour = 19, minute = 15))
        val saved = repo.reminder(id)!!
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), saved.days)
        assertEquals(19 to 15, saved.hour to saved.minute)
        assertEquals(2, scheduled.last().size)
        repo.deleteReminder(id)
        assertNull(repo.reminder(id))
        assertEquals(1, scheduled.last().size)
    }
}
