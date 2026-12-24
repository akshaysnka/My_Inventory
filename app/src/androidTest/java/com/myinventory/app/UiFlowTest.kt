package com.myinventory.app

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.myinventory.app.domain.Status
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class UiFlowTest {
    @get:Rule(order = 0) val awake = AwakeRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    private val repo get() = (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as InventoryApp).repository

    @Before fun resetData() {
        keepScreenOn(rule)
        if (Build.VERSION.SDK_INT >= 33) {
            val i = InstrumentationRegistry.getInstrumentation()
            i.uiAutomation.grantRuntimePermission(i.targetContext.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        runBlocking {
            repo.resetInventory()
            repo.allItems().forEach { if (it.checkDate != null) repo.setCheckDate(it.id, null) }
            repo.reminders.first().filter { it.label == "Meal prep check" }.forEach { repo.deleteReminder(it.id) }
        }
        waitFor(hasTestTag("tab_INVENTORY"))
    }

    /** Room updates reach Compose asynchronously; wait for the UI instead of asserting immediately. */
    private fun waitFor(m: SemanticsMatcher) = rule.waitUntil(10_000) {
        runCatching { rule.onAllNodes(m).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)
    }

    private fun idOf(name: String) = runBlocking { repo.allItems().first { it.name == name }.id }

    private fun search(text: String) {
        rule.onNodeWithTag("search").performTextClearance()
        rule.onNodeWithTag("search").performTextInput(text)
        // Let the keyboard finish closing; taps during its animation can land on moving UI.
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        rule.waitForIdle()
    }

    @Test fun preloadedGroceriesAreShown() {
        rule.onNodeWithTag("tab_INVENTORY").assertIsSelected()
        rule.onNodeWithTag("header_subtitle").assertTextContains("All stocked up")
        listOf("Toor dal", "Basmati rice", "Broccoli", "Carrots", "Dahi").forEach { name ->
            rule.onNodeWithTag("inventory_list").performScrollToNode(hasText(name))
            rule.onNodeWithText(name).assertIsDisplayed()
        }
    }

    @Test fun lowItemGoesToShoppingListAndBoughtClearsIt() {
        val id = idOf("Toor dal")
        search("Toor")
        rule.onNodeWithTag("status_${id}_LOW").performClick()
        rule.waitUntil(5_000) { runBlocking { repo.allItems().first { it.id == id }.status == Status.LOW } }
        waitFor(hasTestTag("status_${id}_LOW") and isSelected())

        rule.onNodeWithTag("tab_SHOPPING").performClick()
        waitFor(hasTestTag("shop_$id"))
        waitFor(hasText("1 item low or out"))
        rule.onNodeWithTag("bought_$id").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("shop_$id")).fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("Everything's stocked.").assertIsDisplayed()
        assertEquals(Status.ENOUGH, runBlocking { repo.allItems().first { it.id == id }.status })
    }

    @Test fun outAndMarkAllBought() {
        val dahi = idOf("Dahi"); val atta = idOf("Atta")
        search("Dahi"); rule.onNodeWithTag("status_${dahi}_OUT").performClick()
        search("Atta"); rule.onNodeWithTag("status_${atta}_LOW").performClick()
        rule.onNodeWithTag("tab_SHOPPING").performClick()
        waitFor(hasTestTag("shop_$dahi"))
        waitFor(hasTestTag("shop_$atta"))
        rule.onNodeWithTag("all_bought").performClick()
        rule.onNodeWithTag("confirm_all_bought").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Everything's stocked.")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun useFirstAppearsInNeedsAttention() {
        val id = idOf("Carrots")
        search("Carrots")
        rule.onNodeWithTag("status_${id}_USE_FIRST").performClick()
        rule.onNodeWithTag("search").performTextClearance()
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("attention_$id")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Needs attention", substring = true, ignoreCase = true).assertIsDisplayed()
        rule.onNodeWithTag("header_subtitle").assertTextContains("1 to use first")
    }

    @Test fun dueCheckDateIsFlaggedAndCanBeCleared() {
        val id = idOf("Paneer")
        runBlocking { repo.setCheckDate(id, LocalDate.now().minusDays(1)) }
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("checked_$id")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("header_subtitle").assertTextContains("1 check due")
        rule.onNodeWithTag("checked_$id").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("attention_$id")).fetchSemanticsNodes().isEmpty() }
        assertEquals(null, runBlocking { repo.allItems().first { it.id == id }.checkDate })
    }

    @Test fun addEditAndDeleteItem() {
        rule.onNodeWithTag("add_item").performClick()
        rule.onNodeWithTag("editor_name").performTextInput("Bhindi")
        rule.onNodeWithTag("editor_loc_FRIDGE").performClick()
        rule.onNodeWithTag("editor_status_USE_FIRST").performClick()
        rule.onNodeWithTag("editor_check_2d").performClick()
        rule.onNodeWithTag("editor_save").performClick()
        rule.waitUntil(5_000) { runBlocking { repo.allItems().any { it.name == "Bhindi" } } }
        val added = runBlocking { repo.allItems().first { it.name == "Bhindi" } }
        assertEquals(Status.USE_FIRST, added.status)
        assertEquals(LocalDate.now().plusDays(2), added.checkDate)

        search("Bhindi")
        rule.onNode(hasText("Bhindi") and !hasTestTag("search")).performClick()
        rule.onNodeWithTag("editor_name").performTextClearance()
        rule.onNodeWithTag("editor_name").performTextInput("Okra")
        rule.onNodeWithTag("editor_save").performClick()
        rule.waitUntil(5_000) { runBlocking { repo.allItems().any { it.name == "Okra" } } }

        search("Okra")
        rule.onNode(hasText("Okra") and !hasTestTag("search")).performClick()
        rule.onNodeWithTag("editor_delete").performClick()
        rule.waitUntil(5_000) { runBlocking { repo.allItems().none { it.name == "Okra" } } }
        rule.onNodeWithText("No items match.").assertIsDisplayed()
    }

    @Test fun addCustomReminder() {
        rule.onNodeWithTag("tab_ROUTINE").performClick()
        rule.onNodeWithTag("add_reminder").performClick()
        rule.onNodeWithTag("reminder_label").performTextClearance()
        rule.onNodeWithTag("reminder_label").performTextInput("Meal prep check")
        rule.onNodeWithTag("day_WEDNESDAY").performClick()
        rule.onNodeWithTag("reminder_save").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Meal prep check", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Meal prep check · Wed, Sun", substring = true).assertIsDisplayed()
        runBlocking {
            val all = repo.allItems() // sanity: inventory untouched
            assertTrue(all.isNotEmpty())
        }
    }

    @Test fun deleteAllItemsWithConfirmation() {
        rule.onNodeWithTag("tab_ROUTINE").performClick()
        rule.onNodeWithTag("routine").performScrollToNode(hasTestTag("delete_all"))
        rule.onNodeWithTag("delete_all").performClick()
        rule.onNodeWithText("Cancel").performClick()
        assertTrue(runBlocking { repo.allItems().isNotEmpty() })

        rule.onNodeWithTag("delete_all").performClick()
        rule.onNodeWithTag("confirm_delete_all").performClick()
        rule.waitUntil(5_000) { runBlocking { repo.allItems().isEmpty() } }
        assertTrue(runBlocking { repo.reminders.first().isNotEmpty() })

        rule.onNodeWithTag("tab_INVENTORY").performClick()
        waitFor(hasText("No items yet. Tap + to add one."))
        rule.onNodeWithTag("header_subtitle").assertTextContains("No items yet")
        rule.onNodeWithTag("tab_SHOPPING").performClick()
        waitFor(hasText("No items yet."))

        // The sample list is opt-in now: load it back from Routine.
        rule.onNodeWithTag("tab_ROUTINE").performClick()
        rule.onNodeWithTag("routine").performScrollToNode(hasTestTag("reset"))
        rule.onNodeWithText("Load sample grocery list").performClick()
        rule.onNodeWithTag("confirm_reset").performClick()
        rule.waitUntil(5_000) { runBlocking { repo.allItems().size == com.myinventory.app.domain.DEFAULT_ITEMS.size } }
        rule.onNodeWithTag("tab_INVENTORY").performClick()
        rule.onNodeWithTag("header_subtitle").assertTextContains("All stocked up")
    }

    @Test fun statusSurvivesActivityRecreation() {
        val id = idOf("Milk")
        search("Milk")
        rule.onNodeWithTag("status_${id}_OUT").performClick()
        rule.waitUntil(5_000) { runBlocking { repo.allItems().first { it.id == id }.status == Status.OUT } }
        rule.activityRule.scenario.recreate()
        waitFor(hasTestTag("search"))
        search("Milk")
        waitFor(hasTestTag("status_${id}_OUT") and isSelected())
    }
}
