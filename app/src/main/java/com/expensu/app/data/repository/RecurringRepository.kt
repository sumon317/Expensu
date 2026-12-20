package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.RecurringBillDao
import com.expensu.app.data.local.dao.TransactionDao
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.util.BudgetPeriodCalc
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecurringRepository @Inject constructor(
    private val dao: RecurringBillDao,
    private val transactionDao: TransactionDao
) {
    fun observeAll(): Flow<List<RecurringBillEntity>> = dao.observeAll()

    suspend fun getActiveOnce(): List<RecurringBillEntity> = dao.getActiveOnce()

    suspend fun getById(id: Long): RecurringBillEntity? = dao.getById(id)

    suspend fun upsert(bill: RecurringBillEntity): Long = dao.upsert(bill)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    /** Records a due occurrence immediately into the personal ledger and advances [lastRunDate]. */
    suspend fun recordBillPayment(bill: RecurringBillEntity, overrideAmount: Double? = null) {
        val now = System.currentTimeMillis()
        val payAmount = overrideAmount ?: bill.amount
        if (payAmount > 0.0) {
            transactionDao.upsert(
                TransactionEntity(
                    type = if (bill.kind == "income") "income" else "expense",
                    amount = payAmount,
                    date = now,
                    category = bill.category,
                    note = bill.title,
                    paymentMethod = if (bill.kind == "credit_card") "Bank" else "Auto",
                    recurringId = bill.id
                )
            )
        }
        val nextPaid = bill.installmentMonths?.let { (bill.installmentPaid + 1).coerceAtMost(it) }
            ?: bill.installmentPaid
        dao.update(
            bill.copy(
                lastRunDate = now,
                amount = if (bill.kind == "credit_card") 0.0 else bill.amount,
                installmentPaid = nextPaid,
                isActive = bill.installmentMonths?.let { nextPaid < it } ?: bill.isActive
            )
        )
    }

    /** Auto-posts due recurring entries whose [autoPost] flag is enabled. Returns count posted. */
    suspend fun processAutoPostDue(nowMillis: Long = System.currentTimeMillis()): Int {
        var count = 0
        val active = dao.getActiveOnce()
        active.filter { it.autoPost && it.kind != "credit_card" && it.amount > 0.0 }.forEach { bill ->
            var cursorLastRun = bill.lastRunDate
            var nextDue = BudgetPeriodCalc.nextDueFrom(bill.anchorDate, cursorLastRun, bill.frequency)
            var safety = 0
            while (nextDue <= nowMillis && safety < 12) {
                transactionDao.upsert(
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
                cursorLastRun = nextDue
                nextDue = BudgetPeriodCalc.nextDueFrom(bill.anchorDate, cursorLastRun, bill.frequency)
                count++
                safety++
            }
            if (cursorLastRun != bill.lastRunDate) {
                dao.update(bill.copy(lastRunDate = cursorLastRun))
            }
        }
        return count
    }
}
