package com.expensu.app.util

import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.TransactionEntity

/**
 * Derives account balances from the opening balance plus every linked
 * income, expense, and inter-account transfer transaction.
 * Pure so it is trivially unit-testable.
 */
object AccountBalanceCalc {

    fun balance(account: AccountEntity, transactions: List<TransactionEntity>): Double {
        var total = account.openingBalance
        transactions.forEach { tx ->
            when (tx.type) {
                "income" -> if (tx.accountId == account.id) total += tx.amount
                "transfer" -> {
                    if (tx.accountId == account.id) total -= tx.amount
                    if (tx.toAccountId == account.id) total += tx.amount
                }
                else -> if (tx.accountId == account.id) total -= tx.amount
            }
        }
        return total
    }

    fun balances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): Map<Long, Double> {
        val deltas = HashMap<Long, Double>(accounts.size)
        transactions.forEach { tx ->
            when (tx.type) {
                "income" -> tx.accountId?.let { id ->
                    deltas[id] = (deltas[id] ?: 0.0) + tx.amount
                }
                "transfer" -> {
                    tx.accountId?.let { fromId ->
                        deltas[fromId] = (deltas[fromId] ?: 0.0) - tx.amount
                    }
                    tx.toAccountId?.let { toId ->
                        deltas[toId] = (deltas[toId] ?: 0.0) + tx.amount
                    }
                }
                else -> tx.accountId?.let { id ->
                    deltas[id] = (deltas[id] ?: 0.0) - tx.amount
                }
            }
        }
        return accounts.associate { account ->
            account.id to (account.openingBalance + (deltas[account.id] ?: 0.0))
        }
    }
}
