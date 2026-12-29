package com.myinventory.app

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.Location
import com.myinventory.app.domain.Status
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Undo, the filter tiles, ticking off shopping items, and moving in and out of Settings. */
@RunWith(AndroidJUnit4::class)
class RedesignTest {
    @get:Rule(order = 0) val awake = AwakeRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    private val yesterday = LocalDate.now().minusDays(1)
    private val start = listOf(
        Item(name = "Atta", location = Location.PANTRY, status = Status.LOW, quantity = "1 kg"),
        Item(name = "Dahi", location = Location.FRIDGE, status = Status.OUT),
        Item(name = "Milk", location = Location.FRIDGE, status = Status.LOW, quantity = "half"),
        Item(name = "Palak", location = Location.FRIDGE, status = Status.USE_FIRST, checkDate = yesterday),
        Item(name = "Rice", location = Location.PANTRY),
    )

    @Before fun setUp() {
        keepScreenOn(rule)
        freshData()
        runBlocking { testRepo.replaceAll(start, testRepo.allReminders()) }
        rule.waitFor(hasTestTag("row_${id("Palak")}"))
    }

    private fun items() = runBlocking { testRepo.allItems() }
    private fun item(name: String) = items().first { it.name == name }
    private fun id(name: String) = item(name).id
    private fun plain() = items().map { it.copy(updatedAt = 0) }.sortedBy { it.id }
    private fun undo() { rule.waitFor(hasTestTag("snackbar_undo")); rule.onNodeWithTag("snackbar_undo").performClick() }
    private fun search(text: String) {
        rule.onNodeWithTag("search").performTextReplacement(text)
        Espresso.closeSoftKeyboard()
        rule.waitForIdle()
    }

    @Test fun undoStatusChangeBringsBackQuantity() {
        val before = plain()
        search("Milk")
        rule.onNodeWithTag("status_${id("Milk")}_OUT").performClick()
        rule.waitUntil(5_000) { item("Milk").status == Status.OUT && item("Milk").quantity == null }
        rule.waitFor(hasText("Milk set to Out"))
        undo()
        rule.waitUntil(5_000) { plain() == before }
        rule.waitGone(hasTestTag("snackbar"))
    }

    @Test fun tappingTheCurrentStatusOffersNothing() {
        search("Rice")
        rule.onNodeWithTag("status_${id("Rice")}_ENOUGH").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("snackbar").assertDoesNotExist()
    }

    @Test fun undoBought() {
        val before = plain()
        rule.goToTab("SHOPPING")
        rule.onNodeWithTag("bought_${id("Milk")}").performClick()
        rule.waitUntil(5_000) { item("Milk").status == Status.ENOUGH }
        undo()
        rule.waitUntil(5_000) { plain() == before }
        rule.waitFor(hasTestTag("shop_${id("Milk")}"))
        rule.waitUntil(5_000) { runCatching { rule.onNodeWithTag("bought_${id("Milk")}").assertIsOff() }.isSuccess }
    }

    @Test fun tickingSeveralQuicklyBuysThemAll() {
        rule.goToTab("SHOPPING")
        val ids = listOf("Dahi", "Milk", "Atta").map(::id)
        ids.forEach { rule.onNodeWithTag("bought_$it").performClick() }
        rule.waitUntil(5_000) { items().none { it.status == Status.LOW || it.status == Status.OUT } }
        ids.forEach { rule.waitGone(hasTestTag("shop_$it")) }
        rule.waitFor(hasText("Everything's stocked."))
    }

    @Test fun undoMarkAllBought() {
        val before = plain()
        rule.goToTab("SHOPPING")
        rule.onNodeWithTag("all_bought").performClick()
        rule.waitFor(hasText("3 items marked bought"))
        undo()
        rule.waitUntil(5_000) { plain() == before }
        rule.waitFor(hasText("3 items low or out"))
    }

