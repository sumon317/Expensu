package com.expensu.app.util

/**
 * Offline "briefs" engine: turns already-computed period metrics into short,
 * actionable insights without any network or model dependency.
 */
data class InsightBrief(
    val title: String,
    val message: String,
    val tone: Tone
) {
    enum class Tone { GOOD, WARN, NEUTRAL }
}

object InsightEngine {

    fun build(
        totalSpent: Double,
        prevSpent: Double,
        totalIncome: Double,
        totalBudget: Double,
        dailyAverage: Double,
        dailySafeToSpend: Double,
        topCategory: Pair<String, Double>?,
        expenseCount: Int,
        currencyCode: String
    ): List<InsightBrief> {
        val briefs = mutableListOf<InsightBrief>()

        if (expenseCount == 0) {
            return listOf(
                InsightBrief(
                    title = "Fresh period",
                    message = "No expenses logged yet. Your budget is untouched.",
                    tone = InsightBrief.Tone.NEUTRAL
                )
            )
        }

        // 1. Period-over-period trend
        if (prevSpent > 0.0) {
            val delta = ((totalSpent - prevSpent) / prevSpent) * 100.0
            if (kotlin.math.abs(delta) >= 5.0) {
                val up = delta > 0
                briefs += InsightBrief(
                    title = if (up) "Spending up" else "Spending down",
                    message = "${kotlin.math.abs(delta).roundToInt()}% ${if (up) "more" else "less"} than last period " +
                        "(${CurrencyFormatter.format(prevSpent, currencyCode)} → ${CurrencyFormatter.format(totalSpent, currencyCode)}).",
                    tone = if (up) InsightBrief.Tone.WARN else InsightBrief.Tone.GOOD
                )
            }
        }

        // 2. Savings rate
        if (totalIncome > 0.0) {
            val kept = totalIncome - totalSpent
            val rate = (kept / totalIncome) * 100.0
            briefs += when {
                kept < 0 -> InsightBrief(
                    title = "Overspending",
                    message = "You spent ${CurrencyFormatter.format(-kept, currencyCode)} more than you earned this period.",
                    tone = InsightBrief.Tone.WARN
                )
                rate >= 20 -> InsightBrief(
                    title = "Savings rate ${rate.roundToInt()}%",
                    message = "You kept ${CurrencyFormatter.format(kept, currencyCode)} of ${CurrencyFormatter.format(totalIncome, currencyCode)} income.",
                    tone = InsightBrief.Tone.GOOD
                )
                else -> InsightBrief(
                    title = "Thin margin",
                    message = "Only ${rate.roundToInt()}% of income kept. Aim for 20% to build a cushion.",
                    tone = InsightBrief.Tone.NEUTRAL
                )
            }
        }

        // 3. Category concentration
        if (topCategory != null && totalSpent > 0.0) {
            val (name, amount) = topCategory
            val share = (amount / totalSpent) * 100.0
            if (share >= 25.0) {
                briefs += InsightBrief(
                    title = "$name is ${share.roundToInt()}% of spend",
                    message = "Trimming it 15% would save ${CurrencyFormatter.format(amount * 0.15, currencyCode)} this period.",
                    tone = InsightBrief.Tone.NEUTRAL
                )
            }
        }

        // 4. Pace vs safe daily limit
        if (dailySafeToSpend > 0.0) {
            val over = dailyAverage > dailySafeToSpend
            briefs += InsightBrief(
                title = if (over) "Over daily pace" else "On pace",
                message = "Averaging ${CurrencyFormatter.format(dailyAverage, currencyCode)}/day vs " +
                    "${CurrencyFormatter.format(dailySafeToSpend, currencyCode)} safe.",
                tone = if (over) InsightBrief.Tone.WARN else InsightBrief.Tone.GOOD
            )
        }

        // 5. Budget headroom
        if (totalBudget > 0.0) {
            val left = totalBudget - totalSpent
            briefs += if (left >= 0) {
                InsightBrief(
                    title = "Budget headroom",
                    message = "${CurrencyFormatter.format(left, currencyCode)} left of ${CurrencyFormatter.format(totalBudget, currencyCode)}.",
                    tone = InsightBrief.Tone.GOOD
                )
            } else {
                InsightBrief(
                    title = "Over budget",
                    message = "${CurrencyFormatter.format(-left, currencyCode)} past your ${CurrencyFormatter.format(totalBudget, currencyCode)} limit.",
                    tone = InsightBrief.Tone.WARN
                )
            }
        }

        return briefs.take(5)
    }

    private fun Double.roundToInt(): Int = kotlin.math.round(this).toInt()
}
