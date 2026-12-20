package com.expensu.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.expensu.app.data.local.dao.AccountDao
import com.expensu.app.data.local.dao.BudgetPeriodDao
import com.expensu.app.data.local.dao.CategoryBudgetDao
import com.expensu.app.data.local.dao.DebtLoanDao
import com.expensu.app.data.local.dao.InsurancePolicyDao
import com.expensu.app.data.local.dao.InvestmentDao
import com.expensu.app.data.local.dao.ProfileDao
import com.expensu.app.data.local.dao.RecurringBillDao
import com.expensu.app.data.local.dao.SavingsGoalDao
import com.expensu.app.data.local.dao.SplitGroupDao
import com.expensu.app.data.local.dao.TransactionDao
import com.expensu.app.data.local.dao.TransactionTemplateDao
import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.BudgetPeriodEntity
import com.expensu.app.data.local.entity.CategoryBudgetEntity
import com.expensu.app.data.local.entity.DebtLoanEntity
import com.expensu.app.data.local.entity.DebtPaymentEntity
import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupExpenseSplitEntity
import com.expensu.app.data.local.entity.GroupMemberEntity
import com.expensu.app.data.local.entity.InsurancePolicyEntity
import com.expensu.app.data.local.entity.InvestmentEntity
import com.expensu.app.data.local.entity.ProfileEntity
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.local.entity.SavingsGoalEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.local.entity.TransactionTemplateEntity

@Database(
    entities = [
        TransactionEntity::class,
        BudgetPeriodEntity::class,
        RecurringBillEntity::class,
        SplitGroupEntity::class,
        GroupMemberEntity::class,
        GroupExpenseEntity::class,
        GroupExpenseSplitEntity::class,
        AccountEntity::class,
        ProfileEntity::class,
        CategoryBudgetEntity::class,
        SavingsGoalEntity::class,
        DebtLoanEntity::class,
        DebtPaymentEntity::class,
        TransactionTemplateEntity::class,
        InvestmentEntity::class,
        InsurancePolicyEntity::class
    ],
    version = 8,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetPeriodDao(): BudgetPeriodDao
    abstract fun recurringBillDao(): RecurringBillDao
    abstract fun splitGroupDao(): SplitGroupDao
    abstract fun accountDao(): AccountDao
    abstract fun profileDao(): ProfileDao
    abstract fun categoryBudgetDao(): CategoryBudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun debtLoanDao(): DebtLoanDao
    abstract fun transactionTemplateDao(): TransactionTemplateDao
    abstract fun investmentDao(): InvestmentDao
    abstract fun insurancePolicyDao(): InsurancePolicyDao
}
