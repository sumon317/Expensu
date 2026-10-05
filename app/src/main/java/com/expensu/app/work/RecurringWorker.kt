package com.expensu.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.expensu.app.data.local.AppDatabase
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.recurring.RecurringSchedule
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit

/** Hilt entry point so the worker reuses the singleton Room database. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface RecurringWorkerEntryPoint {
    fun database(): AppDatabase
}

/**
 * Posts due recurring templates as transactions.
 *
 * For each active template, while nextDue <= today (and within endDate when set):
 * inserts a [TransactionEntity] dated at the due date and advances. Persists the
 * newest posted date in lastRun; deactivates templates past their endDate.
 * Runs daily plus once on every app start to catch up missed days.
 */
class RecurringWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = EntryPointAccessors.fromApplication(
            applicationContext,
            RecurringWorkerEntryPoint::class.java
        ).database()
        return try {
            val recurringDao = db.recurringDao()
            val txDao = db.transactionDao()
            val todayEnd = RecurringSchedule.startOfTomorrow()
            for (item in recurringDao.getActiveOnce()) {
                if (!item.isActive || item.startDate <= 0L) continue
                var due = item.lastRun?.let { RecurringSchedule.advance(it, item.frequency) }
                    ?: item.startDate
                var lastRun = item.lastRun
                var changed = false
                while (due < todayEnd && (item.endDate == null || due <= item.endDate)) {
                    txDao.upsert(
                        TransactionEntity(
                            type = item.type,
                            amount = item.amount,
                            date = due,
                            categoryId = item.categoryId,
                            note = item.note,
                            paymentMethod = item.paymentMethod
                        )
                    )
                    lastRun = due
                    changed = true
                    due = RecurringSchedule.advance(due, item.frequency)
                }
                val expired = item.endDate != null && due > item.endDate
                if (changed || expired) {
                    recurringDao.update(
                        item.copy(
                            lastRun = lastRun,
                            isActive = if (expired) false else item.isActive
                        )
                    )
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val PERIODIC_NAME = "recurring-posting-periodic"
        const val ONETIME_NAME = "recurring-posting-startup"

        /** Daily periodic check (kept across restarts). */
        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<RecurringWorker>(1, TimeUnit.DAYS)
                .addTag(PERIODIC_NAME)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        /** One-shot catch-up run (called on app start). */
        fun runOnce(context: Context) {
            val request = OneTimeWorkRequestBuilder<RecurringWorker>()
                .addTag(ONETIME_NAME)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONETIME_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
