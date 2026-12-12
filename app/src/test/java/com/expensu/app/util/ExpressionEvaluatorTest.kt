package com.expensu.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpressionEvaluatorTest {

    private val delta = 1e-6

    @Test
    fun `evaluates operator precedence correctly`() {
        assertEquals(14.0, ExpressionEvaluator.evaluate("2 + 3 * 4")!!, delta)
        assertEquals(35.82, ExpressionEvaluator.evaluate("95÷3+4.15")!!, delta)
    }

    @Test
    fun `evaluates percentages in sums and products`() {
        assertEquals(118.0, ExpressionEvaluator.evaluate("100 + 18%")!!, delta)
        assertEquals(90.0, ExpressionEvaluator.evaluate("100 - 10%")!!, delta)
        assertEquals(30.0, ExpressionEvaluator.evaluate("200 × 15%")!!, delta)
        assertEquals(0.5, ExpressionEvaluator.evaluate("50%")!!, delta)
    }

    @Test
    fun `handles parentheses and unicode minus`() {
        assertEquals(20.0, ExpressionEvaluator.evaluate("(2 + 3) × 4")!!, delta)
        assertEquals(6.5, ExpressionEvaluator.evaluate("10 − 3.5")!!, delta)
    }

    @Test
    fun `returns null on divide by zero or malformed trailing operator`() {
        assertNull(ExpressionEvaluator.evaluate("10 / 0"))
        assertNull(ExpressionEvaluator.evaluate("45+"))
        assertNull(ExpressionEvaluator.evaluate(""))
    }
}
