package com.expensu.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class BudgetPeriodCalcTest {

    private val zone = ZoneId.systemDefault()

    private fun millis(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun `anchored monthly recurrence keeps day 31 across short months`() {
        val jan31 = millis(LocalDate.of(2026, 1, 31))
        val feb28 = BudgetPeriodCalc.nextDueFrom(jan31, jan31, BudgetPeriodCalc.FREQ_MONTHLY, zone)
        assertEquals(LocalDate.of(2026, 2, 28), Instant.ofEpochMilli(feb28).atZone(zone).toLocalDate())

        val mar31 = BudgetPeriodCalc.nextDueFrom(jan31, feb28, BudgetPeriodCalc.FREQ_MONTHLY, zone)
        assertEquals(LocalDate.of(2026, 3, 31), Instant.ofEpochMilli(mar31).atZone(zone).toLocalDate())
    }

    @Test
    fun `computes daily safe to spend and pace health accurately`() {
        val start = millis(LocalDate.of(2026, 12, 1))
        val end = millis(LocalDate.of(2026, 12, 11)) // 10 days total
        val now = millis(LocalDate.of(2026, 12, 6))   // 5 days remaining (6,7,8,9,10)

        val summary = BudgetPeriodCalc.summarizePeriod(
            budgetAmount = 1000.0,
            startMillis = start,
            endMillis = end,
            spentInPeriod = 250.0,
            incomeInPeriod = 0.0,
            spentToday = 50.0,
            nowMillis = now,
            zone = zone
        )

        assertEquals(750.0, summary.remainingBudget, 1e-6)
        assertEquals(150.0, summary.dailySafeToSpend, 1e-6)
        assertEquals(BudgetPeriodCalc.PaceHealth.THRIVING, summary.paceHealth)
        assertTrue(summary.projectedRunOutDays!! > 0)
    }
}
