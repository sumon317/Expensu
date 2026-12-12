package com.expensu.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Protects the amount-entry contract of [MoneyParser].
 *
 * The parser is the only thing standing between free-text keyboard input and
 * a Double that ends up in the ledger, so these tests pin down three things:
 *  - the separator conventions it accepts (dot decimal, decimal comma,
 *    western/Indian thousands grouping, whitespace/NBSP grouping),
 *  - the inputs it must refuse (garbage, NaN/Infinity, scientific notation,
 *    ambiguous multi-separator numbers),
 *  - and the fact that it does NOT police the sign: it returns a negative
 *    number for "-5" and leaves the "> 0" rule to the caller.
 */
class MoneyParserTest {

    private val delta = 1e-9

    private fun parsed(input: String): Double {
        val value = MoneyParser.parse(input)
        assertNotNull("expected \"$input\" to parse", value)
        return value!!
    }

    // ---- accepted shapes -------------------------------------------------

    @Test
    fun `parses a plain decimal amount`() {
        assertEquals(12.5, parsed("12.50"), delta)
    }

    @Test
    fun `parses a whole number without a decimal part`() {
        assertEquals(1234.0, parsed("1234"), delta)
    }

    @Test
    fun `parses a sub-rupee amount`() {
        assertEquals(0.99, parsed("0.99"), delta)
    }

    @Test
    fun `treats a comma as the decimal separator when it is not a thousands group`() {
        assertEquals(12.5, parsed("12,50"), delta)
    }

    @Test
    fun `treats a dot as the decimal separator when both separators are present`() {
        assertEquals(1234.56, parsed("1,234.56"), delta)
    }

    @Test
    fun `treats a comma as the decimal separator when it is the last separator`() {
        assertEquals(1234.56, parsed("1.234,56"), delta)
    }

    @Test
    fun `treats a western thousands group as a group and not as a decimal comma`() {
        assertEquals(1234.0, parsed("1,234"), delta)
    }

    @Test
    fun `treats an indian thousands group as a group and not as a decimal comma`() {
        assertEquals(100000.0, parsed("1,00,000"), delta)
        assertEquals(1234567.0, parsed("12,34,567"), delta)
    }

    @Test
    fun `ignores surrounding whitespace`() {
        assertEquals(12.5, parsed(" 12.5 "), delta)
    }

    @Test
    fun `strips a non breaking space used as a thousands separator`() {
        assertEquals(1250.0, parsed("12\u00A050"), delta)
    }

    @Test
    fun `strips a regular space used as a thousands separator`() {
        assertEquals(1250.0, parsed("12 50"), delta)
    }

    // ---- sign handling ---------------------------------------------------

    @Test
    fun `parses a negative amount because the sign rule belongs to the caller`() {
        assertEquals(-5.0, parsed("-5"), delta)
        assertEquals(-12.5, parsed("-12,50"), delta)
    }

    @Test
    fun `parses an explicitly positive amount`() {
        assertEquals(5.0, parsed("+5"), delta)
    }

    // ---- rejected shapes -------------------------------------------------

    @Test
    fun `rejects an empty input`() {
        assertNull(MoneyParser.parse(""))
    }

    @Test
    fun `rejects an input of only whitespace`() {
        assertNull(MoneyParser.parse("  "))
        assertNull(MoneyParser.parse("\u00A0"))
    }

    @Test
    fun `rejects text that is not a number`() {
        assertNull(MoneyParser.parse("abc"))
        assertNull(MoneyParser.parse("12abc"))
    }

    @Test
    fun `rejects NaN`() {
        assertNull(MoneyParser.parse("NaN"))
        assertNull(MoneyParser.parse("-NaN"))
    }

    @Test
    fun `rejects infinity in both directions`() {
        assertNull(MoneyParser.parse("Infinity"))
        assertNull(MoneyParser.parse("-Infinity"))
    }

    @Test
    fun `rejects scientific notation because money is never exponential`() {
        assertNull(MoneyParser.parse("1e5"))
        assertNull(MoneyParser.parse("1E5"))
    }

    @Test
    fun `rejects a number with two decimal separators`() {
        assertNull(MoneyParser.parse("1.2.3"))
    }

    @Test
    fun `rejects an ambiguous triple comma group`() {
        assertNull(MoneyParser.parse("12,50,60"))
    }

    @Test
    fun `rejects a lone separator`() {
        assertNull(MoneyParser.parse("."))
        assertNull(MoneyParser.parse(","))
    }

    // ---- global guarantees ----------------------------------------------

    @Test
    fun `never returns a non finite value for any input`() {
        val inputs = listOf(
            "0", "-0", "999999999999999999999999", "1e308", "-1e308",
            "NaN", "Infinity", "-Infinity", "1.7976931348623157E309", "1_000"
        )
        inputs.forEach { input ->
            val value = MoneyParser.parse(input)
            if (value != null) {
                assertTrue("parse(\"$input\") was not finite", value.isFinite())
            }
        }
    }
}
