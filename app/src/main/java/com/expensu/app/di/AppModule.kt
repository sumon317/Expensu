package com.expensu.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.expensu.app.data.local.AppDatabase
import com.expensu.app.data.local.dao.BudgetDao
import com.expensu.app.data.local.dao.CategoryDao
import com.expensu.app.data.local.dao.DebtDao
import com.expensu.app.data.local.dao.DebtPaymentDao
import com.expensu.app.data.local.dao.RecurringDao
import com.expensu.app.data.local.dao.TransactionDao
import com.expensu.app.data.local.seed.DefaultCategories
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        var dbRef: AppDatabase? = null
        val callback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // First-run seed off the main thread. Falls back to
                // CategoryRepository.ensureSeeded() if this races.
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    val dao = dbRef?.categoryDao() ?: return@launch
                    try {
                        if (dao.count() == 0) dao.insertAll(DefaultCategories.ALL)
                    } catch (_: Exception) {
                        // Table may not be ready in exotic paths; repository backstop covers it.
                    }
                }
            }
        }
        val db = Room.databaseBuilder(context, AppDatabase::class.java, "expensu.db")
            .addCallback(callback)
            .fallbackToDestructiveMigration()
            .build()
        dbRef = db
        return db
    }

    @Provides fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()
    @Provides fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()
    @Provides fun provideBudgetDao(db: AppDatabase): BudgetDao = db.budgetDao()
    @Provides fun provideRecurringDao(db: AppDatabase): RecurringDao = db.recurringDao()
    @Provides fun provideDebtDao(db: AppDatabase): DebtDao = db.debtDao()
    @Provides fun provideDebtPaymentDao(db: AppDatabase): DebtPaymentDao = db.debtPaymentDao()
}
