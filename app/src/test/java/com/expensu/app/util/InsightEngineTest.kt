package com.expensu.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightEngineTest {

    private fun build(
        totalSpent: Double = 10_000.0,
        prevSpent: Double = 0.0,
        totalIncome: Double = 0.0,
        totalBudget: Double = 0.0,
        dailyAverage: Double = 500.0,
        dailySafeToSpend: Double = 800.0,
        topCategory: Pair<String, Double>? = null,
        expenseCount: Int = 5
    ) = InsightEngine.build(
        totalSpent, prevSpent, totalIncome, totalBudget,
        dailyAverage, dailySafeToSpend, topCategory, expenseCount, "INR"
    )

    @Test
    fun `empty period yields a single neutral brief`() {
        val briefs = build(expenseCount = 0)
        assertEquals(1, briefs.size)
        assertEquals(InsightBrief.Tone.NEUTRAL, briefs[0].tone)
    }

    @Test
    fun `spending increase is flagged as warning`() {
        val briefs = build(totalSpent = 12_000.0, prevSpent = 10_000.0)
        val trend = briefs.first { it.title == "Spending up" }
        assertEquals(InsightBrief.Tone.WARN, trend.tone)
        assertTrue(trend.message.contains("20%"))
    }

    @Test
    fun `spending decrease is celebrated`() {
        val briefs = build(totalSpent = 8_000.0, prevSpent = 10_000.0)
        val trend = briefs.first { it.title == "Spending down" }
        assertEquals(InsightBrief.Tone.GOOD, trend.tone)
    }

    @Test
    fun `overspending income is warned`() {
        val briefs = build(totalSpent = 12_000.0, totalIncome = 10_000.0)
        val brief = briefs.first { it.title == "Overspending" }
        assertEquals(InsightBrief.Tone.WARN, brief.tone)
    }

    @Test
    fun `healthy savings rate is reported`() {
        val briefs = build(totalSpent = 4_000.0, totalIncome = 10_000.0)
        assertTrue(briefs.any { it.title.startsWith("Savings rate 60%") })
    }

    @Test
    fun `dominant category suggests a trim`() {
        val briefs = build(totalSpent = 10_000.0, topCategory = "Food" to 5_000.0)
        val brief = briefs.first { it.title.startsWith("Food is 50%") }
        assertTrue(brief.message.contains("save"))
    }

    @Test
    fun `daily pace compares average with safe limit`() {
        val over = build(dailyAverage = 900.0, dailySafeToSpend = 800.0)
        assertEquals(InsightBrief.Tone.WARN, over.first { it.title == "Over daily pace" }.tone)
        val onPace = build(dailyAverage = 300.0, dailySafeToSpend = 800.0)
        assertEquals(InsightBrief.Tone.GOOD, onPace.first { it.title == "On pace" }.tone)
    }

    @Test
    fun `budget headroom and overshoot are opposites`() {
        val under = build(totalSpent = 4_000.0, totalBudget = 10_000.0)
        assertEquals(InsightBrief.Tone.GOOD, under.first { it.title == "Budget headroom" }.tone)
        val over = build(totalSpent = 12_000.0, totalBudget = 10_000.0)
        assertEquals(InsightBrief.Tone.WARN, over.first { it.title == "Over budget" }.tone)
    }

    @Test
    fun `briefs are capped at five`() {
        val briefs = build(
            totalSpent = 12_000.0, prevSpent = 10_000.0, totalIncome = 10_000.0,
            totalBudget = 10_000.0, dailyAverage = 900.0, dailySafeToSpend = 800.0,
            topCategory = "Food" to 6_000.0
        )
        assertTrue(briefs.size <= 5)
    }
}
