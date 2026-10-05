package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.BudgetDao
import com.expensu.app.data.local.dao.TransactionDao
import com.expensu.app.data.local.entity.BudgetEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Repository over BudgetDao + spent sums from TransactionDao. */
@Singleton
class BudgetRepository @Inject constructor(
    private val dao: BudgetDao,
    private val txDao: TransactionDao
) {
    fun observeAll(): Flow<List<BudgetEntity>> = dao.observeAll()

    fun observeForMonth(month: String): Flow<List<BudgetEntity>> = dao.observeForMonth(month)

    suspend fun upsert(budget: BudgetEntity): Long = dao.upsert(budget)

    suspend fun update(budget: BudgetEntity) = dao.update(budget)

    suspend fun delete(budget: BudgetEntity) = dao.delete(budget)

    /** Total expense spent in [from, to) epoch millis. */
    suspend fun totalSpent(from: Long, to: Long): Double =
        txDao.sumByTypeInRange("expense", from, to)

    /** Expense spent for a category in [from, to) epoch millis. */
    suspend fun spentForCategory(categoryId: Long, from: Long, to: Long): Double =
        txDao.sumByCategoryInRange("expense", from, to)
            .firstOrNull { it.categoryId == categoryId }?.total ?: 0.0
}
