package com.expensu.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickExpenseParserTest {

    @Test
    fun `extracts amount category place and note from natural phrase`() {
        val parsed = QuickExpenseParser.parse("Spent 240 on coffee at Blue Tokai")
        assertEquals(240.0, parsed.amount!!, 1e-6)
        assertEquals("Coffee", parsed.category)
        assertEquals("Blue Tokai", parsed.place)
        assertFalse(parsed.isIncome)
        assertTrue(parsed.note.contains("Coffee", ignoreCase = true))
    }

    @Test
    fun `recognizes income phrases`() {
        val parsed = QuickExpenseParser.parse("Received 50000 salary")
        assertEquals(50000.0, parsed.amount!!, 1e-6)
        assertEquals("Salary", parsed.category)
        assertTrue(parsed.isIncome)
    }
}
