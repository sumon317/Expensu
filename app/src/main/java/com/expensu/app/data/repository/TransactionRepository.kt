package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.TransactionDao
import com.expensu.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Thin repository over TransactionDao. */
@Singleton
class TransactionRepository @Inject constructor(
    private val dao: TransactionDao
) {
    fun observeAll(): Flow<List<TransactionEntity>> = dao.observeAll()

    fun observeByMonth(start: Long, endExclusive: Long): Flow<List<TransactionEntity>> =
        dao.observeByMonth(start, endExclusive)

    suspend fun getById(id: Long): TransactionEntity? = dao.getById(id)

    suspend fun insert(tx: TransactionEntity): Long = dao.upsert(tx)

    suspend fun upsert(tx: TransactionEntity): Long = dao.upsert(tx)

    suspend fun update(tx: TransactionEntity) = dao.update(tx)

    suspend fun delete(tx: TransactionEntity) = dao.delete(tx)

    suspend fun deleteById(id: Long) = dao.deleteById(id)
}
