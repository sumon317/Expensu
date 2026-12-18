package com.expensu.app.util

import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountBalanceCalcTest {

    private val bank = AccountEntity(id = 1, name = "Bank", type = "Bank", openingBalance = 1000.0)
    private val cash = AccountEntity(id = 2, name = "Cash", type = "Cash", openingBalance = 200.0)

    @Test
    fun `balance adds income and subtracts expenses for the matching account`() {
        val txs = listOf(
            TransactionEntity(id = 1, type = "income", amount = 500.0, date = 0, accountId = 1),
            TransactionEntity(id = 2, type = "expense", amount = 120.0, date = 0, accountId = 1),
            TransactionEntity(id = 3, type = "expense", amount = 50.0, date = 0, accountId = 2),
            TransactionEntity(id = 4, type = "expense", amount = 999.0, date = 0, accountId = null)
        )

        assertEquals(1380.0, AccountBalanceCalc.balance(bank, txs), 1e-6)
        assertEquals(150.0, AccountBalanceCalc.balance(cash, txs), 1e-6)
    }

    @Test
    fun `balances map covers every account and ignores unlinked transactions`() {
        val txs = listOf(
            TransactionEntity(id = 1, type = "income", amount = 100.0, date = 0, accountId = 1)
        )

        val result = AccountBalanceCalc.balances(listOf(bank, cash), txs)

        assertEquals(1100.0, result.getValue(1L), 1e-6)
        assertEquals(200.0, result.getValue(2L), 1e-6)
    }

    @Test
    fun `unlinked transactions leave opening balances untouched`() {
        val txs = listOf(
            TransactionEntity(id = 1, type = "expense", amount = 300.0, date = 0)
        )

        assertEquals(1000.0, AccountBalanceCalc.balance(bank, txs), 1e-6)
        assertEquals(200.0, AccountBalanceCalc.balance(cash, txs), 1e-6)
    }
}
