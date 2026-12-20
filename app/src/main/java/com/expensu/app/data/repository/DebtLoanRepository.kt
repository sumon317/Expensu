package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.DebtLoanDao
import com.expensu.app.data.local.entity.DebtLoanEntity
import com.expensu.app.data.local.entity.DebtPaymentEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DebtLoanRepository @Inject constructor(
    private val dao: DebtLoanDao
) {
    fun observeAllLoans(): Flow<List<DebtLoanEntity>> = dao.observeAllLoans()
    fun observeAllPayments(): Flow<List<DebtPaymentEntity>> = dao.observeAllPayments()
    fun observePaymentsForLoan(loanId: Long): Flow<List<DebtPaymentEntity>> = dao.observePaymentsForLoan(loanId)

    suspend fun upsertLoan(loan: DebtLoanEntity): Long = dao.upsertLoan(loan)
    suspend fun deleteLoan(id: Long) = dao.deleteLoanById(id)

    suspend fun recordPayment(loanId: Long, amount: Double, note: String = "", date: Long = System.currentTimeMillis()) {
        val loan = dao.getLoanById(loanId) ?: return
        if (amount <= 0.0) return
        dao.upsertPayment(
            DebtPaymentEntity(
                debtLoanId = loanId,
                amount = amount,
                date = date,
                note = note.trim()
            )
        )
        val newPaid = (loan.paidAmount + amount).coerceAtMost(loan.principalAmount * 2.0)
        val closed = newPaid + 0.01 >= loan.principalAmount
        dao.upsertLoan(loan.copy(paidAmount = newPaid, isClosed = closed))
    }
}
