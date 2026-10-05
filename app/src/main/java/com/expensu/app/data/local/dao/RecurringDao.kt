package com.expensu.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.expensu.app.data.local.entity.RecurringEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurrings WHERE isActive = 1 ORDER BY startDate DESC")
    fun observeActive(): Flow<List<RecurringEntity>>

    @Query("SELECT * FROM recurrings ORDER BY startDate DESC")
    fun observeAll(): Flow<List<RecurringEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RecurringEntity): Long

    @Update
    suspend fun update(item: RecurringEntity)

    @Delete
    suspend fun delete(item: RecurringEntity)

    /** One-shot active list for RecurringWorker (Flow cannot be collected headlessly there). */
    @Query("SELECT * FROM recurrings WHERE isActive = 1")
    suspend fun getActiveOnce(): List<RecurringEntity>
}
