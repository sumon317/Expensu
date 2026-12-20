package com.expensu.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoanEmiCalcTest {

    @Test
    fun zeroInterestLoanSplitsPrincipalEvenly() {
        val summary = LoanEmiCalc.calculate(principal = 12_000.0, annualInterestRatePct = 0.0, tenureMonths = 12)
        assertEquals(1_000.0, summary.monthlyEmi, 0.01)
        assertEquals(0.0, summary.totalInterest, 0.01)
        assertEquals(12, summary.schedule.size)
        assertEquals(0.0, summary.schedule.last().closingBalance, 0.01)
    }

    @Test
    fun standardReducingBalanceLoanMatchesKnownEmi() {
        // ₹10,00,000 at 12% p.a. for 12 months => EMI ≈ ₹88,848.79
        val summary = LoanEmiCalc.calculate(principal = 1_000_000.0, annualInterestRatePct = 12.0, tenureMonths = 12)
        assertEquals(88_848.79, summary.monthlyEmi, 0.5)
        assertTrue(summary.totalInterest > 66_000.0 && summary.totalInterest < 67_000.0)
        assertEquals(0.0, summary.schedule.last().closingBalance, 0.01)
    }

    @Test
    fun invalidInputsReturnEmptySchedule() {
        val summary = LoanEmiCalc.calculate(0.0, 10.0, 12)
        assertEquals(0.0, summary.monthlyEmi, 0.01)
        assertTrue(summary.schedule.isEmpty())
    }
}
