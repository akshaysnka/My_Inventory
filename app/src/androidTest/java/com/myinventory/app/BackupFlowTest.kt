package com.myinventory.app

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.myinventory.app.domain.BackupResult
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.Location
import com.myinventory.app.domain.MAX_IMPORT_BYTES
import com.myinventory.app.domain.NEWER_FORMAT
import com.myinventory.app.domain.NOT_A_BACKUP
import com.myinventory.app.domain.NOT_A_BACKUP_EMPTY
import com.myinventory.app.domain.Reminder
import com.myinventory.app.domain.Status
import com.myinventory.app.domain.decodeBackup
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class BackupFlowTest {
    @get:Rule(order = 0) val awake = AwakeRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    private val custom = listOf(
        Item(name = "Toor dal", location = Location.PANTRY, status = Status.LOW, quantity = "500 g"),
        Item(name = "Paneer \"fresh\" | 200g", location = Location.FRIDGE, status = Status.USE_FIRST, checkDate = LocalDate.of(2027, 1, 2)),
        Item(name = "मसाला 🌶️", location = Location.SPICE_RACK, status = Status.OUT),
        Item(name = "Milk", location = Location.FRIDGE),
        Item(name = "Milk", location = Location.FRIDGE),
    )
    private val customReminders = listOf(
        Reminder(label = "Sunday review", days = setOf(DayOfWeek.SUNDAY), hour = 10, minute = 0),
        Reminder(label = "Prep", days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), hour = 19, minute = 30, enabled = false),
    )

    @Before fun setUp() {
        keepScreenOn(rule)
        freshData()
        runBlocking { testRepo.replaceAll(custom, customReminders) }
        Intents.init()
        rule.waitFor(hasTestTag("tab_ROUTINE"))
        rule.onNodeWithTag("tab_ROUTINE").performClick()
    }

    @After fun tearDown() = Intents.release()

    private fun snapshot() = runBlocking {
        testRepo.allItems().map { listOf(it.name, it.location, it.status, it.quantity, it.checkDate) }.sortedBy { it.toString() } to
            testRepo.allReminders().map { listOf(it.label, it.days, it.hour, it.minute, it.enabled) }.sortedBy { it.toString() }
    }

    private fun export(file: java.io.File) {
        stubPicker(Intent.ACTION_CREATE_DOCUMENT, file)
        rule.tapSettings("export_backup")
        rule.waitFor(hasText("Backup saved", substring = true))
        rule.waitUntil(5_000) { file.length() > 0 }
        // The snackbar sits over the bottom of the list; let it go before tapping anything else.
        rule.waitGone(hasTestTag("snackbar"))
    }

    private fun startImport(file: java.io.File) {
        stubPicker(Intent.ACTION_OPEN_DOCUMENT, file)
        rule.tapSettings("import_backup")
    }

    @Test fun exportThenImportRestoresExactly() {
        val file = testFile("roundtrip.json").apply { delete() }
        val before = snapshot()
        stubPicker(Intent.ACTION_CREATE_DOCUMENT, file)
        rule.tapSettings("export_backup")
        rule.waitFor(hasText("Backup saved · 5 items"))
        rule.waitUntil(5_000) { file.length() > 0 }
        rule.waitGone(hasTestTag("snackbar"))
        val decoded = decodeBackup(file.readText()) as BackupResult.Ok
        assertEquals(5, decoded.items.size)

        runBlocking { testRepo.deleteAllItems(); testRepo.replaceAll(emptyList(), emptyList()) }
        startImport(file)
        rule.waitFor(hasTestTag("import_summary"))
        rule.onNodeWithTag("import_summary").assertTextContains("has 5 items and 2 reminders", substring = true)
        rule.onNodeWithTag("import_summary").assertTextContains("current 0 items and 0 reminders", substring = true)
        rule.onNodeWithTag("confirm_import").performClick()
        rule.waitUntil(5_000) { runBlocking { testRepo.allItems().size == 5 } }
        rule.waitFor(hasText("Imported 5 items and 2 reminders"))
        assertEquals(before, snapshot())
    }

    @Test fun exportOverwritesLongerFileCleanly() {
        val file = testFile("overwrite.json").apply { writeText("x".repeat(200_000)) }
        export(file)
        rule.waitUntil(5_000) { decodeBackup(file.readText()) is BackupResult.Ok }
        assertTrue(file.length() < 200_000)
    }

    @Test fun cancelledPickersChangeNothing() {
        val before = snapshot()
        stubPicker(Intent.ACTION_CREATE_DOCUMENT, null)
        rule.tapSettings("export_backup")
        stubPicker(Intent.ACTION_OPEN_DOCUMENT, null)
        rule.tapSettings("import_backup")
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodes(hasTestTag("import_summary")).fetchSemanticsNodes().size)
        assertEquals(0, rule.onAllNodes(hasTestTag("import_error")).fetchSemanticsNodes().size)
        assertEquals(before, snapshot())
    }

    @Test fun cancellingTheImportDialogKeepsList() {
        val file = testFile("cancel.json").apply { delete() }
        export(file)
        runBlocking { testRepo.deleteAllItems() }
        val before = snapshot()
        startImport(file)
        rule.waitFor(hasTestTag("cancel_import"))
        rule.onNodeWithTag("cancel_import").performClick()
        rule.waitGone(hasTestTag("import_summary"))
        assertEquals(before, snapshot())
    }

    @Test fun badFilesShowErrorAndKeepList() {
        val before = snapshot()
        val cases = listOf(
            "" to NOT_A_BACKUP_EMPTY,
            "hello there" to NOT_A_BACKUP,
            "{}" to NOT_A_BACKUP,
            """{"app":"Inventory","format":99,"items":[]}""" to NEWER_FORMAT,
            """{"app":"Inventory","format":1,"items":[{"name":"half""" to NOT_A_BACKUP,
        )
        cases.forEachIndexed { i, (content, expected) ->
            val f = testFile("bad$i.json").apply { writeText(content) }
            startImport(f)
            rule.waitFor(hasTestTag("import_error"))
            rule.onNodeWithTag("import_error").assertTextContains(expected)
            rule.onNodeWithText("OK").performClick()
            rule.waitGone(hasTestTag("import_error"))
        }
        val binary = testFile("binary.json").apply { writeBytes(ByteArray(4096) { (it * 31).toByte() }) }
        startImport(binary)
        rule.waitFor(hasTestTag("import_error"))
        rule.onNodeWithText("OK").performClick()

        val huge = testFile("huge.json").apply { writeBytes(ByteArray(MAX_IMPORT_BYTES + 10) { 'a'.code.toByte() }) }
        startImport(huge)
        rule.waitFor(hasTestTag("import_error"))
        rule.onNodeWithTag("import_error").assertTextContains("too big", substring = true)
        rule.onNodeWithText("OK").performClick()
        assertEquals(before, snapshot())
    }

    @Test fun importWithRepairsShowsWarnings() {
        val f = testFile("warn.json").apply {
            writeText("""{"app":"Inventory","format":1,"items":[{"name":"Rice","location":"Garage","status":"low"},{"name":""}],"reminders":[]}""")
        }
        startImport(f)
        rule.waitFor(hasTestTag("import_summary"))
        rule.onNodeWithText("Fixed while reading:").assertIsDisplayed()
        rule.onNodeWithTag("confirm_import").performClick()
        rule.waitUntil(5_000) { runBlocking { testRepo.allItems().map { it.name } == listOf("Rice") } }
        val rice = runBlocking { testRepo.allItems().single() }
        assertEquals(Location.PANTRY to Status.LOW, rice.location to rice.status)
    }

    @Test fun importingEmptyBackupEmptiesListAfterConfirm() {
        val f = testFile("empty.json").apply { writeText("""{"app":"Inventory","format":1,"items":[],"reminders":[]}""") }
        startImport(f)
        rule.waitFor(hasTestTag("import_summary"))
        rule.onNodeWithTag("import_summary").assertTextContains("has no items", substring = true)
        rule.onNodeWithTag("confirm_import").performClick()
        rule.waitUntil(5_000) { runBlocking { testRepo.allItems().isEmpty() } }
    }

    @Test fun importDialogSurvivesRotation() {
        val file = testFile("rotate.json").apply { delete() }
        export(file)
        runBlocking { testRepo.deleteAllItems() }
        startImport(file)
        rule.waitFor(hasTestTag("import_summary"))
        rule.activityRule.scenario.recreate()
        rule.waitFor(hasTestTag("confirm_import"))
        rule.onNodeWithTag("confirm_import").performClick()
        rule.waitUntil(5_000) { runBlocking { testRepo.allItems().size == 5 } }
    }

    @Test fun hugeListShareShowsMessageInsteadOfCrashing() {
        val many = (1..4000).map { Item(name = "Very long grocery item name number $it with extra words to pad it out", location = Location.PANTRY) }
        runBlocking { testRepo.replaceAll(many, emptyList()) }
        Intents.intending(hasAction(Intent.ACTION_CHOOSER)).respondWith(
            android.app.Instrumentation.ActivityResult(android.app.Activity.RESULT_OK, null),
        )
        rule.tapSettings("share_markdown")
        rule.waitFor(hasText("too long to share", substring = true))
        assertTrue(Intents.getIntents().none { it.action == Intent.ACTION_CHOOSER })
        rule.waitGone(hasTestTag("snackbar"))

        // Saving the same huge list as a file still works.
        val file = testFile("huge.md").apply { delete() }
        stubPicker(Intent.ACTION_CREATE_DOCUMENT, file)
        rule.tapSettings("save_markdown")
        rule.waitUntil(10_000) { file.length() > 200_000 }
    }

    @Test fun markdownSaveAndShare() {
        val file = testFile("list.md").apply { delete() }
        stubPicker(Intent.ACTION_CREATE_DOCUMENT, file)
        rule.tapSettings("save_markdown")
        rule.waitUntil(5_000) { file.length() > 0 }
        val md = file.readText()
        assertTrue(md, md.startsWith("# Grocery inventory"))
        assertTrue(md, md.contains("| Paneer \"fresh\" \\| 200g | Use first |"))
        assertTrue(md, md.contains("- [ ] Toor dal — Low, 500 g left (Pantry)"))

        Intents.intending(hasAction(Intent.ACTION_CHOOSER)).respondWith(
            android.app.Instrumentation.ActivityResult(android.app.Activity.RESULT_OK, null),
        )
        rule.tapSettings("share_markdown")
        rule.waitUntil(5_000) { Intents.getIntents().any { it.action == Intent.ACTION_CHOOSER } }
        @Suppress("DEPRECATION")
        val inner = Intents.getIntents().last { it.action == Intent.ACTION_CHOOSER }.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(md.substringAfter("\n"), inner.getStringExtra(Intent.EXTRA_TEXT)!!.substringAfter("\n"))
    }
}
