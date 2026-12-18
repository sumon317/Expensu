package com.expensu.app.util

import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.TransactionEntity

/**
 * Derives account balances from the opening balance plus every linked
 * income/expense transaction. Pure so it is trivially unit-testable.
 */
object AccountBalanceCalc {

    fun balance(account: AccountEntity, transactions: List<TransactionEntity>): Double {
        var total = account.openingBalance
        transactions.forEach { tx ->
            if (tx.accountId == account.id) {
                total += if (tx.type == "income") tx.amount else -tx.amount
            }
        }
        return total
    }

    fun balances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): Map<Long, Double> {
        val byAccount = transactions.filter { it.accountId != null }.groupBy { it.accountId }
        return accounts.associate { account ->
            val txs = byAccount[account.id].orEmpty()
            account.id to balance(account, txs)
        }
    }
}