    @Test fun undoDelete() {
        val before = plain()
        search("Palak")
        rule.onNode(hasText("Palak") and !hasTestTag("search")).performClick()
        rule.onNodeWithTag("editor_delete").performClick()
        rule.waitUntil(5_000) { items().none { it.name == "Palak" } }
        undo()
        rule.waitUntil(5_000) { plain() == before }
        rule.waitFor(hasTestTag("row_${id("Palak")}"))
    }

    @Test fun undoChecked() {
        rule.onNodeWithTag("checked_${id("Palak")}").performClick()
        rule.waitUntil(5_000) { item("Palak").checkDate == null }
        undo()
        rule.waitUntil(5_000) { item("Palak").checkDate == yesterday }
    }

    /** An Undo left on screen while the item is edited would overwrite the edit. */
    @Test fun savingAnEditWithdrawsAnOlderUndo() {
        search("Milk")
        val id = id("Milk")
        rule.onNodeWithTag("status_${id}_ENOUGH").performClick()
        rule.waitFor(hasTestTag("snackbar_undo"))
        runBlocking { rule.runOnUiThread { rule.activity.viewModelForTest().saveItem(item("Milk").copy(name = "Milk 2")) } }
        rule.waitUntil(5_000) { items().any { it.name == "Milk 2" } }
        rule.waitGone(hasTestTag("snackbar"), 1_500)
        assertEquals(Status.ENOUGH, item("Milk 2").status)
    }

    @Test fun toastLeavesByItselfAndStaysGone() {
        rule.onNodeWithTag("checked_${id("Palak")}").performClick()
        rule.waitFor(hasTestTag("snackbar"))
        rule.waitGone(hasTestTag("snackbar"), 15_000)
        rule.goToTab("SHOPPING")
        rule.activityRule.scenario.recreate()
        rule.waitFor(hasTestTag("shopping_list"))
        rule.onNodeWithTag("snackbar").assertDoesNotExist()
    }

    @Test fun tilesFilterAndToggleOff() {
        rule.onNodeWithTag("filter_USE_FIRST").performClick().assertIsOn()
        rule.waitGone(hasTestTag("row_${id("Rice")}"))
        rule.onNodeWithTag("row_${id("Palak")}").assertIsDisplayed()
        rule.onNodeWithTag("attention_${id("Palak")}").assertDoesNotExist()
        rule.onNodeWithTag("filter_TO_BUY").performClick().assertIsOn()
        rule.onNodeWithTag("filter_USE_FIRST").assertIsOff()
        rule.waitFor(hasTestTag("row_${id("Milk")}"))
        rule.waitGone(hasTestTag("row_${id("Palak")}"))
        rule.onNodeWithTag("filter_TO_BUY").performClick().assertIsOff()
        rule.waitFor(hasTestTag("attention_${id("Palak")}"))
    }

    @Test fun tapTargetsAreAtLeast48dp() {
        val tags = Status.entries.map { "status_${id("Dahi")}_${it.name}" } + "add_item"
        tags.forEach { rule.onNodeWithTag(it).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp) }
        rule.goToTab("SHOPPING")
        rule.onNodeWithTag("bought_${id("Dahi")}").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test fun settingsOpensAndClosesThreeWays() {
        fun open() {
            rule.onNodeWithTag("open_settings").performClick()
            rule.waitFor(hasTestTag("settings")); rule.waitGone(hasTestTag("routine"))
        }
        fun closed() { rule.waitFor(hasTestTag("routine")); rule.waitGone(hasTestTag("settings")) }
        rule.goToTab("ROUTINE")
        open(); rule.onNodeWithTag("settings_back").performClick(); closed()
        open(); Espresso.pressBack(); closed()
        open(); rule.onNodeWithTag("tab_ROUTINE").performClick(); closed()
        open(); rule.activityRule.scenario.recreate(); rule.waitFor(hasTestTag("settings"))
    }

    /** Bug 10: scrolling down to the check date took Save and Cancel off the top of the sheet. */
    @Test fun saveStaysVisibleWhenTheFormScrolls() {
        rule.onNodeWithTag("add_item").performClick()
        rule.onNodeWithTag("editor_name").performTextInput("Okra") // opens the keyboard
        rule.onNodeWithTag("editor_check_pick").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("editor_cancel").assertIsDisplayed()
        rule.onNodeWithTag("editor_save").assertIsDisplayed().performClick()
        rule.waitUntil(5_000) { items().any { it.name == "Okra" } }
    }

