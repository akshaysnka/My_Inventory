package com.myinventory.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuantityTest {
    @Test fun blankQuantityBecomesNull() {
        assertNull(normalizeQuantity(null))
        assertNull(normalizeQuantity(""))
        assertNull(normalizeQuantity("   \n\t "))
    }

    @Test fun quantityIsTrimmedAndWhitespaceCollapsed() {
        assertEquals("500 g", normalizeQuantity("  500   g \n"))
        assertEquals("2 packets left", normalizeQuantity("2\npackets\tleft"))
    }

    @Test fun quantityIsCappedAtMaxLength() {
        val long = "x".repeat(100)
        assertEquals(MAX_QUANTITY_LENGTH, normalizeQuantity(long)!!.length)
    }

    @Test fun emojiAreNotSplitWhenCapping() {
        val q = "🥕".repeat(MAX_QUANTITY_LENGTH) // each carrot is 2 UTF-16 chars
        val capped = normalizeQuantity(q)!!
        assertEquals(MAX_QUANTITY_LENGTH, capped.codePointCount(0, capped.length))
        assertEquals(false, Character.isHighSurrogate(capped.last()))
    }

    @Test fun normalizedItemClearsQuantityWhenOut() {
        val item = Item(name = "  Toor   dal ", location = Location.PANTRY, status = Status.OUT, quantity = "1 kg")
        val n = item.normalized()
        assertEquals("Toor dal", n.name)
        assertNull(n.quantity)
    }

    @Test fun normalizedItemKeepsQuantityOtherwise() {
        val n = Item(name = "Dahi", location = Location.FRIDGE, status = Status.LOW, quantity = " half tub ").normalized()
        assertEquals("half tub", n.quantity)
    }

    @Test fun nameIsCappedAtMaxLength() {
        val n = Item(name = "a".repeat(500), location = Location.PANTRY).normalized()
        assertEquals(MAX_NAME_LENGTH, n.name.length)
    }

    @Test fun shareTextIncludesQuantity() {
        val items = listOf(Item(name = "Atta", location = Location.PANTRY, status = Status.LOW, quantity = "1 kg"))
        assertEquals("Shopping list\n\nPantry\n• Atta (low, 1 kg left)", shareText(items))
    }
}
