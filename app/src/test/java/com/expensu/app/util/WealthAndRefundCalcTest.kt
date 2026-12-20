package com.expensu.app.util

import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.DebtLoanEntity
import com.expensu.app.data.local.entity.InvestmentEntity
import com.expensu.app.data.local.entity.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class WealthAndRefundCalcTest {

    @Test
    fun accountBalanceCalcHandlesInterAccountTransfers() {
        val bank = AccountEntity(id = 1L, name = "HDFC", type = "Bank", openingBalance = 10_000.0)
        val wallet = AccountEntity(id = 2L, name = "Cash", type = "Cash", openingBalance = 500.0)
        val txs = listOf(
            TransactionEntity(type = "transfer", amount = 2_000.0, date = 1L, accountId = 1L, toAccountId = 2L),
            TransactionEntity(type = "expense", amount = 300.0, date = 2L, accountId = 2L)
        )
        val balances = AccountBalanceCalc.balances(listOf(bank, wallet), txs)
        assertEquals(8_000.0, balances[1L]!!, 0.01)
        assertEquals(2_200.0, balances[2L]!!, 0.01)
    }

    @Test
    fun netWorthCombinesLiquidInvestmentsLentMinusLiabilities() {
        val accounts = listOf(
            AccountEntity(id = 1L, name = "Bank", type = "Bank", openingBalance = 50_000.0),
            AccountEntity(id = 2L, name = "Card", type = "Card", openingBalance = 0.0)
        )
        val txs = listOf(
            TransactionEntity(type = "expense", amount = 5_000.0, date = 1L, accountId = 2L) // card due = 5000
        )
        val investments = listOf(
            InvestmentEntity(name = "Nifty 50", assetType = "Mutual Fund", investedAmount = 100_000.0, currentValue = 120_000.0)
        )
        val loans = listOf(
            DebtLoanEntity(title = "Bike Loan", kind = DebtLoanEntity.KIND_BANK_LOAN, principalAmount = 40_000.0, paidAmount = 10_000.0),
            DebtLoanEntity(title = "Friend", kind = DebtLoanEntity.KIND_LENT, principalAmount = 5_000.0, paidAmount = 1_000.0)
        )
        val nw = NetWorthCalc.compute(accounts, txs, investments, loans)
        assertEquals(50_000.0, nw.liquidCashAndBank, 0.01)
        assertEquals(120_000.0, nw.investmentsValue, 0.01)
        assertEquals(4_000.0, nw.lentReceivables, 0.01)
        assertEquals(174_000.0, nw.totalAssets, 0.01)
        assertEquals(35_000.0, nw.totalLiabilities, 0.01) // 30k loan + 5k card
        assertEquals(139_000.0, nw.netWorth, 0.01)
    }

    @Test
    fun portfolioCalcComputesReturnAndAllocation() {
        val items = listOf(
            InvestmentEntity(name = "MF A", assetType = "Mutual Fund", investedAmount = 50_000.0, currentValue = 60_000.0),
            InvestmentEntity(name = "SBI FD", assetType = "FD", investedAmount = 40_000.0, currentValue = 40_000.0)
        )
        val summary = PortfolioCalc.summarize(items)
        assertEquals(90_000.0, summary.totalInvested, 0.01)
        assertEquals(100_000.0, summary.totalCurrentValue, 0.01)
        assertEquals(10_000.0, summary.totalProfitLoss, 0.01)
        assertEquals(60.0, summary.allocations.first().sharePct, 0.01)
    }

    @Test
    fun refundCalcTracksPendingAndNetSpend() {
        val txs = listOf(
            TransactionEntity(type = "expense", amount = 2_000.0, date = 1L, isRefundable = true, refundedAmount = 800.0),
            TransactionEntity(type = "expense", amount = 500.0, date = 2L, isRefundable = true, refundedAmount = 500.0)
        )
        val summary = RefundCalc.summarize(txs)
        assertEquals(2_500.0, summary.totalRefundableSpend, 0.01)
        assertEquals(1_300.0, summary.totalRefunded, 0.01)
        assertEquals(1_200.0, summary.pendingRefund, 0.01)
        assertEquals(1, summary.pendingCount)
        assertEquals(1, summary.settledCount)
        assertEquals(1_200.0, RefundCalc.netSpend(txs[0]), 0.01)
    }
}
