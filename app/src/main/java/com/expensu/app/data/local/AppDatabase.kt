package com.expensu.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.expensu.app.data.local.dao.AccountDao
import com.expensu.app.data.local.dao.BudgetPeriodDao
import com.expensu.app.data.local.dao.RecurringBillDao
import com.expensu.app.data.local.dao.SplitGroupDao
import com.expensu.app.data.local.dao.TransactionDao
import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.BudgetPeriodEntity
import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupExpenseSplitEntity
import com.expensu.app.data.local.entity.GroupMemberEntity
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import com.expensu.app.data.local.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        BudgetPeriodEntity::class,
        RecurringBillEntity::class,
        SplitGroupEntity::class,
        GroupMemberEntity::class,
        GroupExpenseEntity::class,
        GroupExpenseSplitEntity::class,
        AccountEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetPeriodDao(): BudgetPeriodDao
    abstract fun recurringBillDao(): RecurringBillDao
    abstract fun splitGroupDao(): SplitGroupDao
    abstract fun accountDao(): AccountDao
}
