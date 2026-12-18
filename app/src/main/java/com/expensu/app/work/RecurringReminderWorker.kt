package com.expensu.app.work

import android.content.Context
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.expensu.app.data.local.AppDatabase
import com.expensu.app.data.local.DbMigrations
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.util.BudgetPeriodCalc
import com.expensu.app.util.CurrencyFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * Checks recurring subscriptions, upcoming credit card due dates, and auto-post bills.
 */
class RecurringReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = Room.databaseBuilder(applicationContext, AppDatabase::class.java, "expensu.db")
            .addMigrations(DbMigrations.MIGRATION_4_5)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
        return try {
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val bills = db.recurringBillDao().getActiveOnce()

            bills.forEach { bill ->
                if (bill.autoPost && bill.kind != "credit_card" && bill.amount > 0.0) {
                    var lastRun = bill.lastRunDate
                    var nextDue = BudgetPeriodCalc.nextDueFrom(bill.anchorDate, lastRun, bill.frequency, zone)
                    var guard = 0
                    while (nextDue <= now && guard < 6) {
                        db.transactionDao().upsert(
                            TransactionEntity(
                                type = if (bill.kind == "income") "income" else "expense",
                                amount = bill.amount,
                                date = nextDue,
                                category = bill.category,
                                note = bill.title,
                                paymentMethod = "Auto",
                                recurringId = bill.id
                            )
                        )
                        lastRun = nextDue
                        nextDue = BudgetPeriodCalc.nextDueFrom(bill.anchorDate, lastRun, bill.frequency, zone)
                        guard++
                    }
                    if (lastRun != bill.lastRunDate) {
                        db.recurringBillDao().update(bill.copy(lastRunDate = lastRun))
                    }
                }

                val upcomingMillis = if (bill.kind == "credit_card" && bill.dueDay != null) {
                    BudgetPeriodCalc.nextCreditCardDueMillis(bill.dueDay, now, zone)
                } else {
                    BudgetPeriodCalc.nextDueFrom(bill.anchorDate, bill.lastRunDate, bill.frequency, zone)
                }
                val dueDate = Instant.ofEpochMilli(upcomingMillis).atZone(zone).toLocalDate()
                val daysLeft = ChronoUnit.DAYS.between(today, dueDate).toInt()
                if (daysLeft in 0..bill.notifyDaysBefore) {
                    val whenLabel = when (daysLeft) {
                        0 -> "today"
                        1 -> "tomorrow"
                        else -> "in $daysLeft days"
                    }
                    val amountText = if (bill.amount > 0.0) {
                        " (${CurrencyFormatter.format(bill.amount, "INR")})"
                    } else ""
                    val kindLabel = if (bill.kind == "credit_card") "Card due" else "Upcoming bill"
                    NotificationHelper.showReminder(
                        context = applicationContext,
                        id = (1000 + bill.id).toInt(),
                        title = "$kindLabel: ${bill.title}",
                        body = "Due $whenLabel$amountText"
                    )
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        } finally {
            db.close()
        }
    }

    companion object {
        private const val WORK_NAME = "expensu_recurring_check"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RecurringReminderWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
