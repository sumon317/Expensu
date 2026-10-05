package com.expensu.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.expensu.app.data.local.dao.BudgetDao
import com.expensu.app.data.local.dao.CategoryDao
import com.expensu.app.data.local.dao.DebtDao
import com.expensu.app.data.local.dao.DebtPaymentDao
import com.expensu.app.data.local.dao.RecurringDao
import com.expensu.app.data.local.dao.TransactionDao
import com.expensu.app.data.local.entity.BudgetEntity
import com.expensu.app.data.local.entity.CategoryEntity
import com.expensu.app.data.local.entity.DebtEntity
import com.expensu.app.data.local.entity.DebtPaymentEntity
import com.expensu.app.data.local.entity.RecurringEntity
import com.expensu.app.data.local.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        RecurringEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun recurringDao(): RecurringDao
    abstract fun debtDao(): DebtDao
    abstract fun debtPaymentDao(): DebtPaymentDao
}