    @Test fun cancelLeavesTheItemAlone() {
        val before = plain()
        search("Rice")
        rule.onNode(hasText("Rice") and !hasTestTag("search")).performClick()
        rule.onNodeWithTag("editor_name").performTextInput("X")
        rule.onNodeWithTag("editor_status_OUT").performClick()
        rule.onNodeWithTag("editor_cancel").performClick()
        rule.waitGone(hasTestTag("editor_name"))
        assertEquals(before, plain())
    }

    @Test fun rowSaysTheStatusInWords() {
        rule.onNodeWithTag("details_${id("Milk")}", useUnmergedTree = true).assertTextContains("Low · half left")
        rule.onNode(hasText("Dahi") and hasText("Out")).assertExists()
    }

    /** Bug 8: every flow worked while the titles and item names were black on black. */
    @Test fun titlesAndNamesAreLightOnDark() {
        fun assertLight(text: String) {
            val pixels = rule.onNode(hasText(text), useUnmergedTree = true).captureToImage().toPixelMap()
            var brightest = 0f
            for (x in 0 until pixels.width) for (y in 0 until pixels.height) brightest = maxOf(brightest, pixels[x, y].luminance())
            assertTrue("\"$text\" is too dark to read ($brightest)", brightest > 0.6f)
        }
        rule.onNodeWithTag("filter_USE_FIRST").performClick() // so each name is on screen once
        rule.waitGone(hasTestTag("attention_${id("Palak")}"))
        assertLight("Fridge"); assertLight("Palak")
        rule.goToTab("SHOPPING"); assertLight("Dahi"); assertLight("Mark all as bought")
        rule.goToTab("ROUTINE"); assertLight("Reminders"); assertLight("Every Sunday")
        rule.onNodeWithTag("open_settings").performClick()
        rule.waitGone(hasTestTag("routine"))
        assertLight("Settings"); assertLight("Export backup")
    }

    /** Bug 12: beside the status dots, names longer than about 17 letters ended in "…". */
    @Test fun longNamesAndDetailsWrapInsteadOfBeingCutOff() {
        val long = "Homemade ginger garlic paste with green chillies, the big jar at the back of the top shelf in fridge"
        val oneWord = "Supercalifragilisticexpialidocious"
        runBlocking {
            testRepo.replaceAll(
                listOf(
                    Item(name = long, location = Location.FRIDGE, status = Status.LOW, quantity = "about two and a half small steel boxes", checkDate = yesterday),
                    Item(name = oneWord, location = Location.FRIDGE, status = Status.OUT),
                ),
                testRepo.allReminders(),
            )
        }
        fun assertWhole(text: String) {
            rule.waitFor(hasText(text, substring = true))
            val nodes = rule.onAllNodes(hasText(text, substring = true), useUnmergedTree = true)
            for (i in nodes.fetchSemanticsNodes().indices) {
                val layouts = mutableListOf<TextLayoutResult>()
                nodes[i].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                val l = layouts.single()
                // Not hasVisualOverflow: that is also true for one long word broken over two lines, which is fine.
                val whole = !l.didOverflowHeight && (0 until l.lineCount).none(l::isLineEllipsized) &&
                    l.getLineEnd(l.lineCount - 1) == l.layoutInput.text.length
                assertTrue("\"$text\" is cut off", whole)
            }
        }
        listOf(long, oneWord, "steel boxes left").forEach(::assertWhole) // rows, and Needs attention
        // The dots keep their full size beside a tall row.
        Status.entries.forEach { rule.onNodeWithTag("status_${id(oneWord)}_${it.name}").assertWidthIsAtLeast(48.dp) }
        rule.goToTab("SHOPPING")
        listOf(long, oneWord, "steel boxes left").forEach(::assertWhole)
    }
}
