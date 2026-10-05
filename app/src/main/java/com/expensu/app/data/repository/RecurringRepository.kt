package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.RecurringDao
import com.expensu.app.data.local.entity.RecurringEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Repository over RecurringDao (recurring transaction templates). */
@Singleton
class RecurringRepository @Inject constructor(
    private val dao: RecurringDao
) {
    fun observeAll(): Flow<List<RecurringEntity>> = dao.observeAll()

    fun observeActive(): Flow<List<RecurringEntity>> = dao.observeActive()

    suspend fun upsert(item: RecurringEntity): Long = dao.upsert(item)

    suspend fun update(item: RecurringEntity) = dao.update(item)

    suspend fun delete(item: RecurringEntity) = dao.delete(item)
}
