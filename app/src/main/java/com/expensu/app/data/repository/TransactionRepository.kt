package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.TransactionDao
import com.expensu.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(
    private val dao: TransactionDao
) {
    fun observeAll(): Flow<List<TransactionEntity>> = dao.observeAll()

    fun observeBetween(start: Long, end: Long): Flow<List<TransactionEntity>> =
        dao.observeBetween(start, end)

    fun observeRefundable(): Flow<List<TransactionEntity>> = dao.observeRefundable()

    suspend fun getById(id: Long): TransactionEntity? = dao.getById(id)

    suspend fun insert(tx: TransactionEntity): Long = dao.upsert(tx)

    suspend fun upsert(tx: TransactionEntity): Long = dao.upsert(tx)

    suspend fun update(tx: TransactionEntity) = dao.update(tx)

    suspend fun delete(tx: TransactionEntity) = dao.delete(tx)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun deleteByRecurringId(recurringId: Long) = dao.deleteByRecurringId(recurringId)

    suspend fun clearAccountLink(accountId: Long) {
        dao.clearAccountLink(accountId)
        dao.clearToAccountLink(accountId)
    }

    suspend fun recordRefund(originalTxId: Long, refundAmount: Double, note: String = "") {
        val orig = dao.getById(originalTxId) ?: return
        if (orig.type != "expense" || orig.refundOfTransactionId != null) return
        val remaining = (orig.amount - orig.refundedAmount).coerceAtLeast(0.0)
        val effectiveAmount = refundAmount.coerceAtMost(remaining)
        if (!effectiveAmount.isFinite() || effectiveAmount <= 0.0) return
        val updatedRefunded = orig.refundedAmount + effectiveAmount
        dao.applyRefund(
            orig.copy(isRefundable = true, refundedAmount = updatedRefunded),
            TransactionEntity(
                type = "income",
                amount = effectiveAmount,
                date = System.currentTimeMillis(),
                category = orig.category,
                subCategory = "Refund",
                note = note.ifBlank { "Refund: ${orig.note.ifBlank { orig.category }}" },
                place = orig.place,
                paymentMethod = orig.paymentMethod,
                accountId = orig.accountId,
                profileId = orig.profileId,
                refundOfTransactionId = orig.id
            )
        )
    }
}
