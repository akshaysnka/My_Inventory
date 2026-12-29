package com.myinventory.app

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.myinventory.app.domain.MAX_QUANTITY_LENGTH
import com.myinventory.app.domain.Status
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuantityUiTest {
    @get:Rule(order = 0) val awake = AwakeRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Before fun setUp() {
        keepScreenOn(rule)
        freshData()
        rule.waitFor(hasTestTag("tab_INVENTORY"))
    }

    private fun item(name: String) = runBlocking { testRepo.allItems().first { it.name == name } }

    private fun search(text: String) {
        rule.onNodeWithTag("search").performTextClearance()
        rule.onNodeWithTag("search").performTextInput(text)
        // Let the keyboard finish closing; taps during its animation can land on moving UI.
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        rule.waitForIdle()
    }

    private fun addItem(name: String, status: String, quantity: String?) {
        rule.onNodeWithTag("add_item").performClick()
        rule.onNodeWithTag("editor_name").performTextInput(name)
        rule.onNodeWithTag("editor_status_$status").performClick()
        quantity?.let { rule.onNodeWithTag("editor_quantity").performTextInput(it) }
        rule.onNodeWithTag("editor_save").performClick()
        rule.waitUntil(5_000) { runBlocking { testRepo.allItems().any { it.name == name.trim() } } }
    }

    @Test fun addWithQuantityShowsItEverywhere() {
        addItem("Okra", "LOW", "  250   g ")
        val okra = item("Okra")
        assertEquals("250 g", okra.quantity)
        search("Okra")
        rule.waitFor(hasTestTag("details_${okra.id}"))
        rule.onNodeWithTag("details_${okra.id}", useUnmergedTree = true).assertTextContains("250 g left", substring = true)
        rule.goToTab("SHOPPING")
        rule.waitFor(hasTestTag("shop_details_${okra.id}"))
        rule.onNodeWithTag("shop_details_${okra.id}").assertTextContains("Low · 250 g left")
    }

    @Test fun addWithoutQuantityIsFine() {
        addItem("Lauki", "ENOUGH", null)
        assertNull(item("Lauki").quantity)
    }

    @Test fun markingOutClearsQuantity() {
        addItem("Methi", "ENOUGH", "1 bunch")
        val id = item("Methi").id
        search("Methi")
        rule.waitFor(hasTestTag("details_$id")) // shown before marking Out, so the waitGone below means something
        rule.onNodeWithTag("status_${id}_OUT").performClick()
        rule.waitUntil(5_000) { item("Methi").quantity == null }
        rule.waitGone(hasTestTag("details_$id"))
    }

    @Test fun boughtClearsQuantity() {
        addItem("Jaggery block", "LOW", "a little")
        val id = item("Jaggery block").id
        rule.goToTab("SHOPPING")
        rule.waitFor(hasTestTag("bought_$id"))
        rule.onNodeWithTag("bought_$id").performClick()
        rule.waitUntil(5_000) { item("Jaggery block").let { it.status == Status.ENOUGH && it.quantity == null } }
    }

    @Test fun quantityFieldDisabledWhenOutAndNothingSaved() {
        rule.onNodeWithTag("add_item").performClick()
        rule.onNodeWithTag("editor_name").performTextInput("Hing")
        rule.onNodeWithTag("editor_quantity").performTextInput("5 g")
        rule.onNodeWithTag("editor_status_OUT").performClick()
        rule.onNodeWithTag("editor_quantity").assertIsNotEnabled()
        rule.onNodeWithTag("editor_save").performClick()
        rule.waitUntil(5_000) { runBlocking { testRepo.allItems().count { it.name == "Hing" } == 2 } }
        val added = runBlocking { testRepo.allItems().filter { it.name == "Hing" }.maxBy { it.id } }
        assertEquals(Status.OUT, added.status)
        assertNull(added.quantity)
    }

    @Test fun longQuantityIsCapped() {
        rule.onNodeWithTag("add_item").performClick()
        rule.onNodeWithTag("editor_name").performTextInput("Poha thick")
        rule.onNodeWithTag("editor_quantity").performTextReplacement("9".repeat(MAX_QUANTITY_LENGTH + 25))
        rule.onNodeWithTag("editor_save").performClick()
        rule.waitUntil(5_000) { runBlocking { testRepo.allItems().any { it.name == "Poha thick" } } }
        assertEquals(MAX_QUANTITY_LENGTH, item("Poha thick").quantity!!.length)
    }

    @Test fun keyboardDoneLeavesTheField() {
        rule.onNodeWithTag("add_item").performClick()
        rule.onNodeWithTag("editor_name").performTextInput("Arbi")
        rule.onNodeWithTag("editor_name").assertIsFocused()
        rule.onNodeWithTag("editor_name").performImeAction()
        rule.waitForIdle()
        rule.onNodeWithTag("editor_name").assertIsNotFocused()
    }

    @Test fun editingKeepsAndChangesQuantity() {
        addItem("Rajma", "LOW", "1 cup")
        val id = item("Rajma").id
        search("Rajma")
        rule.waitFor(hasText("Rajma") and !hasTestTag("search"))
        rule.onNode(hasText("Rajma") and !hasTestTag("search")).performClick()
        rule.waitFor(hasTestTag("editor_quantity"))
        rule.onNodeWithTag("editor_quantity").assertTextContains("1 cup")
        rule.onNodeWithTag("editor_quantity").performTextReplacement("")
        rule.onNodeWithTag("editor_save").performClick()
        rule.waitUntil(5_000) { item("Rajma").quantity == null }
        assertEquals(id, item("Rajma").id)
    }
}
