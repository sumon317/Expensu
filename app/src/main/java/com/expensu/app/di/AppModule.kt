package com.expensu.app.di

import android.content.Context
import androidx.room.Room
import com.expensu.app.data.local.AppDatabase
import com.expensu.app.data.local.DbMigrations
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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "expensu.db")
            .addMigrations(*DbMigrations.ALL)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()
    }

    @Provides fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()
    @Provides fun provideBudgetPeriodDao(db: AppDatabase): BudgetPeriodDao = db.budgetPeriodDao()
    @Provides fun provideRecurringBillDao(db: AppDatabase): RecurringBillDao = db.recurringBillDao()
    @Provides fun provideSplitGroupDao(db: AppDatabase): SplitGroupDao = db.splitGroupDao()
    @Provides fun provideAccountDao(db: AppDatabase): AccountDao = db.accountDao()
    @Provides fun provideProfileDao(db: AppDatabase): ProfileDao = db.profileDao()
    @Provides fun provideCategoryBudgetDao(db: AppDatabase): CategoryBudgetDao = db.categoryBudgetDao()
    @Provides fun provideSavingsGoalDao(db: AppDatabase): SavingsGoalDao = db.savingsGoalDao()
    @Provides fun provideDebtLoanDao(db: AppDatabase): DebtLoanDao = db.debtLoanDao()
    @Provides fun provideTransactionTemplateDao(db: AppDatabase): TransactionTemplateDao = db.transactionTemplateDao()
    @Provides fun provideInvestmentDao(db: AppDatabase): InvestmentDao = db.investmentDao()
    @Provides fun provideInsurancePolicyDao(db: AppDatabase): InsurancePolicyDao = db.insurancePolicyDao()
}
