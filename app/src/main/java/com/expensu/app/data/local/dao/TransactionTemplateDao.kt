package com.expensu.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.expensu.app.data.local.entity.TransactionTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionTemplateDao {
    @Query("SELECT * FROM transaction_templates ORDER BY name ASC")
    fun observeAll(): Flow<List<TransactionTemplateEntity>>

    @Query("SELECT * FROM transaction_templates ORDER BY name ASC")
    suspend fun getAllOnce(): List<TransactionTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(template: TransactionTemplateEntity): Long

    @Query("DELETE FROM transaction_templates WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transaction_templates")
    suspend fun deleteAll()
}
