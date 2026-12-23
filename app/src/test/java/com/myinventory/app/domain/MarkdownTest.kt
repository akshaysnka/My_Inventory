package com.myinventory.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MarkdownTest {
    private val today = LocalDate.of(2026, 12, 23)

    @Test fun fullReport() {
        val items = listOf(
            Item(name = "Toor dal", location = Location.PANTRY, status = Status.LOW, quantity = "500 g"),
            Item(name = "Basmati rice", location = Location.PANTRY),
            Item(name = "Carrots", location = Location.FRIDGE, status = Status.USE_FIRST),
            Item(name = "Dahi", location = Location.FRIDGE, status = Status.OUT, checkDate = LocalDate.of(2026, 12, 20)),
        )
        val md = markdownReport(items, today)
        assertTrue(md, md.startsWith("# Grocery inventory\n\n_Exported 23 Dec 2026 from the Inventory app · 4 items_\n"))
        assertTrue(md, md.contains("**Summary:** 2 to buy · 1 to use first · 1 check due"))
        assertTrue(md, md.contains("## Shopping list (Low or Out)\n\n- [ ] Dahi — Out (Fridge)\n- [ ] Toor dal — Low, 500 g left (Pantry)\n"))
        assertTrue(md, md.contains("## Needs attention\n\n- Dahi — check due 20 Dec 2026\n- Carrots — use first\n"))
        assertTrue(md, md.contains("## Fridge (2)\n\n| Item | Status | Quantity left | Check date |\n| --- | --- | --- | --- |\n| Carrots | Use first |  |  |\n| Dahi | Out |  | 20 Dec 2026 (due) |\n"))
        assertTrue(md, md.contains("## Pantry (2)\n\n| Item | Status | Quantity left | Check date |\n| --- | --- | --- | --- |\n| Basmati rice | Enough |  |  |\n| Toor dal | Low | 500 g |  |\n"))
        assertFalse(md, md.contains("## Freezer"))
        assertTrue(md, md.contains("Enough: Enough for your next meal prep"))
    }

    @Test fun specialCharactersAreEscaped() {
        val items = listOf(Item(name = "Chips | *spicy* _hot_ [x] #1 <b>", location = Location.PANTRY, quantity = "a|b"))
        val md = markdownReport(items, today)
        assertTrue(md, md.contains("| Chips \\| \\*spicy\\* \\_hot\\_ \\[x\\] \\#1 &lt;b&gt; | Enough | a\\|b |  |"))
    }

    @Test fun emptyInventory() {
        val md = markdownReport(emptyList(), today)
        assertTrue(md, md.contains("_Exported 23 Dec 2026 from the Inventory app · 0 items_"))
        assertTrue(md, md.contains("No items in the inventory."))
        assertFalse(md, md.contains("## Shopping list"))
    }

    @Test fun singleItemGrammar() {
        val md = markdownReport(listOf(Item(name = "Salt", location = Location.PANTRY)), today)
        assertTrue(md, md.contains("· 1 item_"))
        assertTrue(md, md.contains("**Summary:** All stocked up"))
    }

    @Test fun markdownFileName() {
        assertEquals("inventory-2026-12-23.md", markdownFileName(today))
    }

    @Test fun escapeHelper() {
        assertEquals("a\\\\b", mdEscape("a\\b"))
        assertEquals("line one line two", mdEscape("line one\nline two"))
    }
}
