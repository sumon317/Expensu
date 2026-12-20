package com.expensu.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.expensu.app.data.local.entity.InsurancePolicyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InsurancePolicyDao {
    @Query("SELECT * FROM insurance_policies ORDER BY isActive DESC, renewalDate ASC")
    fun observeAll(): Flow<List<InsurancePolicyEntity>>

    @Query("SELECT * FROM insurance_policies ORDER BY renewalDate ASC")
    suspend fun getAllOnce(): List<InsurancePolicyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(policy: InsurancePolicyEntity): Long

    @Query("DELETE FROM insurance_policies WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM insurance_policies")
    suspend fun deleteAll()
}
