package com.expensu.app.util

import kotlin.math.pow
import kotlin.math.roundToLong

data class EmiInstallment(
    val month: Int,
    val emi: Double,
    val principalPaid: Double,
    val interestPaid: Double,
    val closingBalance: Double
)

data class LoanSummary(
    val monthlyEmi: Double,
    val totalPayable: Double,
    val totalInterest: Double,
    val schedule: List<EmiInstallment>
)

/**
 * Pure reducing-balance EMI & amortization schedule calculator for bank loans.
 */
object LoanEmiCalc {

    fun calculate(
        principal: Double,
        annualInterestRatePct: Double,
        tenureMonths: Int
    ): LoanSummary {
        if (principal <= 0.0 || tenureMonths <= 0) {
            return LoanSummary(0.0, 0.0, 0.0, emptyList())
        }
        // Clamp: an unbounded tenure preallocates the schedule and makes the compounding factor overflow.
        val tenure = tenureMonths.coerceIn(1, 600)
        val monthlyRate = (annualInterestRatePct.coerceAtLeast(0.0) / 12.0) / 100.0
        val rawEmi = if (monthlyRate == 0.0) {
            principal / tenure
        } else {
            val factor = (1.0 + monthlyRate).pow(tenure)
            principal * monthlyRate * factor / (factor - 1.0)
        }
        val emi = if (rawEmi.isFinite() && rawEmi > 0.0) rawEmi else principal / tenure

        val schedule = ArrayList<EmiInstallment>(tenure)
        var balance = principal
        var totalPaid = 0.0
        var totalInterest = 0.0

        for (m in 1..tenure) {
            val interest = balance * monthlyRate
            val rawPrincipal = if (m == tenure) balance else (emi - interest).coerceAtLeast(0.0)
            val actualEmi = if (m == tenure) balance + interest else emi
            balance = (balance - rawPrincipal).coerceAtLeast(0.0)
            totalPaid += actualEmi
            totalInterest += interest
            schedule += EmiInstallment(
                month = m,
                emi = round2(actualEmi),
                principalPaid = round2(rawPrincipal),
                interestPaid = round2(interest),
                closingBalance = round2(balance)
            )
        }

        return LoanSummary(
            monthlyEmi = round2(emi),
            totalPayable = round2(totalPaid),
            totalInterest = round2(totalInterest),
            schedule = schedule
        )
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
