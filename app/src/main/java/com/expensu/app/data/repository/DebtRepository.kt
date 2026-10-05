package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.DebtDao
import com.expensu.app.data.local.dao.DebtPaymentDao
import com.expensu.app.data.local.entity.DebtEntity
import com.expensu.app.data.local.entity.DebtPaymentEntity
import com.expensu.app.util.DebtCalc
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

/** Debt + its payments joined in memory (avoids a @Relation class). */
data class DebtWithPayments(
    val debt: DebtEntity,
    val payments: List<DebtPaymentEntity> = emptyList()
) {
    val paid: Double get() = DebtCalc.paidTotal(payments)
    fun owed(now: Long = System.currentTimeMillis()): Double = DebtCalc.owed(debt, payments, now)
    fun remaining(now: Long = System.currentTimeMillis()): Double = DebtCalc.remaining(debt, payments, now)
    fun isSettled(now: Long = System.currentTimeMillis()): Boolean = DebtCalc.isSettled(debt, payments, now)
}

/**
 * Ledger repository over [DebtDao] + [DebtPaymentDao].
 *
 * - [insert]/[update]/[delete] manage the debt row.
 * - [addPayment] records a partial payment, then auto-marks the debt settled
 *   when remaining owed <= 0.
 * - [observeAllWithPayments] joins debts with all payments for the list screen.
 */
@Singleton
class DebtRepository @Inject constructor(
    private val debtDao: DebtDao,
    private val paymentDao: DebtPaymentDao
) {
    fun observeDebts(): Flow<List<DebtEntity>> = debtDao.observeAll()

    fun observePaymentsFor(debtId: Long): Flow<List<DebtPaymentEntity>> =
        paymentDao.observeForDebt(debtId)

    fun observeAllWithPayments(): Flow<List<DebtWithPayments>> =
        combine(debtDao.observeAll(), paymentDao.observeAll()) { debts, payments ->
            val byDebt = payments.groupBy { it.debtId }
            debts.map { debt -> DebtWithPayments(debt, byDebt[debt.id].orEmpty()) }
        }

    suspend fun getById(id: Long): DebtEntity? = debtDao.getById(id)

    suspend fun insert(debt: DebtEntity): Long = debtDao.upsert(
        debt.copy(type = DebtCalc.normalizeType(debt.type))
    )

    suspend fun update(debt: DebtEntity) = debtDao.update(
        debt.copy(type = DebtCalc.normalizeType(debt.type))
    )

    suspend fun delete(debt: DebtEntity) = debtDao.delete(debt)

    suspend fun addPayment(
        debtId: Long,
        amount: Double,
        date: Long = System.currentTimeMillis(),
        note: String = ""
    ): Long {
        require(amount > 0) { "Payment amount must be positive" }
        val id = paymentDao.insert(
            DebtPaymentEntity(debtId = debtId, amount = amount, date = date, note = note)
        )
        refreshSettledStatus(debtId)
        return id
    }

    suspend fun deletePayment(payment: DebtPaymentEntity) {
        paymentDao.delete(payment)
        refreshSettledStatus(payment.debtId)
    }

    /** Recomputes settled flag from remaining owed; called after every payment change. */
    suspend fun refreshSettledStatus(debtId: Long) {
        val debt = debtDao.getById(debtId) ?: return
        val totalPaid = paymentDao.sumForDebt(debtId)
        val shouldSettle = DebtCalc.owed(
            debt,
            listOf(DebtPaymentEntity(id = 0, debtId = debtId, amount = totalPaid, date = 0L))
        ) <= 0.009
        if (shouldSettle && !debt.isSettled) {
            debtDao.update(debt.copy(isSettled = true))
        } else if (!shouldSettle && debt.isSettled) {
            // Auto-unsettle if payments were deleted and balance is owed again.
            debtDao.update(debt.copy(isSettled = false))
        }
    }

    suspend fun setSettled(debtId: Long, settled: Boolean) {
        val debt = debtDao.getById(debtId) ?: return
        if (debt.isSettled != settled) debtDao.update(debt.copy(isSettled = settled))
    }
}
