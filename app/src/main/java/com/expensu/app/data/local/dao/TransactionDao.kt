package com.expensu.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.expensu.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE date >= :start AND date < :end ORDER BY date DESC, id DESC")
    fun observeBetween(start: Long, end: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE isRefundable = 1 ORDER BY date DESC, id DESC")
    fun observeRefundable(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    suspend fun getAllOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE linkedGroupExpenseId = :groupExpenseId LIMIT 1")
    suspend fun getByLinkedGroupExpenseId(groupExpenseId: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tx: TransactionEntity): Long

    @Update
    suspend fun update(tx: TransactionEntity)

    @Delete
    suspend fun delete(tx: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions WHERE linkedGroupExpenseId = :groupExpenseId")
    suspend fun deleteByLinkedGroupExpenseId(groupExpenseId: Long)

    @Query("DELETE FROM transactions WHERE recurringId = :recurringId")
    suspend fun deleteByRecurringId(recurringId: Long)

    @Query("UPDATE transactions SET accountId = NULL WHERE accountId = :accountId")
    suspend fun clearAccountLink(accountId: Long)

    @Query("UPDATE transactions SET toAccountId = NULL WHERE toAccountId = :accountId")
    suspend fun clearToAccountLink(accountId: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    /** Applies a refund as one atomic unit: update the original and insert the refund row. */
    @Transaction
    suspend fun applyRefund(original: TransactionEntity, refund: TransactionEntity) {
        update(original)
        upsert(refund)
    }
}
