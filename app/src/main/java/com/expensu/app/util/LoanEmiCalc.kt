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
        val monthlyRate = (annualInterestRatePct.coerceAtLeast(0.0) / 12.0) / 100.0
        val emi = if (monthlyRate == 0.0) {
            principal / tenureMonths
        } else {
            val factor = (1.0 + monthlyRate).pow(tenureMonths)
            principal * monthlyRate * factor / (factor - 1.0)
        }

        val schedule = ArrayList<EmiInstallment>(tenureMonths)
        var balance = principal
        var totalPaid = 0.0
        var totalInterest = 0.0

        for (m in 1..tenureMonths) {
            val interest = balance * monthlyRate
            val rawPrincipal = if (m == tenureMonths) balance else (emi - interest).coerceAtLeast(0.0)
            val actualEmi = if (m == tenureMonths) balance + interest else emi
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
