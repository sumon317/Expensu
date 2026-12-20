package com.expensu.app.util

import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.DebtLoanEntity
import com.expensu.app.data.local.entity.InvestmentEntity
import com.expensu.app.data.local.entity.TransactionEntity

data class NetWorthSnapshot(
    val liquidCashAndBank: Double,
    val investmentsValue: Double,
    val lentReceivables: Double,
    val totalAssets: Double,
    val bankLoansRemaining: Double,
    val borrowedPayables: Double,
    val cardDues: Double,
    val totalLiabilities: Double,
    val netWorth: Double
)

/**
 * Pure Fold-style Net Worth calculator:
 * Assets (Bank/Cash/Wallet accounts + Investments/Custom assets + Lent receivables)
 * minus Liabilities (Bank Loans + Borrowed money + negative Credit Card balances).
 */
object NetWorthCalc {

    fun compute(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        investments: List<InvestmentEntity>,
        loans: List<DebtLoanEntity>
    ): NetWorthSnapshot {
        val activeAccounts = accounts.filter { !it.isArchived }
        val balances = AccountBalanceCalc.balances(activeAccounts, transactions)

        var liquid = 0.0
        var cardDues = 0.0
        activeAccounts.forEach { acc ->
            val bal = balances[acc.id] ?: 0.0
            if (acc.type.equals("Card", ignoreCase = true) && bal < 0.0) {
                cardDues += -bal
            } else {
                liquid += bal
            }
        }

        val invTotal = investments.sumOf { it.currentValue.coerceAtLeast(0.0) }
        val openLoans = loans.filter { !it.isClosed }
        val lent = openLoans.filter { it.kind == DebtLoanEntity.KIND_LENT }.sumOf { it.remainingAmount }
        val bankLoans = openLoans.filter { it.kind == DebtLoanEntity.KIND_BANK_LOAN }.sumOf { it.remainingAmount }
        val borrowed = openLoans.filter { it.kind == DebtLoanEntity.KIND_BORROWED }.sumOf { it.remainingAmount }

        val totalAssets = liquid + invTotal + lent
        val totalLiabilities = bankLoans + borrowed + cardDues

        return NetWorthSnapshot(
            liquidCashAndBank = liquid,
            investmentsValue = invTotal,
            lentReceivables = lent,
            totalAssets = totalAssets,
            bankLoansRemaining = bankLoans,
            borrowedPayables = borrowed,
            cardDues = cardDues,
            totalLiabilities = totalLiabilities,
            netWorth = totalAssets - totalLiabilities
        )
    }
}
