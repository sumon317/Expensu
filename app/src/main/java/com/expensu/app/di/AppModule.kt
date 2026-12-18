package com.expensu.app.di

import android.content.Context
import androidx.room.Room
import com.expensu.app.data.local.AppDatabase
import com.expensu.app.data.local.DbMigrations
import com.expensu.app.data.local.dao.AccountDao
import com.expensu.app.data.local.dao.BudgetPeriodDao
import com.expensu.app.data.local.dao.RecurringBillDao
import com.expensu.app.data.local.dao.SplitGroupDao
import com.expensu.app.data.local.dao.TransactionDao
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
            .addMigrations(DbMigrations.MIGRATION_4_5)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()
    }

    @Provides fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()
    @Provides fun provideBudgetPeriodDao(db: AppDatabase): BudgetPeriodDao = db.budgetPeriodDao()
    @Provides fun provideRecurringBillDao(db: AppDatabase): RecurringBillDao = db.recurringBillDao()
    @Provides fun provideSplitGroupDao(db: AppDatabase): SplitGroupDao = db.splitGroupDao()
    @Provides fun provideAccountDao(db: AppDatabase): AccountDao = db.accountDao()
}
