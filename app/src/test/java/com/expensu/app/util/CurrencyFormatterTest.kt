package com.expensu.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyFormatterTest {

    private fun digitsOf(formatted: String): String = formatted.filter { it.isDigit() }

    @Test
    fun `inr amounts are rendered with the rupee symbol`() {
        val formatted = CurrencyFormatter.format(1234.56, "INR")
        assertTrue(formatted.contains("₹"))
        assertEquals("123456", digitsOf(formatted))
    }

    @Test
    fun `usd and eur render with their symbols`() {
        assertTrue(CurrencyFormatter.format(42.5, "USD").contains("$"))
        assertTrue(CurrencyFormatter.format(42.5, "EUR").contains("€"))
    }

    @Test
    fun `currency code is matched case insensitively`() {
        assertEquals(
            CurrencyFormatter.format(100.0, "INR"),
            CurrencyFormatter.format(100.0, "inr")
        )
    }

    @Test
    fun `a negative amount keeps its minus sign`() {
        val formatted = CurrencyFormatter.format(-42.5, "USD")
        assertTrue(formatted.contains("-"))
        assertEquals("4250", digitsOf(formatted))
    }

    @Test
    fun `zero and empty currency code format safely`() {
        assertNotNull(CurrencyFormatter.format(0.0, "INR"))
        val blank = CurrencyFormatter.format(10.0, "")
        assertTrue(blank.contains("₹"))
    }

    @Test
    fun `unknown currency code falls back cleanly`() {
        val formatted = CurrencyFormatter.format(10.0, "XYZ")
        assertTrue(formatted.startsWith("XYZ "))
        assertEquals("1000", digitsOf(formatted))
    }

    @Test
    fun `compact formatter abbreviates thousands and millions`() {
        assertEquals("₹1.5k", CurrencyFormatter.formatCompact(1500.0, "INR"))
        assertEquals("$2.0M", CurrencyFormatter.formatCompact(2_000_000.0, "USD"))
        assertFalse(CurrencyFormatter.format(9_876_543.21, "INR").contains("-"))
    }
}
