package com.myinventory.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class RulesTest {
    private val today = LocalDate.of(2026, 12, 17) // a Thursday

    private fun item(
        name: String,
        status: Status = Status.ENOUGH,
        location: Location = Location.PANTRY,
        checkDate: LocalDate? = null,
    ) = Item(id = name.hashCode().toLong(), name = name, location = location, status = status, checkDate = checkDate)

    @Test fun shoppingListContainsOnlyLowAndOut() {
        val items = listOf(
            item("Rice", Status.ENOUGH),
            item("Dal", Status.LOW),
            item("Dahi", Status.OUT, Location.FRIDGE),
            item("Carrots", Status.USE_FIRST, Location.FRIDGE),
        )
        assertEquals(listOf("Dahi", "Dal"), shoppingList(items).map { it.name })
    }

    @Test fun shoppingListSortsByLocationThenOutBeforeLowThenName() {
        val items = listOf(
            item("Atta", Status.LOW, Location.PANTRY),
            item("Peas", Status.OUT, Location.FREEZER),
            item("Toor dal", Status.OUT, Location.PANTRY),
            item("Milk", Status.LOW, Location.FRIDGE),
            item("Basmati rice", Status.LOW, Location.PANTRY),
        )
        assertEquals(
            listOf("Milk", "Toor dal", "Atta", "Basmati rice", "Peas"),
            shoppingList(items).map { it.name },
        )
    }

    @Test fun checkDueWhenDateIsTodayOrPast() {
        assertTrue(isCheckDue(item("A", checkDate = today), today))
        assertTrue(isCheckDue(item("B", checkDate = today.minusDays(3)), today))
        assertEquals(false, isCheckDue(item("C", checkDate = today.plusDays(1)), today))
        assertEquals(false, isCheckDue(item("D"), today))
    }

    @Test fun attentionIncludesUseFirstAndDueChecksOnly() {
        val items = listOf(
            item("Rice"),
            item("Beans", Status.USE_FIRST, Location.FRIDGE),
            item("Paneer", checkDate = today.minusDays(1)),
            item("Ghee", checkDate = today.plusDays(5)),
            item("Tomatoes", Status.LOW, checkDate = today),
        )
        assertEquals(listOf("Paneer", "Tomatoes", "Beans"), attention(items, today).map { it.name })
    }

    @Test fun nextTriggerLaterSameDay() {
        val r = Reminder(label = "x", days = setOf(DayOfWeek.THURSDAY), hour = 18, minute = 30)
        assertEquals(LocalDateTime.of(2026, 12, 17, 18, 30), nextTrigger(r, today.atTime(9, 0)))
    }

    @Test fun nextTriggerSkipsPastTimeToNextMatchingDay() {
        val r = Reminder(label = "x", days = setOf(DayOfWeek.THURSDAY, DayOfWeek.SUNDAY), hour = 8, minute = 0)
        assertEquals(LocalDateTime.of(2026, 12, 20, 8, 0), nextTrigger(r, today.atTime(9, 0)))
    }

    @Test fun nextTriggerWrapsToNextWeekWhenOnlyTodayAndPassed() {
        val r = Reminder(label = "x", days = setOf(DayOfWeek.THURSDAY), hour = 8, minute = 0)
        assertEquals(LocalDateTime.of(2026, 12, 24, 8, 0), nextTrigger(r, today.atTime(8, 0)))
    }

    @Test fun nextTriggerNullWhenDisabledOrNoDays() {
        assertNull(nextTrigger(Reminder(label = "x", days = emptySet(), hour = 8, minute = 0), today.atTime(1, 0)))
        assertNull(nextTrigger(Reminder(label = "x", days = setOf(DayOfWeek.MONDAY), hour = 8, minute = 0, enabled = false), today.atTime(1, 0)))
    }

    @Test fun summaryCountsEachCategory() {
        val items = listOf(
            item("A", Status.LOW), item("B", Status.OUT), item("C", Status.USE_FIRST),
            item("D", checkDate = today),
        )
        assertEquals("2 to buy · 1 to use first · 1 check due", summary(items, today))
        assertEquals("All stocked up", summary(listOf(item("Rice")), today))
        assertEquals("No items yet", summary(emptyList(), today))
    }

    @Test fun shareTextGroupsByLocation() {
        val items = listOf(item("Dahi", Status.OUT, Location.FRIDGE), item("Atta", Status.LOW))
        assertEquals("Shopping list\n\nFridge\n• Dahi (out)\n\nPantry\n• Atta (low)", shareText(items))
    }

    @Test fun filterByTileAndQuery() {
        val items = listOf(item("Toor dal", Status.LOW), item("Moong dal"), item("Rice", Status.LOW))
        assertEquals(listOf("Toor dal"), filterItems(items, QuickFilter.TO_BUY, "dal", today).map { it.name })
        assertEquals(2, filterItems(items, null, "DAL", today).size)
        assertEquals(3, filterItems(items, null, "  ", today).size)
    }

    @Test fun tilesCountAndFilterTheSameItems() {
        val items = listOf(
            item("Low", Status.LOW), item("Out", Status.OUT), item("Use", Status.USE_FIRST), item("Fine"),
            item("Due", checkDate = today), item("Overdue use", Status.USE_FIRST, checkDate = today.minusDays(3)),
            item("Later", checkDate = today.plusDays(1)),
        )
        fun names(f: QuickFilter) = filterItems(items, f, "", today).map { it.name }
        assertEquals(listOf("Low", "Out"), names(QuickFilter.TO_BUY))
        assertEquals(listOf("Use", "Overdue use"), names(QuickFilter.USE_FIRST))
        assertEquals(listOf("Due", "Overdue use"), names(QuickFilter.CHECK_DUE))
        QuickFilter.entries.forEach { assertEquals(names(it).size, it.count(items, today)) }
        assertEquals(shoppingList(items).size, QuickFilter.TO_BUY.count(items, today))
    }

    @Test fun displayDateShowsYearOnlyWhenNotThisYear() {
        assertEquals("1 Aug", displayDate(LocalDate.of(2026, 8, 1), today))
        assertEquals("1 Aug 2027", displayDate(LocalDate.of(2027, 8, 1), today))
        assertEquals("1 Aug 2028", displayDate(LocalDate.of(2028, 8, 1), today))
        assertEquals("30 Dec 2025", displayDate(LocalDate.of(2025, 12, 30), today))
    }

    @Test fun defaultsCoverEveryLocationAndIncludeStaples() {
        val names = DEFAULT_ITEMS.map { it.name }
        listOf("Toor dal", "Basmati rice", "Broccoli", "Carrots", "Dahi").forEach { assertTrue(it, it in names) }
        assertEquals(Location.entries.toSet(), DEFAULT_ITEMS.map { it.location }.toSet())
        assertEquals(names.size, names.toSet().size)
    }
}
