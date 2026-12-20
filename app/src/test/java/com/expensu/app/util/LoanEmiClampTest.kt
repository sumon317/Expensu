package com.expensu.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoanEmiClampTest {

    @Test
    fun `huge tenure does not preallocate or produce NaN`() {
        val summary = LoanEmiCalc.calculate(100_000.0, 12.0, Int.MAX_VALUE)
        assertTrue(summary.monthlyEmi.isFinite())
        assertTrue(summary.monthlyEmi > 0.0)
        assertEquals(600, summary.schedule.size)
        assertTrue(summary.schedule.all { it.emi.isFinite() && it.closingBalance >= 0.0 })
    }

    @Test
    fun `normal loan still amortises to zero`() {
        val summary = LoanEmiCalc.calculate(500_000.0, 9.25, 60)
        assertTrue(summary.monthlyEmi.isFinite())
        assertEquals(0.0, summary.schedule.last().closingBalance, 0.01)
    }
}
