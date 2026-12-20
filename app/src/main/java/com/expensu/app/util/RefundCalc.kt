package com.expensu.app.util

import com.expensu.app.data.local.entity.TransactionEntity

data class RefundSummary(
    val totalRefundableSpend: Double,
    val totalRefunded: Double,
    val pendingRefund: Double,
    val pendingCount: Int,
    val settledCount: Int
)

/**
 * Pure Fold-style Refund Center calculator.
 * Matches reimbursements against refundable expenses so net spend is accurate.
 */
object RefundCalc {

    fun pendingFor(tx: TransactionEntity): Double =
        if (!tx.isRefundable) 0.0 else (tx.amount - tx.refundedAmount).coerceAtLeast(0.0)

    fun netSpend(tx: TransactionEntity): Double =
        if (tx.type != "expense") 0.0 else (tx.amount - tx.refundedAmount).coerceAtLeast(0.0)

    fun summarize(transactions: List<TransactionEntity>): RefundSummary {
        val refundables = transactions.filter { it.isRefundable && it.type == "expense" }
        val totalSpend = refundables.sumOf { it.amount }
        val totalRefunded = refundables.sumOf { it.refundedAmount.coerceAtMost(it.amount) }
        val pending = (totalSpend - totalRefunded).coerceAtLeast(0.0)
        val pendingCount = refundables.count { pendingFor(it) > 0.01 }
        val settledCount = refundables.size - pendingCount
        return RefundSummary(
            totalRefundableSpend = totalSpend,
            totalRefunded = totalRefunded,
            pendingRefund = pending,
            pendingCount = pendingCount,
            settledCount = settledCount
        )
    }
}
