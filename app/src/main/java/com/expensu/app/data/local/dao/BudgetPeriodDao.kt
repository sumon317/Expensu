package com.expensu.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.expensu.app.data.local.entity.BudgetPeriodEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetPeriodDao {
    @Query("SELECT * FROM budget_periods WHERE isActive = 1 ORDER BY startDate DESC LIMIT 1")
    fun observeActive(): Flow<BudgetPeriodEntity?>

    @Query("SELECT * FROM budget_periods ORDER BY startDate DESC")
    fun observeAll(): Flow<List<BudgetPeriodEntity>>

    @Query("SELECT * FROM budget_periods WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveOnce(): BudgetPeriodEntity?

    @Query("SELECT * FROM budget_periods ORDER BY startDate DESC")
    suspend fun getAllOnce(): List<BudgetPeriodEntity>

    @Query("UPDATE budget_periods SET isActive = 0 WHERE isActive = 1")
    suspend fun deactivateAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(period: BudgetPeriodEntity): Long

    @Update
    suspend fun update(period: BudgetPeriodEntity)

    @Query("DELETE FROM budget_periods")
    suspend fun deleteAll()

    @Query("DELETE FROM budget_periods WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE budget_periods SET isActive = 1 WHERE id = (SELECT id FROM budget_periods ORDER BY startDate DESC LIMIT 1)")
    suspend fun reactivateLatest()
}
