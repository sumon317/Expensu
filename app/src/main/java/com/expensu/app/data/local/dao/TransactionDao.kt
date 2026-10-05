package com.expensu.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.expensu.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tx: TransactionEntity): Long

    @Update
    suspend fun update(tx: TransactionEntity)

    @Delete
    suspend fun delete(tx: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM transactions WHERE date >= :start AND date < :end ORDER BY date DESC")
    fun observeByMonth(start: Long, end: Long): Flow<List<TransactionEntity>>

    // ---- P3 reporting / export aggregates (additive only) ----

    @Query("SELECT * FROM transactions WHERE date >= :from AND date < :to ORDER BY date DESC")
    suspend fun getInRange(from: Long, to: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    suspend fun getAllOnce(): List<TransactionEntity>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = :type AND date >= :from AND date < :to")
    suspend fun sumByTypeInRange(type: String, from: Long, to: Long): Double

    @Query("SELECT categoryId AS categoryId, COALESCE(SUM(amount), 0) AS total FROM transactions WHERE type = 'expense' AND date >= :from AND date < :to GROUP BY categoryId")
    suspend fun sumExpenseByCategoryInRange(from: Long, to: Long): List<CategoryTotal>

    @Query("SELECT categoryId AS categoryId, COALESCE(SUM(amount), 0) AS total FROM transactions WHERE type = :type AND date >= :from AND date < :to GROUP BY categoryId")
    suspend fun sumByCategoryInRange(type: String, from: Long, to: Long): List<CategoryTotal>
}

/** Room POJO for GROUP BY categoryId totals. */
data class CategoryTotal(
    val categoryId: Long?,
    val total: Double
)
