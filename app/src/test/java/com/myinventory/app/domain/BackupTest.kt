package com.myinventory.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class BackupTest {
    private val now = LocalDateTime.of(2026, 12, 23, 18, 5)

    private val items = listOf(
        Item(id = 7, name = "Toor dal", location = Location.PANTRY, status = Status.LOW, quantity = "500 g"),
        Item(id = 8, name = "Paneer \"fresh\" | 200g", location = Location.FRIDGE, status = Status.USE_FIRST, checkDate = LocalDate.of(2026, 12, 25)),
        Item(id = 9, name = "मसाला 🌶️", location = Location.SPICE_RACK, status = Status.OUT),
        Item(id = 10, name = "Peas", location = Location.FREEZER),
    )
    private val reminders = listOf(
        Reminder(id = 3, label = "Review fridge & pantry", days = setOf(DayOfWeek.SUNDAY), hour = 10, minute = 0),
        Reminder(id = 4, label = "Prep", days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), hour = 7, minute = 5, enabled = false),
    )

    private fun ok(text: String) = decodeBackup(text) as BackupResult.Ok
    private fun fail(text: String) = (decodeBackup(text) as BackupResult.Failed).message

    @Test fun roundTripKeepsEverythingButIds() {
        val r = ok(encodeBackup(items, reminders, now))
        assertEquals(items.map { it.copy(id = 0, updatedAt = 0) }, r.items)
        assertEquals(reminders.map { it.copy(id = 0) }, r.reminders)
        assertEquals(now, r.exportedAt)
        assertTrue(r.warnings.isEmpty())
    }

    @Test fun emptyInventoryRoundTrips() {
        val r = ok(encodeBackup(emptyList(), emptyList(), now))
        assertTrue(r.items.isEmpty() && r.reminders.isEmpty())
    }

    @Test fun duplicatesArePreserved() {
        val dup = listOf(Item(name = "Milk", location = Location.FRIDGE), Item(name = "Milk", location = Location.FRIDGE))
        assertEquals(2, ok(encodeBackup(dup, emptyList(), now)).items.size)
    }

    @Test fun backupFileNameUsesDate() {
        assertEquals("inventory-backup-2026-12-23.json", backupFileName(now.toLocalDate()))
    }

    @Test fun rejectsEmptyAndNonJson() {
        assertEquals(NOT_A_BACKUP_EMPTY, fail(""))
        assertEquals(NOT_A_BACKUP_EMPTY, fail("   \n"))
        assertEquals(NOT_A_BACKUP, fail("hello"))
        assertEquals(NOT_A_BACKUP, fail("[1,2,3]"))
        assertEquals(NOT_A_BACKUP, fail("{\"foo\": 1}"))
        assertEquals(NOT_A_BACKUP, fail("{\"app\":\"Other\",\"format\":1,\"items\":[]}"))
        assertEquals(NOT_A_BACKUP, fail("{\"app\":\"Inventory\",\"format\":1,\"items\":"))
        assertEquals(NOT_A_BACKUP, fail("{\"app\":\"Inventory\",\"format\":1,\"items\":\"nope\"}"))
    }

    @Test fun rejectsNewerFormat() {
        assertEquals(NEWER_FORMAT, fail("{\"app\":\"Inventory\",\"format\":99,\"items\":[]}"))
    }

    @Test fun rejectsTooManyItems() {
        val many = (1..MAX_IMPORT_ITEMS + 1).joinToString(",") { "{\"name\":\"i$it\",\"location\":\"PANTRY\",\"status\":\"ENOUGH\"}" }
        assertTrue(fail("{\"app\":\"Inventory\",\"format\":1,\"items\":[$many]}").startsWith("Too many items"))
    }

    @Test fun lenientValuesAreRepairedWithWarnings() {
        val text = """
            {"app":"Inventory","format":1,"extra":"ignored","items":[
              {"name":"  Rice  ","location":"pantry","status":"low"},
              {"name":"Curd","location":"Spice rack","status":"Use first","quantity":"  "},
              {"name":"Mystery","location":"Garage","status":"Gone"},
              {"name":"   ","location":"PANTRY","status":"ENOUGH"},
              {"name":"Dated","location":"FRIDGE","status":"ENOUGH","checkDate":"31/12/2026"},
              {"name":"NoStatus"}
            ],"reminders":[
              {"label":"Ok","days":["sunday","MONDAY","Funday"],"time":"9:30"},
              {"label":"","days":["SUNDAY"],"time":"10:00"},
              {"label":"Bad time","days":["SUNDAY"],"time":"25:00"},
              {"label":"No days","days":[],"time":"10:00"}
            ]}
        """.trimIndent()
        val r = ok(text)
        assertEquals(listOf("Rice", "Curd", "Mystery", "Dated", "NoStatus"), r.items.map { it.name })
        assertEquals(Status.LOW, r.items[0].status)
        assertEquals(Location.SPICE_RACK to Status.USE_FIRST, r.items[1].location to r.items[1].status)
        assertEquals(null, r.items[1].quantity)
        assertEquals(Location.PANTRY to Status.ENOUGH, r.items[2].location to r.items[2].status)
        assertEquals(null, r.items[3].checkDate)
        assertEquals(Location.PANTRY to Status.ENOUGH, r.items[4].location to r.items[4].status)
        assertEquals(listOf("Ok", "Reminder"), r.reminders.map { it.label })
        assertEquals(setOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY), r.reminders[0].days)
        assertEquals(9 to 30, r.reminders[0].hour to r.reminders[0].minute)
        assertTrue(r.warnings.size >= 5)
    }

    @Test fun outItemsInBackupLoseQuantity() {
        val text = """{"app":"Inventory","format":1,"items":[{"name":"Salt","location":"PANTRY","status":"OUT","quantity":"1 kg"}]}"""
        assertEquals(null, ok(text).items.single().quantity)
    }

    @Test fun missingExportedAtIsFine() {
        val r = ok("""{"app":"Inventory","format":1,"items":[]}""")
        assertEquals(null, r.exportedAt)
    }
}
